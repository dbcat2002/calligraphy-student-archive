package com.calligraphy.modules.order.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.calligraphy.common.exception.BusinessException;
import com.calligraphy.common.constant.BizConstants;
import com.calligraphy.modules.order.dto.OrderCreateDTO;
import com.calligraphy.modules.order.dto.OrderQueryDTO;
import com.calligraphy.modules.order.dto.OrderUpdateDTO;
import com.calligraphy.modules.order.entity.OrderRecord;
import com.calligraphy.modules.order.mapper.OrderRecordMapper;
import com.calligraphy.modules.order.vo.OrderRecordVO;
import com.calligraphy.modules.order.vo.OrderStatVO;
import com.calligraphy.modules.student.entity.StuLifecycleEvent;
import com.calligraphy.modules.student.entity.StuStudent;
import com.calligraphy.modules.student.mapper.StuLifecycleEventMapper;
import com.calligraphy.modules.student.mapper.StuStudentMapper;
import com.calligraphy.modules.system.entity.SysEmployee;
import com.calligraphy.modules.system.mapper.SysEmployeeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderRecordService extends ServiceImpl<OrderRecordMapper, OrderRecord> {

    private final StuStudentMapper studentMapper;
    private final SysEmployeeMapper employeeMapper;
    private final StuLifecycleEventMapper lifecycleEventMapper;

    public IPage<OrderRecordVO> pageList(OrderQueryDTO dto) {
        LambdaQueryWrapper<OrderRecord> wrapper = new LambdaQueryWrapper<OrderRecord>()
                .eq(OrderRecord::getDeleted, 0);

        if (StringUtils.hasText(dto.getOrderNo())) {
            wrapper.like(OrderRecord::getOrderNo, dto.getOrderNo());
        }
        if (dto.getStudentId() != null) {
            wrapper.eq(OrderRecord::getStudentId, dto.getStudentId());
        }
        if (StringUtils.hasText(dto.getProductType())) {
            wrapper.eq(OrderRecord::getProductType, dto.getProductType());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(OrderRecord::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(OrderRecord::getCreatedAt);

        IPage<OrderRecord> page = page(new Page<>(dto.getPageNum(), dto.getPageSize()), wrapper);

        // Load student names and owner names
        List<Long> studentIds = page.getRecords().stream().map(OrderRecord::getStudentId).distinct().collect(Collectors.toList());
        List<Long> ownerIds = page.getRecords().stream().map(OrderRecord::getOwnerId).filter(id -> id != null).distinct().collect(Collectors.toList());

        Map<Long, String> studentNameMap = studentIds.isEmpty() ? Map.of() :
                studentMapper.selectBatchIds(studentIds).stream().collect(Collectors.toMap(StuStudent::getId, StuStudent::getName));
        Map<Long, String> ownerNameMap = ownerIds.isEmpty() ? Map.of() :
                employeeMapper.selectBatchIds(ownerIds).stream().collect(Collectors.toMap(SysEmployee::getId, SysEmployee::getRealName));

        // If studentName filter, need to filter after query
        IPage<OrderRecordVO> result = page.convert(order -> {
            OrderRecordVO vo = new OrderRecordVO();
            vo.setId(order.getId());
            vo.setOrderNo(order.getOrderNo());
            vo.setStudentId(order.getStudentId());
            vo.setStudentName(studentNameMap.getOrDefault(order.getStudentId(), ""));
            vo.setOwnerId(order.getOwnerId());
            vo.setOwnerName(order.getOwnerId() != null ? ownerNameMap.getOrDefault(order.getOwnerId(), "") : "");
            vo.setProductType(order.getProductType());
            vo.setAmount(order.getAmount());
            vo.setDealAt(order.getDealAt());
            vo.setStatus(order.getStatus());
            vo.setRemark(order.getRemark());
            vo.setCreatedAt(order.getCreatedAt());
            return vo;
        });

        // If studentName filter, filter the result list
        if (StringUtils.hasText(dto.getStudentName())) {
            String nameKeyword = dto.getStudentName();
            List<OrderRecordVO> filtered = result.getRecords().stream()
                    .filter(vo -> vo.getStudentName() != null && vo.getStudentName().contains(nameKeyword))
                    .collect(Collectors.toList());
            result.setRecords(filtered);
            result.setTotal(filtered.size());
        }

        return result;
    }

    public List<OrderRecordVO> listByStudent(Long studentId) {
        LambdaQueryWrapper<OrderRecord> wrapper = new LambdaQueryWrapper<OrderRecord>()
                .eq(OrderRecord::getStudentId, studentId)
                .eq(OrderRecord::getDeleted, 0)
                .orderByDesc(OrderRecord::getCreatedAt);
        List<OrderRecord> orders = list(wrapper);

        StuStudent student = studentMapper.selectById(studentId);
        Map<Long, String> ownerNameMap = orders.stream()
                .map(OrderRecord::getOwnerId).filter(id -> id != null).distinct()
                .collect(Collectors.toList()).isEmpty() ? Map.of() :
                employeeMapper.selectBatchIds(orders.stream().map(OrderRecord::getOwnerId).filter(id -> id != null).distinct().collect(Collectors.toList()))
                        .stream().collect(Collectors.toMap(SysEmployee::getId, SysEmployee::getRealName));

        return orders.stream().map(order -> {
            OrderRecordVO vo = new OrderRecordVO();
            vo.setId(order.getId());
            vo.setOrderNo(order.getOrderNo());
            vo.setStudentId(order.getStudentId());
            vo.setStudentName(student != null ? student.getName() : "");
            vo.setOwnerId(order.getOwnerId());
            vo.setOwnerName(order.getOwnerId() != null ? ownerNameMap.getOrDefault(order.getOwnerId(), "") : "");
            vo.setProductType(order.getProductType());
            vo.setAmount(order.getAmount());
            vo.setDealAt(order.getDealAt());
            vo.setStatus(order.getStatus());
            vo.setRemark(order.getRemark());
            vo.setCreatedAt(order.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public Long createOrder(OrderCreateDTO dto) {
        StuStudent student = studentMapper.selectById(dto.getStudentId());
        if (student == null || student.getDeleted() == 1) {
            throw BusinessException.param("学员不存在");
        }

        OrderRecord order = new OrderRecord();
        order.setOrderNo(generateOrderNo());
        order.setStudentId(dto.getStudentId());
        order.setOwnerId(dto.getOwnerId() != null ? dto.getOwnerId() : StpUtil.getLoginIdAsLong());
        order.setProductType(dto.getProductType());
        order.setAmount(dto.getAmount());
        order.setStatus("paid");
        order.setRemark(dto.getRemark());

        if (StringUtils.hasText(dto.getDealAt())) {
            order.setDealAt(LocalDateTime.parse(dto.getDealAt(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        } else {
            order.setDealAt(LocalDateTime.now());
        }

        save(order);

        // Sync student deal_status and purchased_products
        syncStudentDealStatus(student, order);

        // Write lifecycle event
        StuLifecycleEvent event = new StuLifecycleEvent();
        event.setStudentId(student.getId());
        event.setEventType("deal");
        event.setEventName(order.getProductType() + " ¥" + order.getAmount());
        event.setEventTime(LocalDateTime.now());
        event.setOperatorId(StpUtil.getLoginIdAsLong());
        lifecycleEventMapper.insert(event);

        return order.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateOrder(Long id, OrderUpdateDTO dto) {
        OrderRecord order = getById(id);
        if (order == null || order.getDeleted() == 1) {
            throw BusinessException.param("订单不存在");
        }

        OrderRecord update = new OrderRecord();
        update.setId(id);

        if (dto.getProductType() != null) update.setProductType(dto.getProductType());
        if (dto.getAmount() != null) update.setAmount(dto.getAmount());
        if (dto.getDealAt() != null) {
            update.setDealAt(LocalDateTime.parse(dto.getDealAt(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        if (dto.getStatus() != null) {
            if ("cancelled".equals(dto.getStatus()) && !"cancelled".equals(order.getStatus())) {
                update.setStatus("cancelled");
            } else if ("refunded".equals(dto.getStatus()) && !"cancelled".equals(order.getStatus())) {
                update.setStatus("refunded");
            } else {
                update.setStatus(dto.getStatus());
            }
        }
        if (dto.getRemark() != null) update.setRemark(dto.getRemark());

        updateById(update);

        // Re-sync student deal_status if status or amount changed
        if (dto.getStatus() != null || dto.getProductType() != null || dto.getAmount() != null) {
            StuStudent student = studentMapper.selectById(order.getStudentId());
            if (student != null) {
                recalcStudentDealStatus(student);
            }
        }
    }

    public OrderStatVO getMonthlyStat() {
        LocalDate startOfMonth = LocalDate.now().withDayOfMonth(1);
        LocalDateTime start = startOfMonth.atStartOfDay();

        LambdaQueryWrapper<OrderRecord> wrapper = new LambdaQueryWrapper<OrderRecord>()
                .eq(OrderRecord::getDeleted, 0)
                .ge(OrderRecord::getCreatedAt, start);
        List<OrderRecord> monthOrders = list(wrapper);

        OrderStatVO stat = new OrderStatVO();
        stat.setMonthTotal(monthOrders.size());
        stat.setMonthAmount(BigDecimal.ZERO);
        stat.setCount980(0);
        stat.setAmount980(BigDecimal.ZERO);
        stat.setCount3980(0);
        stat.setAmount3980(BigDecimal.ZERO);
        stat.setRefundCount(0);
        stat.setRefundAmount(BigDecimal.ZERO);

        for (OrderRecord o : monthOrders) {
            if ("refunded".equals(o.getStatus())) {
                stat.setRefundCount(stat.getRefundCount() + 1);
                stat.setRefundAmount(stat.getRefundAmount().add(o.getAmount() != null ? o.getAmount() : BigDecimal.ZERO));
            } else if ("paid".equals(o.getStatus())) {
                stat.setMonthAmount(stat.getMonthAmount().add(o.getAmount() != null ? o.getAmount() : BigDecimal.ZERO));
                String pt = o.getProductType();
                if (pt != null && pt.contains("980")) {
                    stat.setCount980(stat.getCount980() + 1);
                    stat.setAmount980(stat.getAmount980().add(o.getAmount() != null ? o.getAmount() : BigDecimal.ZERO));
                } else if (pt != null && pt.contains("3980")) {
                    stat.setCount3980(stat.getCount3980() + 1);
                    stat.setAmount3980(stat.getAmount3980().add(o.getAmount() != null ? o.getAmount() : BigDecimal.ZERO));
                }
            }
        }

        return stat;
    }

    private void syncStudentDealStatus(StuStudent student, OrderRecord newOrder) {
        List<OrderRecord> allOrders = list(new LambdaQueryWrapper<OrderRecord>()
                .eq(OrderRecord::getStudentId, student.getId())
                .eq(OrderRecord::getDeleted, 0)
                .ne(OrderRecord::getStatus, "cancelled"));

        recalcFromOrders(student, allOrders);
    }

    private void recalcStudentDealStatus(StuStudent student) {
        List<OrderRecord> allOrders = list(new LambdaQueryWrapper<OrderRecord>()
                .eq(OrderRecord::getStudentId, student.getId())
                .eq(OrderRecord::getDeleted, 0)
                .ne(OrderRecord::getStatus, "cancelled"));

        recalcFromOrders(student, allOrders);
    }

    private void recalcFromOrders(StuStudent student, List<OrderRecord> validOrders) {
        // Calculate deal_status
        boolean has980 = validOrders.stream().anyMatch(o -> "paid".equals(o.getStatus()) && o.getProductType() != null && o.getProductType().contains("980"));
        boolean has3980 = validOrders.stream().anyMatch(o -> "paid".equals(o.getStatus()) && o.getProductType() != null && o.getProductType().contains("3980"));

        String dealStatus;
        if (has980 && has3980) {
            dealStatus = BizConstants.DEAL_REPEAT;
        } else if (has3980) {
            dealStatus = BizConstants.DEAL_3980;
        } else if (has980) {
            dealStatus = BizConstants.DEAL_980;
        } else {
            dealStatus = BizConstants.DEAL_NONE;
        }

        // Calculate purchased_products (JSON array of product types)
        List<String> products = validOrders.stream()
                .filter(o -> "paid".equals(o.getStatus()) && o.getProductType() != null)
                .map(OrderRecord::getProductType)
                .distinct()
                .collect(Collectors.toList());
        String purchasedProducts = products.isEmpty() ? null :
                "[\"" + String.join("\",\"", products) + "\"]";

        StuStudent update = new StuStudent();
        update.setId(student.getId());
        update.setDealStatus(dealStatus);
        update.setPurchasedProducts(purchasedProducts);
        studentMapper.updateById(update);
    }

    private String generateOrderNo() {
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String prefix = "O" + datePart;
        LambdaQueryWrapper<OrderRecord> wrapper = new LambdaQueryWrapper<OrderRecord>()
                .likeRight(OrderRecord::getOrderNo, prefix)
                .orderByDesc(OrderRecord::getOrderNo)
                .last("LIMIT 1");
        OrderRecord last = getOne(wrapper);
        int seq = 1;
        if (last != null && last.getOrderNo().length() > prefix.length()) {
            try {
                seq = Integer.parseInt(last.getOrderNo().substring(prefix.length())) + 1;
            } catch (NumberFormatException ignored) {
            }
        }
        return prefix + String.format("%03d", seq);
    }
}
