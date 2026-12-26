package com.campus.system.controller.admin;

import com.campus.common.result.Result;
import com.campus.system.entity.ChatMessage;
import com.campus.system.service.admin.IAdminChatService;
import com.campus.system.websocket.ChatWebSocketServer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

@RestController
@RequestMapping("/system/admin/chat")
public class AdminChatController {
    @Autowired
    private IAdminChatService adminChatService;

    @Autowired
    private ChatWebSocketServer chatSocket;

    private Long getUserId(HttpServletRequest request) {
        return Long.valueOf(request.getAttribute("currentUserId").toString());
    }

    // 客服回复统一显示为系统助手，实际操作员留在消息记录中。
    @PostMapping("/reply")
    public Result replyUser(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        Long adminId = getUserId(request);
        Long toUserId = Long.valueOf(params.get("toUserId").toString());
        String content = params.get("content").toString();

        ChatMessage msg = adminChatService.replyUser(adminId, toUserId, content, chatSocket::sendToUser);
        return Result.success(msg);
    }

    @GetMapping("/sessions")
    public Result getSessions() {
        List<Map<String, Object>> result = adminChatService.getSessions();
        return Result.success(result);
    }

    @GetMapping("/history/{userId}")
    public Result getServiceHistory(@PathVariable("userId") Long userId) {
        List<ChatMessage> list = adminChatService.getServiceHistory(userId);
        return Result.success(list);
    }

    @PostMapping("/end")
    public Result endService(@RequestBody Map<String, Object> params) {
        Long toUserId = Long.valueOf(params.get("toUserId").toString());
        adminChatService.endService(toUserId, chatSocket::sendToUser);
        return Result.success("服务已结束");
    }
}
