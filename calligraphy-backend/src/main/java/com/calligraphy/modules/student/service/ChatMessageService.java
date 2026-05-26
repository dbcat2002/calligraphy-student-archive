package com.calligraphy.modules.student.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.calligraphy.modules.student.dto.ChatMessageQueryDTO;
import com.calligraphy.modules.student.entity.ChatMessage;
import com.calligraphy.modules.student.mapper.ChatImportBatchMapper;
import com.calligraphy.modules.student.mapper.ChatMessageMapper;
import com.calligraphy.modules.student.vo.ChatMessageVO;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatMessageService {

    private final ChatMessageMapper chatMessageMapper;
    private final ChatImportBatchMapper importBatchMapper;
    private final SysEmployeeMapper employeeMapper;

    public IPage<ChatMessageVO> queryByStudent(ChatMessageQueryDTO dto) {
        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<ChatMessage>()
            .eq(ChatMessage::getStudentId, dto.getStudentId());

        if (dto.getEmployeeId() != null) {
            wrapper.eq(ChatMessage::getEmployeeId, dto.getEmployeeId());
        }
        if (StringUtils.hasText(dto.getConversationId())) {
            wrapper.eq(ChatMessage::getConversationId, dto.getConversationId());
        }
        if ("1".equals(dto.getOnlyImportant()) || "true".equalsIgnoreCase(dto.getOnlyImportant())) {
            wrapper.eq(ChatMessage::getIsImportant, 1);
        }
        if (dto.getBatchId() != null) {
            wrapper.eq(ChatMessage::getBatchId, dto.getBatchId());
        }
        if (StringUtils.hasText(dto.getTimeStart())) {
            wrapper.ge(ChatMessage::getMessageTime, dto.getTimeStart());
        }
        if (StringUtils.hasText(dto.getTimeEnd())) {
            wrapper.le(ChatMessage::getMessageTime, dto.getTimeEnd());
        }
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.like(ChatMessage::getTextContent, dto.getKeyword());
        }
        wrapper.orderByAsc(ChatMessage::getMessageTime);

        IPage<ChatMessage> page = chatMessageMapper.selectPage(
            new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);

        // Preload employee names
        Map<Long, String> empNameMap = buildEmployeeNameMap();

        // Preload batchNo map
        Map<Long, String> batchNoMap = buildBatchNoMap();

        return page.convert(msg -> toMessageVO(msg, empNameMap, batchNoMap));
    }

    public List<Long> getEmployeeIdsByStudent(Long studentId) {
        return chatMessageMapper.selectDistinctEmployeeIds(studentId);
    }

    public int countByStudent(Long studentId) {
        return Math.toIntExact(chatMessageMapper.selectCount(
            new LambdaQueryWrapper<ChatMessage>().eq(ChatMessage::getStudentId, studentId)));
    }

    public int countImportantByStudent(Long studentId) {
        return Math.toIntExact(chatMessageMapper.selectCount(
            new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getStudentId, studentId)
                .eq(ChatMessage::getIsImportant, 1)));
    }

    public int countByStudentAndEmployee(Long studentId, Long employeeId) {
        LambdaQueryWrapper<ChatMessage> w = new LambdaQueryWrapper<ChatMessage>()
            .eq(ChatMessage::getStudentId, studentId);
        if (employeeId != null) {
            w.eq(ChatMessage::getEmployeeId, employeeId);
        }
        return Math.toIntExact(chatMessageMapper.selectCount(w));
    }

    @SuppressWarnings("unchecked")
    public void markImportant(Long messageId, String reason) {
        Long userId = StpUtil.getLoginIdAsLong();
        ChatMessage msg = chatMessageMapper.selectById(messageId);
        if (msg == null) throw new RuntimeException("消息不存在");

        msg.setIsImportant(1);
        msg.setImportantReason(reason);
        msg.setImportantMarkedBy(userId);
        msg.setImportantMarkedAt(LocalDateTime.now());
        chatMessageMapper.updateById(msg);
    }

    public void unmarkImportant(Long messageId) {
        ChatMessage msg = chatMessageMapper.selectById(messageId);
        if (msg == null) throw new RuntimeException("消息不存在");

        msg.setIsImportant(0);
        msg.setImportantReason(null);
        msg.setImportantMarkedBy(null);
        msg.setImportantMarkedAt(null);
        chatMessageMapper.updateById(msg);
    }

    // ---- Conversation Summary ----

    public Map<String, Object> getConversationSummary(Long studentId) {
        int total = countByStudent(studentId);
        int important = countImportantByStudent(studentId);
        List<Long> empIds = getEmployeeIdsByStudent(studentId);
        Map<Long, String> empNameMap = buildEmployeeNameMap();

        List<Map<String, Object>> conversations = new ArrayList<>();
        for (Long empId : empIds) {
            int count = countByStudentAndEmployee(studentId, empId);
            int starCount = Math.toIntExact(chatMessageMapper.selectCount(
                new LambdaQueryWrapper<ChatMessage>()
                    .eq(ChatMessage::getStudentId, studentId)
                    .eq(ChatMessage::getEmployeeId, empId)
                    .eq(ChatMessage::getIsImportant, 1)));

            // Get last message
            ChatMessage lastMsg = chatMessageMapper.selectOne(
                new LambdaQueryWrapper<ChatMessage>()
                    .eq(ChatMessage::getStudentId, studentId)
                    .eq(ChatMessage::getEmployeeId, empId)
                    .orderByDesc(ChatMessage::getMessageTime)
                    .last("LIMIT 1"));

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("employeeId", empId);
            item.put("employeeName", empNameMap.get(empId));
            item.put("messageCount", count);
            item.put("importantCount", starCount);
            item.put("lastMessage", lastMsg != null ? lastMsg.getTextContent() : null);
            item.put("lastMessageTime", lastMsg != null ? lastMsg.getMessageTime() : null);
            conversations.add(item);
        }

        // System messages conversation
        int systemCount = Math.toIntExact(chatMessageMapper.selectCount(
            new LambdaQueryWrapper<ChatMessage>()
                .eq(ChatMessage::getStudentId, studentId)
                .eq(ChatMessage::getSenderType, "system")));
        if (systemCount > 0) {
            Map<String, Object> sysConv = new LinkedHashMap<>();
            sysConv.put("employeeId", null);
            sysConv.put("employeeName", "系统消息");
            sysConv.put("messageCount", systemCount);
            sysConv.put("importantCount", 0);
            conversations.add(sysConv);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalMessages", total);
        result.put("totalImportant", important);
        result.put("conversations", conversations);
        return result;
    }

    // ---- VO conversion ----

    private ChatMessageVO toMessageVO(ChatMessage msg, Map<Long, String> empNameMap, Map<Long, String> batchNoMap) {
        ChatMessageVO vo = new ChatMessageVO();
        vo.setId(msg.getId());
        vo.setBatchId(msg.getBatchId());
        vo.setStudentId(msg.getStudentId());
        vo.setEmployeeId(msg.getEmployeeId());
        vo.setEmployeeName(empNameMap.get(msg.getEmployeeId()));
        vo.setConversationId(msg.getConversationId());
        vo.setExternalMessageId(msg.getExternalMessageId());
        vo.setSenderType(msg.getSenderType());
        vo.setSenderName(msg.getSenderName());
        vo.setMessageTime(msg.getMessageTime());
        vo.setMessageType(msg.getMessageType());
        vo.setTextContent(msg.getTextContent());
        vo.setRawContent(msg.getRawContent());
        vo.setMediaUrl(msg.getMediaUrl());
        vo.setIsImportant(msg.getIsImportant());
        vo.setImportantReason(msg.getImportantReason());
        vo.setImportantMarkedBy(msg.getImportantMarkedBy());
        vo.setImportantMarkedAt(msg.getImportantMarkedAt());
        vo.setBatchNo(batchNoMap.get(msg.getBatchId()));
        vo.setRemark(msg.getRemark());
        vo.setCreatedAt(msg.getCreatedAt());
        return vo;
    }

    private Map<Long, String> buildEmployeeNameMap() {
        List<SysEmployee> employees = employeeMapper.selectList(null);
        return employees.stream().collect(Collectors.toMap(SysEmployee::getId, SysEmployee::getRealName, (a, b) -> a));
    }

    private Map<Long, String> buildBatchNoMap() {
        List<com.calligraphy.modules.student.entity.ChatImportBatch> batches = importBatchMapper.selectList(null);
        return batches.stream().collect(Collectors.toMap(
            com.calligraphy.modules.student.entity.ChatImportBatch::getId,
            com.calligraphy.modules.student.entity.ChatImportBatch::getBatchNo, (a, b) -> a));
    }
}
