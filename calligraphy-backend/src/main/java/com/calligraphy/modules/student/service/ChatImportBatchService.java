package com.calligraphy.modules.student.service;

import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.calligraphy.modules.student.dto.ChatExcelRow;
import com.calligraphy.modules.student.entity.*;
import com.calligraphy.modules.student.mapper.*;
import com.calligraphy.modules.log.entity.LogOperation;
import com.calligraphy.modules.log.service.LogOperationService;
import com.calligraphy.modules.student.vo.ChatImportBatchVO;
import com.calligraphy.modules.student.vo.ChatImportErrorVO;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatImportBatchService {

    private final ChatImportBatchMapper importBatchMapper;
    private final ChatImportErrorMapper importErrorMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final StuStudentMapper studentMapper;
    private final SysEmployeeMapper employeeMapper;
    private final LogOperationService logOperationService;

    // ---- Upload & Create Batch ----

    @Transactional(rollbackFor = Exception.class)
    public Long createBatch(String fileName, String fileUrl) {
        Long operatorId = StpUtil.getLoginIdAsLong();

        ChatImportBatch batch = new ChatImportBatch();
        batch.setBatchNo(generateBatchNo());
        batch.setFileName(fileName);
        batch.setFileUrl(fileUrl);
        batch.setTotalCount(0);
        batch.setSuccessCount(0);
        batch.setFailedCount(0);
        batch.setDuplicateCount(0);
        batch.setStatus("parsing");
        batch.setOperatorId(operatorId);
        batch.setStartedAt(LocalDateTime.now());
        importBatchMapper.insert(batch);

        return batch.getId();
    }

    private String generateBatchNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "CB" + date;
        Long max = importBatchMapper.selectCount(
            new LambdaQueryWrapper<ChatImportBatch>().likeRight(ChatImportBatch::getBatchNo, prefix));
        return prefix + String.format("%04d", max + 1);
    }

    // ---- Async Parse ----

    @Async
    public void asyncParse(Long batchId, String filePath) {
        ChatImportBatch batch = importBatchMapper.selectById(batchId);
        if (batch == null) return;

        try {
            // Preload student and employee maps
            Map<String, Long> phoneToStudentId = buildPhoneToStudentIdMap();
            Map<String, Long> wechatIdToStudentId = buildWechatIdToStudentIdMap();
            Map<String, Long> extCustIdToStudentId = buildExtCustIdToStudentIdMap();
            Map<String, Long> accountToEmployeeId = buildAccountToEmployeeIdMap();

            // Preload existing hashes for dedup
            Set<String> existingExternalIds = buildExistingExternalIds();
            Set<String> existingContentHashes = buildExistingContentHashes();

            List<ChatMessage> buffer = new ArrayList<>(1000);
            int[] counters = {0, 0, 0, 0}; // total, success, duplicate, failed

            EasyExcel.read(filePath, ChatExcelRow.class, new ReadListener<ChatExcelRow>() {
                @Override
                public void invoke(ChatExcelRow row, AnalysisContext context) {
                    counters[0]++;
                    int rowNum = counters[0];
                    try {
                        ChatMessage msg = processRow(row, rowNum, batchId,
                            phoneToStudentId, wechatIdToStudentId, extCustIdToStudentId,
                            accountToEmployeeId, existingExternalIds, existingContentHashes);

                        if (msg == null) {
                            // Duplicate
                            counters[2]++;
                            return;
                        }

                        buffer.add(msg);
                        counters[1]++;

                        if (buffer.size() >= 1000) {
                            flushBuffer(buffer, batchId);
                        }
                    } catch (Exception e) {
                        counters[3]++;
                        writeError(batchId, rowNum, row, "parse_error", e.getMessage());
                    }
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                    if (!buffer.isEmpty()) {
                        flushBuffer(buffer, batchId);
                    }
                }
            }).sheet().doRead();

            // Update batch
            batch.setTotalCount(counters[0]);
            batch.setSuccessCount(counters[1]);
            batch.setDuplicateCount(counters[2]);
            batch.setFailedCount(counters[3]);
            batch.setStatus("done");
            batch.setFinishedAt(LocalDateTime.now());
            importBatchMapper.updateById(batch);

            // Record import_finish log
            recordImportFinishLog(batchId, batch.getOperatorId(), counters, true, null);

        } catch (Exception e) {
            log.error("Chat import batch {} failed", batchId, e);
            batch.setStatus("failed");
            batch.setErrorSummary(e.getMessage());
            batch.setFinishedAt(LocalDateTime.now());
            importBatchMapper.updateById(batch);

            recordImportFinishLog(batchId, batch.getOperatorId(), null, false, e.getMessage());
        }
    }

    private void recordImportFinishLog(Long batchId, Long operatorId, int[] counters, boolean success, String failReason) {
        try {
            LogOperation logEntry = new LogOperation();
            logEntry.setRequestId(UUID.randomUUID().toString().replace("-", ""));
            logEntry.setAction("import_finish");
            logEntry.setTargetType("chat");
            logEntry.setTargetId(batchId);
            logEntry.setOperatorId(operatorId);
            logEntry.setSuccess(success);
            logEntry.setFailReason(failReason);
            logEntry.setCreatedAt(LocalDateTime.now());
            if (counters != null) {
                logEntry.setRemark(String.format("total=%d,success=%d,duplicate=%d,failed=%d",
                        counters[0], counters[1], counters[2], counters[3]));
            }
            // Try to set operator name
            SysEmployee emp = employeeMapper.selectById(operatorId);
            if (emp != null) logEntry.setOperatorName(emp.getRealName());
            logOperationService.saveAsync(logEntry);
        } catch (Exception e) {
            log.warn("Failed to record import_finish log", e);
        }
    }

    private ChatMessage processRow(ChatExcelRow row, int rowNum, Long batchId,
                                    Map<String, Long> phoneToStudentId,
                                    Map<String, Long> wechatIdToStudentId,
                                    Map<String, Long> extCustIdToStudentId,
                                    Map<String, Long> accountToEmployeeId,
                                    Set<String> existingExternalIds,
                                    Set<String> existingContentHashes) {

        // 1. Student matching: external_customer_id > phone > wechat_id
        Long studentId = null;
        if (StringUtils.hasText(row.getExternalCustomerId())) {
            studentId = extCustIdToStudentId.get(row.getExternalCustomerId().trim());
        }
        if (studentId == null && StringUtils.hasText(row.getStudentPhone())) {
            studentId = phoneToStudentId.get(row.getStudentPhone().trim());
        }
        if (studentId == null && StringUtils.hasText(row.getStudentWechatId())) {
            studentId = wechatIdToStudentId.get(row.getStudentWechatId().trim());
        }
        if (studentId == null) {
            writeError(batchId, rowNum, row, "student_not_found",
                "学员匹配失败：手机号/企微客户ID/微信号均未匹配到学员");
            throw new RuntimeException("学员匹配失败");
        }

        // 2. Employee matching: account → employee_id
        Long employeeId = null;
        if (StringUtils.hasText(row.getEmployeeAccount())) {
            employeeId = accountToEmployeeId.get(row.getEmployeeAccount().trim());
        }
        if (employeeId == null && StringUtils.hasText(row.getEmployeeName())) {
            // fallback: try by name
            employeeId = accountToEmployeeId.get(row.getEmployeeName().trim());
        }

        // 3. Parse message time
        LocalDateTime messageTime = parseMessageTime(row.getMessageTime());
        if (messageTime == null) {
            writeError(batchId, rowNum, row, "invalid_time",
                "消息时间格式无效: " + row.getMessageTime());
            throw new RuntimeException("消息时间格式无效");
        }

        // 4. Resolve sender type
        String senderType = resolveSenderType(row.getSenderType(), employeeId);

        // 5. Resolve conversation_id
        String conversationId = row.getConversationId();
        if (!StringUtils.hasText(conversationId)) {
            // Auto-generate: student_id + employee_id
            long empKey = employeeId != null ? employeeId : 0L;
            conversationId = "conv_" + studentId + "_" + empKey;
        }

        // 6. Dedup: external_message_id
        if (StringUtils.hasText(row.getExternalMessageId())) {
            String extId = row.getExternalMessageId().trim();
            if (existingExternalIds.contains(extId)) {
                return null; // duplicate
            }
            existingExternalIds.add(extId);
        }

        // 7. Dedup: content_hash
        String contentHash = computeContentHash(studentId, employeeId, conversationId,
            senderType, row.getSenderName(), messageTime, row.getMessageType(), row.getTextContent());
        if (existingContentHashes.contains(contentHash)) {
            return null; // duplicate
        }
        existingContentHashes.add(contentHash);

        // 8. Build ChatMessage
        ChatMessage msg = new ChatMessage();
        msg.setBatchId(batchId);
        msg.setStudentId(studentId);
        msg.setEmployeeId(employeeId);
        msg.setConversationId(conversationId);
        msg.setExternalMessageId(StringUtils.hasText(row.getExternalMessageId()) ? row.getExternalMessageId().trim() : null);
        msg.setSenderType(senderType);
        msg.setSenderName(row.getSenderName());
        msg.setMessageTime(messageTime);
        msg.setMessageType(StringUtils.hasText(row.getMessageType()) ? row.getMessageType().trim() : "text");
        msg.setTextContent(row.getTextContent());
        msg.setRawContent(row.getRawContent());
        msg.setContentHash(contentHash);
        msg.setIsImportant(0);
        msg.setRemark(row.getRemark());
        msg.setCreatedAt(LocalDateTime.now());

        return msg;
    }

    @Transactional(rollbackFor = Exception.class)
    public void flushBuffer(List<ChatMessage> buffer, Long batchId) {
        List<ChatMessage> toInsert = new ArrayList<>(buffer);
        buffer.clear();

        for (ChatMessage msg : toInsert) {
            chatMessageMapper.insert(msg);
        }
    }

    // ---- Content Hash ----

    private String computeContentHash(Long studentId, Long employeeId, String conversationId,
                                       String senderType, String senderName,
                                       LocalDateTime messageTime, String messageType, String textContent) {
        // Field order per 6.6.2 spec: student_id|employee_id|conversation_id|sender_type|sender_name|message_time|message_type|text_content
        String raw = studentId + "|" + (employeeId != null ? employeeId : "") + "|"
            + (conversationId != null ? conversationId : "") + "|"
            + (senderType != null ? senderType : "") + "|"
            + (senderName != null ? senderName : "") + "|"
            + messageTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")) + "|"
            + (messageType != null ? messageType : "") + "|"
            + (textContent != null ? textContent : "");
        return DigestUtils.md5DigestAsHex(raw.getBytes(StandardCharsets.UTF_8));
    }

    // ---- Student/Employee Matching Maps ----

    private Map<String, Long> buildPhoneToStudentIdMap() {
        List<StuStudent> students = studentMapper.selectList(
            new LambdaQueryWrapper<StuStudent>().isNotNull(StuStudent::getPhone).select(StuStudent::getId, StuStudent::getPhone));
        return students.stream()
            .filter(s -> StringUtils.hasText(s.getPhone()))
            .collect(Collectors.toMap(s -> s.getPhone().trim(), StuStudent::getId, (a, b) -> a));
    }

    private Map<String, Long> buildWechatIdToStudentIdMap() {
        List<StuStudent> students = studentMapper.selectList(
            new LambdaQueryWrapper<StuStudent>().isNotNull(StuStudent::getWechatId).select(StuStudent::getId, StuStudent::getWechatId));
        return students.stream()
            .filter(s -> StringUtils.hasText(s.getWechatId()))
            .collect(Collectors.toMap(s -> s.getWechatId().trim(), StuStudent::getId, (a, b) -> a));
    }

    private Map<String, Long> buildExtCustIdToStudentIdMap() {
        List<StuStudent> students = studentMapper.selectList(
            new LambdaQueryWrapper<StuStudent>().isNotNull(StuStudent::getExternalCustomerId).select(StuStudent::getId, StuStudent::getExternalCustomerId));
        return students.stream()
            .filter(s -> StringUtils.hasText(s.getExternalCustomerId()))
            .collect(Collectors.toMap(s -> s.getExternalCustomerId().trim(), StuStudent::getId, (a, b) -> a));
    }

    private Map<String, Long> buildAccountToEmployeeIdMap() {
        List<SysEmployee> employees = employeeMapper.selectList(null);
        Map<String, Long> map = new HashMap<>();
        for (SysEmployee e : employees) {
            if (StringUtils.hasText(e.getUsername())) {
                map.put(e.getUsername().trim(), e.getId());
            }
            if (StringUtils.hasText(e.getRealName())) {
                map.putIfAbsent(e.getRealName().trim(), e.getId());
            }
        }
        return map;
    }

    // ---- Dedup Sets ----

    private Set<String> buildExistingExternalIds() {
        List<ChatMessage> msgs = chatMessageMapper.selectList(
            new LambdaQueryWrapper<ChatMessage>()
                .isNotNull(ChatMessage::getExternalMessageId)
                .select(ChatMessage::getExternalMessageId));
        return msgs.stream()
            .map(ChatMessage::getExternalMessageId)
            .collect(Collectors.toSet());
    }

    private Set<String> buildExistingContentHashes() {
        List<ChatMessage> msgs = chatMessageMapper.selectList(
            new LambdaQueryWrapper<ChatMessage>()
                .isNotNull(ChatMessage::getContentHash)
                .select(ChatMessage::getContentHash));
        return msgs.stream()
            .map(ChatMessage::getContentHash)
            .collect(Collectors.toSet());
    }

    // ---- Helpers ----

    private void writeError(Long batchId, int rowNumber, ChatExcelRow row, String errorType, String errorMessage) {
        ChatImportError error = new ChatImportError();
        error.setBatchId(batchId);
        error.setRowNumber(rowNumber);
        error.setRawData(toRawData(row));
        error.setErrorType(errorType);
        error.setErrorMessage(errorMessage);
        error.setCreatedAt(LocalDateTime.now());
        importErrorMapper.insert(error);
    }

    private String toRawData(ChatExcelRow row) {
        return String.join("|",
            row.getStudentPhone() != null ? row.getStudentPhone() : "",
            row.getExternalCustomerId() != null ? row.getExternalCustomerId() : "",
            row.getStudentWechatId() != null ? row.getStudentWechatId() : "",
            row.getSenderName() != null ? row.getSenderName() : "",
            row.getMessageTime() != null ? row.getMessageTime() : "",
            row.getTextContent() != null ? (row.getTextContent().length() > 200 ? row.getTextContent().substring(0, 200) : row.getTextContent()) : "");
    }

    private LocalDateTime parseMessageTime(String timeStr) {
        if (!StringUtils.hasText(timeStr)) return null;
        timeStr = timeStr.trim();
        String[] patterns = {
            "yyyy-MM-dd HH:mm:ss.SSS", "yyyy-MM-dd HH:mm:ss",
            "yyyy/MM/dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm"
        };
        for (String p : patterns) {
            try {
                return LocalDateTime.parse(timeStr, DateTimeFormatter.ofPattern(p));
            } catch (Exception ignored) {}
        }
        return null;
    }

    private String resolveSenderType(String raw, Long employeeId) {
        if (StringUtils.hasText(raw)) {
            String t = raw.trim().toLowerCase();
            if (t.contains("employee") || t.contains("员工")) return "employee";
            if (t.contains("system") || t.contains("系统")) return "system";
            if (t.contains("student") || t.contains("学员")) return "student";
        }
        // Fallback: if employee_id exists, assume employee
        if (employeeId != null) return "employee";
        return "student";
    }

    // ---- Batch Query ----

    public IPage<ChatImportBatchVO> pageList(String status, int pageNum, int pageSize) {
        LambdaQueryWrapper<ChatImportBatch> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(ChatImportBatch::getStatus, status);
        }
        wrapper.orderByDesc(ChatImportBatch::getCreatedAt);

        IPage<ChatImportBatch> page = importBatchMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);

        IPage<ChatImportBatchVO> voPage = page.convert(this::toBatchVO);
        return voPage;
    }

    public ChatImportBatchVO getBatchDetail(Long batchId) {
        ChatImportBatch batch = importBatchMapper.selectById(batchId);
        if (batch == null) throw new RuntimeException("批次不存在");
        return toBatchVO(batch);
    }

    private ChatImportBatchVO toBatchVO(ChatImportBatch batch) {
        ChatImportBatchVO vo = new ChatImportBatchVO();
        vo.setId(batch.getId());
        vo.setBatchNo(batch.getBatchNo());
        vo.setFileName(batch.getFileName());
        vo.setTotalCount(batch.getTotalCount());
        vo.setSuccessCount(batch.getSuccessCount());
        vo.setFailedCount(batch.getFailedCount());
        vo.setDuplicateCount(batch.getDuplicateCount());
        vo.setStatus(batch.getStatus());
        vo.setOperatorId(batch.getOperatorId());
        vo.setStartedAt(batch.getStartedAt());
        vo.setFinishedAt(batch.getFinishedAt());
        vo.setErrorSummary(batch.getErrorSummary());
        vo.setCreatedAt(batch.getCreatedAt());
        if (batch.getOperatorId() != null) {
            SysEmployee emp = employeeMapper.selectById(batch.getOperatorId());
            vo.setOperatorName(emp != null ? emp.getRealName() : null);
        }
        return vo;
    }

    // ---- Error Query ----

    public IPage<ChatImportErrorVO> getErrorList(Long batchId, int pageNum, int pageSize) {
        LambdaQueryWrapper<ChatImportError> wrapper = new LambdaQueryWrapper<ChatImportError>()
            .eq(ChatImportError::getBatchId, batchId)
            .orderByAsc(ChatImportError::getRowNumber);
        IPage<ChatImportError> page = importErrorMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return page.convert(this::toErrorVO);
    }

    private ChatImportErrorVO toErrorVO(ChatImportError e) {
        ChatImportErrorVO vo = new ChatImportErrorVO();
        vo.setId(e.getId());
        vo.setBatchId(e.getBatchId());
        vo.setRowNumber(e.getRowNumber());
        vo.setRawData(e.getRawData());
        vo.setErrorType(e.getErrorType());
        vo.setErrorMessage(e.getErrorMessage());
        vo.setCreatedAt(e.getCreatedAt());
        return vo;
    }
}
