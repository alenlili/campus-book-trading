package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.system.entity.SystemFeedback;
import com.campus.system.entity.User;
import com.campus.system.mapper.UserMapper;
import com.campus.common.utils.FileGCEngine;
import com.campus.system.service.ISystemFeedbackService;
import com.campus.system.service.IUserRelationService;
import com.campus.system.service.IUserService;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campus.common.utils.Passwords;
import com.campus.system.service.auth.CampusSites;
import com.campus.system.service.auth.SessionService;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    @Autowired
    private CampusSites sites;
    @Autowired
    private SessionService sessions;

    @Autowired
    private IUserRelationService relationService;

    @Autowired
    private ISystemFeedbackService feedbackService;

    @Autowired
    private FileGCEngine fileGCEngine;

    @Override
    @Transactional
    public void registerUser(User request) {
        // 注册只复制允许用户填写的字段，身份、评分和账号状态由平台维护。
        User user = new User();
        user.setUserType((byte) 0);
        user.setStatus(0);
        user.setPassword(Passwords.hash(request.getPassword()));
        String nickname = request.getNickname();
        if (nickname != null && nickname.length() > 50) throw new IllegalArgumentException("昵称不能超过 50 字");
        user.setNickname(nickname == null || nickname.isBlank() ? "用户" + System.currentTimeMillis() % 10000 : nickname.trim());
        if (request.getSchool() != null && !request.getSchool().isBlank()) {
            var site = sites.validate(request.getSchool(),request.getCampus(),request.getStudentId());
            user.setSchool(site.school());
            user.setCampus(site.campus());
            user.setStudentId(request.getStudentId());
            user.setUsername(site.school() + "_" + request.getStudentId());
            user.setStudentAuthStatus(1);
        } else {
            String phone = CampusSites.phone(request.getPhone() == null ? request.getUsername() : request.getPhone());
            user.setUsername(phone);
            user.setPhone(phone);
        }
        save(user);
    }

    // 学号在同一学校内唯一，校区变化不会改变登录格式。
    @Override
    public Map<String, Object> loginUser(User user) {
        // 登录标识统一从username字段读取
        String account = user.getUsername();
        if (account == null || user.getPassword() == null) {
            throw new IllegalArgumentException("账号或密码不能为空");
        }

        QueryWrapper<User> queryWrapper = new QueryWrapper<>();

        // 按登录标识选择查询方式
        if (account.contains("_")) {
            // 拆分学校和学号
            String[] parts = account.split("_", 2);
            queryWrapper.eq("school", parts[0])
                    .eq("student_id", parts[1]);
        } else {
            // 手机号可匹配历史账号名或phone字段
            queryWrapper.and(wrapper -> wrapper
                    .eq("username", account)
                    .or()
                    .eq("phone", account)
            );
        }

        User dbUser = this.getOne(queryWrapper);

        if (dbUser == null) {
            throw new SecurityException("账号或密码错误");
        }

        // 校验登录密码
        if (!Passwords.matches(user.getPassword(), dbUser.getPassword())) {
            throw new SecurityException("账号或密码错误");
        }
        ensureUserActive(dbUser);

        return buildLoginResponse(dbUser);
    }

    /**
     * 管理员专用登录：只允许使用 username + 密码，且账号必须具备管理员身份。
     */
    @Override
    public Map<String, Object> loginAdmin(User user) {
        String username = user.getUsername();
        if (username == null || username.trim().isEmpty() || user.getPassword() == null) {
            throw new IllegalArgumentException("管理员账号或密码不能为空");
        }

        User dbUser = this.getOne(new QueryWrapper<User>().eq("username", username.trim()));

        if (dbUser == null || !Passwords.matches(user.getPassword(), dbUser.getPassword())) {
            throw new SecurityException("管理员账号或密码错误");
        }
        ensureUserActive(dbUser);
        if (dbUser.getUserType() == null || dbUser.getUserType() != 2) {
            throw new SecurityException("该账号不是管理员账号");
        }

        return buildLoginResponse(dbUser);
    }

    private void ensureUserActive(User dbUser) {
        if (dbUser.getStatus() != null && dbUser.getStatus() == 1) {
            throw new SecurityException("账号已被封禁，无法登录");
        }
    }

    private Map<String, Object> buildLoginResponse(User dbUser) {
        String token = sessions.open(dbUser.getId(), null, 0);
        Map<String, Object> returnData = new HashMap<>();
        returnData.put("token", token);
        returnData.put("userId", dbUser.getId());
        returnData.put("nickname", dbUser.getNickname());
        returnData.put("userType", dbUser.getUserType());
        returnData.put("avatar", dbUser.getAvatar());
        returnData.put("bio", dbUser.getBio());
        returnData.put("gender", dbUser.getGender());
        returnData.put("phone", dbUser.getPhone());
        returnData.put("school", dbUser.getSchool());
        returnData.put("campus", dbUser.getCampus());
        returnData.put("studentId", dbUser.getStudentId());
        returnData.put("studentAuthStatus", dbUser.getStudentAuthStatus());
        return returnData;
    }

    /**
     * 查询公开主页资料
     * 返回前移除登录凭据
     */
    @Override
    public User getUserInfo(Long id) {
        User user = this.getById(id);
        if (user == null) {
            throw new IllegalArgumentException("该用户不存在或已注销");
        }

        user.setPassword(null);
        user.setUsername(null); // 隐藏登录账号

        // 作为关注目标的记录数即粉丝数
        long fans = relationService.count(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.campus.system.entity.UserRelation>()
                .eq("target_id", id)
                .eq("relation_type", 1));

        // 作为发起方的记录数即关注数
        long follows = relationService.count(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.campus.system.entity.UserRelation>()
                .eq("follower_id", id)
                .eq("relation_type", 1));

        // 将统计结果填入展示字段
        user.setFansCount((int) fans);
        user.setFollowingCount((int) follows);

        // 查询待审核的商家申请（type=1，status=0）
        long applyCount = feedbackService.count(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SystemFeedback>()
                .eq("user_id", id)
                .eq("type", 1)
                .eq("status", 0));

        user.setHasPendingOfficialApply(applyCount > 0);

        return user;
    }

    /**
     * 更新个人基础资料与外显标签
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(User userReq, Long currentUserId) {
        // 读取旧资料，以便比较头像是否变化
        User oldUser = this.getById(currentUserId);

        // 仅更新允许编辑的个人资料，不在此处变更密码、余额或认证状态
        User updateUser = new User();
        updateUser.setId(currentUserId);

        if (userReq.getNickname() != null) updateUser.setNickname(userReq.getNickname());

        // 头像变更时回收旧文件
        if (userReq.getAvatar() != null) {
            if (oldUser.getAvatar() != null && !oldUser.getAvatar().equals(userReq.getAvatar())) {
                fileGCEngine.deletePhysicalFile(oldUser.getAvatar());
            }
            updateUser.setAvatar(userReq.getAvatar());
        }

        if (userReq.getBio() != null) updateUser.setBio(userReq.getBio());
        if (userReq.getGender() != null) updateUser.setGender(userReq.getGender());

        // 变更昵称前检查是否重名
        if (userReq.getNickname() != null) {
            User existingUser = this.getOne(new QueryWrapper<User>()
                    .eq("nickname", userReq.getNickname())
                    .ne("id", currentUserId)); // 排除当前用户
            if (existingUser != null) {
                throw new IllegalArgumentException("该昵称已被他人占用");
            }
        }
        this.updateById(updateUser);
    }

    /**
     * 修改账户密码
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updatePassword(Map<String, String> params, Long currentUserId) {
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");

        if (oldPassword == null || newPassword == null || oldPassword.trim().isEmpty() || newPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("密码输入不能为空");
        }

        User user = this.getById(currentUserId);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        if (!Passwords.matches(oldPassword, user.getPassword())) {
            throw new IllegalArgumentException("原密码校验失败，拒绝修改");
        }

        User patch = new User();
        patch.setId(currentUserId);
        patch.setPassword(Passwords.hash(newPassword));
        updateById(patch);
        sessions.revokeAll(currentUserId);
    }

}
