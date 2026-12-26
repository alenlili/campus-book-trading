package com.campus.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.common.result.Result;
import com.campus.system.websocket.ChatWebSocketServer;
import com.campus.system.entity.*;
import com.campus.system.service.*;
import com.campus.system.entity.dto.OrderDetailDTO;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import com.campus.system.payment.AlipaySandbox;
import com.campus.system.payment.PaymentService;

@RestController
@RequestMapping("/system/order")
public class OrderController {
    @Autowired
    private IOrderService orderService;
    @Autowired
    private PaymentService payments;
    @Autowired
    private AlipaySandbox gateway;

    @GetMapping("/paymentMode")
    public Result paymentMode() {
        return Result.success(Map.of("sandbox", gateway.enabled()));
    }

    @PostMapping("/checkout")
    public Result checkout(@RequestBody Map<String, List<Long>> body,
                           @RequestParam(value = "start", defaultValue = "false") boolean start,
                           HttpServletRequest request) {
        try {
            return Result.success(payments.checkout(body.get("orderIds"), getUserId(request), start));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return Result.error(400, ex.getMessage());
        }
    }

    // 只有支付宝异步表单走这个入口。同步跳转和前端按钮都无权标记已付款。
    @PostMapping(value = "/alipay/notify", consumes = "application/x-www-form-urlencoded", produces = "text/plain")
    public String notifyPayment(HttpServletRequest request) {
        try {
            Map<String, String> fields = new java.util.HashMap<>();
            for (var entry : request.getParameterMap().entrySet()) {
                if (entry.getValue().length != 1) return "failure";
                fields.put(entry.getKey(), entry.getValue()[0]);
            }
            payments.accept(gateway.verify(fields), chatSocket::sendToUser);
            return "success";
        } catch (Exception ex) {
            return "failure";
        }
    }

    @Autowired
    private ChatWebSocketServer chatSocket;

    private Long getUserId(HttpServletRequest request) {
        return Long.valueOf(request.getAttribute("currentUserId").toString());
    }

    @PostMapping("/create")
    public Result createOrder(@RequestBody Order orderRequest, HttpServletRequest request) {
        try {
            Long orderId = orderService.createOrder(orderRequest, getUserId(request), chatSocket::sendToUser);

            return Result.success(orderId);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PostMapping("/batchCreate")
    public Result batchCreateOrder(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
        try {
            // 每种商品生成独立订单，收银台可合并支付。
            List<Long> createdOrderIds = orderService.batchCreateOrder(payload, getUserId(request));
            return Result.success(createdOrderIds);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PostMapping("/mockPay")
    public Result mockPayOrders(@RequestBody Map<String, List<Long>> payload, HttpServletRequest request) {
        try {
            orderService.mockPayOrders(payload.get("orderIds"), getUserId(request), chatSocket::sendToUser);
            return Result.success("支付成功");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result list(@RequestParam("role") String role, HttpServletRequest request) {
        try {
            List<Order> resultList = orderService.getOrderList(role, getUserId(request));
            return Result.success(resultList);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PutMapping("/hide/{id}")
    public Result hideOrder(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            orderService.hideOrder(id, getUserId(request));
            return Result.success("订单已从您的列表中移除");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @GetMapping("/detail/{id}")
    public Result getOrderDetail(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            OrderDetailDTO dto = orderService.getOrderDetail(id, getUserId(request));
            return Result.success(dto); // 返回丰满的 DTO 而不是干瘪的 Order
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(404, e.getMessage());
        }
    }

    @PutMapping("/deliver/{id}")
    public Result deliverOrder(@PathVariable("id") Long id, @RequestBody Map<String, String> params, HttpServletRequest request){
        try {
            orderService.deliverOrder(id, params, getUserId(request), chatSocket::sendToUser);
            return Result.success("发货成功");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PutMapping("/receive/{id}")
    public Result receiveOrder(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            orderService.receiveOrder(id, getUserId(request), chatSocket::sendToUser);
            return Result.success("已确认收货，交易完成");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PutMapping("/cancel/{id}")
    public Result cancelOrder(@PathVariable("id") Long id, @RequestBody(required = false) Map<String, String> params, HttpServletRequest request) {
        try {
            orderService.cancelOrder(id, params, getUserId(request), chatSocket::sendToUser);
            return Result.success("订单已取消");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @GetMapping("/activeChatOrders/{targetUserId}")
    public Result getActiveChatOrders(@PathVariable("targetUserId") Long targetUserId, HttpServletRequest request) {
        List<Order> activeOrders = orderService.getActiveChatOrders(targetUserId, getUserId(request));
        return Result.success(activeOrders);
    }

    @GetMapping("/list/pending_review")
    public Result getPendingReviewOrders(HttpServletRequest request) {
        List<Map<String, Object>> resultList = orderService.getPendingReviewOrders(getUserId(request));
        return Result.success(resultList);
    }

    @PostMapping("/payFreight")
    public Result payFreight(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        try {
            orderService.payFreight(params, getUserId(request), chatSocket::sendToUser);
            return Result.success("运费补交成功");
        } catch (IllegalArgumentException | IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @GetMapping("/ebook_library")
    public Result getEbookLibrary(HttpServletRequest request) {
        List<Map<String, Object>> libraryList = orderService.getEbookLibrary(getUserId(request));
        return Result.success(libraryList);
    }
}
