package com.campus.system.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.common.result.Result;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.SystemFeedback;
import com.campus.system.service.admin.IAdminFeedbackService;
import com.campus.system.websocket.ChatWebSocketServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/system/admin/feedback")
public class AdminFeedbackController {
    @Autowired
    private IAdminFeedbackService adminFeedbackService;

    @Autowired
    private ChatWebSocketServer chatSocket;

    @GetMapping("/list")
    public Result getList(
            @RequestParam(value = "type", required = false) Integer type,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {

        Page<SystemFeedback> page = adminFeedbackService.getFeedbackList(type, status, pageNum, pageSize);
        return Result.success(page);
    }

    @PutMapping("/handle/{id}")
    public Result handleFeedback(@PathVariable("id") Long id, @RequestBody Map<String, Object> params) {
        try {
            Integer targetStatus = (Integer) params.get("status");
            String adminReply = (String) params.get("adminReply");

            adminFeedbackService.handleFeedback(id, targetStatus, adminReply, chatSocket::sendToUser);
            return Result.success("处理完毕");
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        }
    }
}
