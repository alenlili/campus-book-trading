package com.campus.system.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.common.result.Result;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.User;
import com.campus.system.service.admin.IAdminUserService;
import com.campus.system.websocket.ChatWebSocketServer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/system/admin/user")
public class AdminUserController {
    @Autowired
    private IAdminUserService adminUserService;

    @Autowired
    private ChatWebSocketServer chatSocket;

    // 内部安全工具：获取当前操作的管理员ID
    private Long getAdminId(HttpServletRequest request) {
        return Long.valueOf(request.getAttribute("currentUserId").toString());
    }

    @GetMapping("/list")
    public Result getUserList(
            @RequestParam(value = "nickname", required = false) String nickname,
            @RequestParam(value = "userType", required = false) Integer userType,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {

        Page<User> page = adminUserService.getUserList(nickname, userType, pageNum, pageSize);
        return Result.success(page);
    }

    @PutMapping("/type/{id}")
    public Result changeUserType(@PathVariable("id") Long id, @RequestBody Map<String, Integer> params, HttpServletRequest request) {
        try {
            adminUserService.changeUserType(id, params.get("userType"), getAdminId(request), chatSocket::sendToUser);
            return Result.success("用户身份已更新");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        }
    }

    @PutMapping("/status/{id}")
    public Result changeUserStatus(@PathVariable("id") Long id, @RequestBody Map<String, Integer> params, HttpServletRequest request) {
        try {
            int targetStatus = params.get("status");
            adminUserService.changeUserStatus(id, targetStatus, getAdminId(request));
            return Result.success(targetStatus == 1 ? "账号已封禁" : "账号已解封");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        }
    }

    @Autowired
    private com.campus.system.service.IUserService users;

    @PutMapping("/student/{id}")
    public Result<?> verify(@PathVariable Long id, @RequestBody Map<String,String> form) {
        // 审核期间用户可能重新提交其他学校的申请，按管理员所见内容做条件更新。
        boolean changed = users.lambdaUpdate().eq(com.campus.system.entity.User::getId,id)
                .eq(User::getSchool,form.get("school")).eq(User::getCampus,form.get("campus"))
                .eq(User::getStudentId,form.get("studentId")).eq(User::getStudentAuthStatus,1)
                .set(User::getStudentAuthStatus,"approve".equals(form.get("decision")) ? 2 : 0).update();
        return changed ? Result.success("审核完成") : Result.error(409,"申请已变更，请刷新后再审核");
    }
}
