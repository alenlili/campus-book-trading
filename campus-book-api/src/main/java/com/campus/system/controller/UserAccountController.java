package com.campus.system.controller;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.campus.common.result.Result;
import com.campus.common.utils.Passwords;
import com.campus.system.entity.User;
import com.campus.system.service.IUserService;
import com.campus.system.service.auth.CampusSites;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/system/user")
@RequiredArgsConstructor
public class UserAccountController {
    private final IUserService users;
    private final CampusSites sites;

    @GetMapping("/sites")
    public Result<?> sites() {
        return Result.success(sites.list());
    }

    private User account(long userId) {
        User user = users.getById(userId);
        if (user.getUserType() == 2) throw new SecurityException("管理员请使用后台账号登录");
        return user;
    }

    private String checkedPhone(User user, String value, String password) {
        if (!Passwords.matches(password,user.getPassword())) throw new IllegalArgumentException("当前登录密码不正确");
        return CampusSites.phone(value);
    }

    @PostMapping("/account/phone/bind")
    public Result<?> bindPhone(@RequestAttribute Long currentUserId, @RequestBody Map<String,String> form) {
        User user = account(currentUserId);
        String phone = checkedPhone(user,form.get("phone"),form.get("password"));
        users.update(new UpdateWrapper<User>().eq("id",currentUserId).set("phone",phone).set("username",phone));
        return Result.success("手机号绑定成功");
    }

    @PostMapping("/account/phone/unbind")
    public Result<?> unbindPhone(@RequestAttribute Long currentUserId) {
        User user = account(currentUserId);
        if (user.getSchool() == null || user.getStudentId() == null) return Result.error(400,"需要保留一种登录方式");
        users.update(new UpdateWrapper<User>().eq("id",currentUserId).set("phone",null)
                .set("username",user.getSchool()+"_"+user.getStudentId()));
        return Result.success("手机号已解绑");
    }

    @PostMapping("/account/school/auth")
    public Result<?> authSchool(@RequestAttribute Long currentUserId, @RequestBody Map<String,String> form) {
        User user = account(currentUserId);
        var site = sites.validate(form.get("school"),form.get("campus"),form.get("studentId"));
        // 换校后原认证不能沿用。管理员通过申请前，账号只可使用公共圈。
        users.update(new UpdateWrapper<User>().eq("id",currentUserId)
                .set("school",site.school()).set("campus",site.campus()).set("student_id",form.get("studentId"))
                .set("student_auth_status",1).set(user.getPhone()==null,"username",site.school()+"_"+form.get("studentId")));
        return Result.success("申请已提交，请等待管理员审核");
    }

    @PostMapping("/account/school/unbind")
    public Result<?> unbindSchool(@RequestAttribute Long currentUserId, @RequestBody Map<String,String> form) {
        User user = account(currentUserId);
        String phone = user.getPhone() != null ? user.getPhone() : checkedPhone(user,form.get("newPhone"),form.get("password"));
        users.update(new UpdateWrapper<User>().eq("id",currentUserId).set("phone",phone).set("username",phone)
                .set("school",null).set("student_id",null).set("campus","").set("student_auth_status",0));
        return Result.success("学校认证已解绑");
    }
}
