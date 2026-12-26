package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.entity.User;
import com.campus.system.service.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/system/user")
public class UserController {
    @Autowired
    private IUserService userService;

    @PostMapping("/register")
    public Result register(@RequestBody User user) {
        try {
            userService.registerUser(user);
            return Result.success("注册成功");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PostMapping("/login")
    public Result login(@RequestBody User user) {
        try {
            Map<String, Object> returnData = userService.loginUser(user);
            return Result.success(returnData);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(401, e.getMessage());
        }
    }

    @PostMapping("/adminLogin")
    public Result adminLogin(@RequestBody User user) {
        try {
            Map<String, Object> returnData = userService.loginAdmin(user);
            return Result.success(returnData);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(401, e.getMessage());
        }
    }

    // 同一接口服务本人和访客，返回字段由登录身份决定。
    @GetMapping("/info/{id}")
    public Result getUserInfo(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            User user = userService.getUserInfo(id);
            if (!id.equals(request.getAttribute("currentUserId"))) {
                user.setPhone(null);
                user.setStudentId(null);
                user.setHasPendingOfficialApply(null);
                if (!Integer.valueOf(2).equals(user.getStudentAuthStatus())) {
                    user.setSchool(null);
                    user.setCampus(null);
                }
            }
            return Result.success(user);
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        }
    }

    @PutMapping("/updateProfile")
    public Result updateProfile(@RequestBody User userReq, HttpServletRequest request) {
        Long currentUserId = Long.valueOf(request.getAttribute("currentUserId").toString());
        try {
            userService.updateProfile(userReq, currentUserId);
            return Result.success("资料更新成功");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PutMapping("/updatePassword")
    public Result updatePassword(@RequestBody Map<String, String> params, @RequestAttribute("currentUserId") Long currentUserId) {
        try {
            userService.updatePassword(params, currentUserId);
            return Result.success("密码已更新，下次请使用新密码登录");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @Autowired
    private com.campus.system.service.auth.SessionService sessions;

    @PostMapping("/logout")
    public Result<?> logout(@RequestHeader("Authorization") String header) {
        sessions.close(header.substring(7));
        return Result.success("已退出登录");
    }
}
