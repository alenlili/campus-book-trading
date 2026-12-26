package com.campus.system.controller.seller;

import com.campus.common.result.Result;
import com.campus.system.service.seller.ISellerOrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/system/seller/order")
public class SellerOrderController {
    @Autowired
    private ISellerOrderService sellerOrderService;

    private Long getUserId(HttpServletRequest request) {
        Object userIdObj = request.getAttribute("currentUserId");
        if (userIdObj == null) {
            throw new SecurityException("身份校验失败");
        }
        return Long.valueOf(userIdObj.toString());
    }

    @GetMapping("/list")
    public Result getMyOrderList(
            @RequestParam(value = "orderSn", required = false) String orderSn,
            @RequestParam(value = "orderStatus", required = false) Integer orderStatus,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        try {
            Map<String, Object> resData = sellerOrderService.getMyOrderList(orderSn, orderStatus, pageNum, pageSize, getUserId(request));
            return Result.success(resData);
        } catch (SecurityException e) {
            return Result.error(401, e.getMessage());
        }
    }
}
