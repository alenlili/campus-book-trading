package com.campus.system.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.common.result.Result;
import com.campus.system.entity.Order;
import com.campus.system.service.admin.IAdminOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/system/admin/order")
public class AdminOrderController {
    @Autowired
    private IAdminOrderService adminOrderService;

    @GetMapping("/list")
    public Result getOrderList(
            @RequestParam(value = "orderSn", required = false) String orderSn,
            @RequestParam(value = "orderStatus", required = false) Integer orderStatus,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize){

        Page<Order> page = adminOrderService.getOrderList(orderSn, orderStatus, pageNum, pageSize);
        return Result.success(page);
    }

    @PutMapping("/forceCancel/{id}")
    public Result forceCancel(@PathVariable("id") Long id, @RequestBody(required = false) Map<String, String> params) {
        try {
            adminOrderService.forceCancel(id, params);
            return Result.success("交易终止，状态机已锁定");
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        } catch (IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @GetMapping("/detail/{id}")
    public Result getOrderDetail(@PathVariable("id") Long id) {
        try {
            Map<String, Object> detail = adminOrderService.getOrderDetail(id);
            return Result.success(detail);
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        }
    }
}
