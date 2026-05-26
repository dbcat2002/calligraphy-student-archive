package com.calligraphy.modules.order.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.calligraphy.common.annotation.OperationLog;
import com.calligraphy.common.annotation.RequiresPerm;
import com.calligraphy.common.result.R;
import com.calligraphy.modules.order.dto.OrderCreateDTO;
import com.calligraphy.modules.order.dto.OrderQueryDTO;
import com.calligraphy.modules.order.dto.OrderUpdateDTO;
import com.calligraphy.modules.order.service.OrderRecordService;
import com.calligraphy.modules.order.vo.OrderRecordVO;
import com.calligraphy.modules.order.vo.OrderStatVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/order")
@RequiredArgsConstructor
public class OrderRecordController {

    private final OrderRecordService orderService;

    @PostMapping("/list")
    @RequiresPerm("order:view")
    public R<IPage<OrderRecordVO>> list(@RequestBody OrderQueryDTO dto) {
        return R.ok(orderService.pageList(dto));
    }

    @PostMapping("/create")
    @RequiresPerm("order:create")
    @OperationLog(action = "create", target = "order")
    public R<Long> create(@Valid @RequestBody OrderCreateDTO dto) {
        return R.ok(orderService.createOrder(dto));
    }

    @PutMapping("/{id}")
    @RequiresPerm("order:update")
    @OperationLog(action = "update", target = "order")
    public R<Void> update(@PathVariable Long id, @RequestBody OrderUpdateDTO dto) {
        orderService.updateOrder(id, dto);
        return R.ok(null);
    }

    @GetMapping("/{id}")
    @RequiresPerm("order:view")
    public R<OrderRecordVO> detail(@PathVariable Long id) {
        OrderRecordVO vo = new OrderRecordVO();
        com.calligraphy.modules.order.entity.OrderRecord order = orderService.getById(id);
        if (order == null || order.getDeleted() == 1) {
            return R.fail("订单不存在");
        }
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setStudentId(order.getStudentId());
        vo.setOwnerId(order.getOwnerId());
        vo.setProductType(order.getProductType());
        vo.setAmount(order.getAmount());
        vo.setDealAt(order.getDealAt());
        vo.setStatus(order.getStatus());
        vo.setRemark(order.getRemark());
        vo.setCreatedAt(order.getCreatedAt());
        return R.ok(vo);
    }

    @GetMapping("/stat")
    @RequiresPerm("order:view")
    public R<OrderStatVO> stat() {
        return R.ok(orderService.getMonthlyStat());
    }

    @GetMapping("/student/{studentId}")
    @RequiresPerm("order:view")
    public R<List<OrderRecordVO>> listByStudent(@PathVariable Long studentId) {
        return R.ok(orderService.listByStudent(studentId));
    }
}
