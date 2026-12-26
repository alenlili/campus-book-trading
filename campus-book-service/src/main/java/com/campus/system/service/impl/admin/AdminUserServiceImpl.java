package com.campus.system.service.impl.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.User;
import com.campus.system.mapper.ChatMessageMapper;
import com.campus.system.mapper.UserMapper;
import com.campus.system.service.admin.IAdminUserService;
import com.campus.system.service.cache.UserAuthCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.function.BiConsumer;

/**
 * 用户与权限管理
 */
@Service
public class AdminUserServiceImpl implements IAdminUserService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private com.campus.system.service.auth.SessionService sessions;

    @Autowired
    private ChatMessageMapper chatMessageMapper;

    @Autowired
    private UserAuthCacheService userAuthCacheService;

    @Override
    public Page<User> getUserList(String nickname, Integer userType, Integer pageNum, Integer pageSize) {
        Page<User> page = new Page<>(pageNum, pageSize);
        QueryWrapper<User> qw = new QueryWrapper<>();

        // 按关键词查找用户
        if (nickname != null && !nickname.trim().isEmpty()) {
            qw.like("nickname", nickname);
        }

        // 按用户类型和账号状态筛选
        if (userType != null) {
            qw.eq("user_type", userType);
        }

        qw.orderByDesc("create_time");
        userMapper.selectPage(page, qw);

        // 管理端列表同样不返回密码哈希
        for (User user : page.getRecords()) {
            user.setPassword(null);
        }

        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeUserType(Long id, Integer targetType, Long currentAdminId, BiConsumer<Long, ChatMessage> wsPusher) {
        if (id.equals(currentAdminId)) {
            throw new SecurityException("不能修改自身权限");
        }

        if (targetType == null || (targetType != 0 && targetType != 1)) throw new IllegalArgumentException("用户类型无效");
        byte finalTargetType = targetType.byteValue();

        User user = userMapper.selectById(id);
        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        Byte oldType = user.getUserType();
        if (oldType == 2) throw new SecurityException("不能更改管理员身份");
        // 只更新身份，避免覆盖用户同时修改的资料或密码。
        User changed = new User();
        changed.setId(id);
        changed.setUserType(finalTargetType);
        userMapper.updateById(changed);
        userAuthCacheService.invalidateUserAuth(id);

        if (finalTargetType == 1 && oldType == 0) {
            sendSystemNotice(id, "【认证通过】恭喜！您的“一手认证商家”身份已正式生效，现在您可以发布一手/电子书籍，并专享物流发货与包邮特权。", wsPusher);
        } else if (finalTargetType == 0 && oldType == 1) {
            sendSystemNotice(id, "【权限降级】您的“一手认证商家”资格已被管理员回收，已恢复为个人闲置(C2C)身份。", wsPusher);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeUserStatus(Long id, Integer targetStatus, Long currentAdminId) {
        if (id.equals(currentAdminId)) {
            throw new SecurityException("管理员不能封禁自己");
        }

        User user = userMapper.selectById(id);
        if (user == null) {
            throw new IllegalArgumentException("目标不存在");
        }

        if (targetStatus == null || (targetStatus != 0 && targetStatus != 1)) throw new IllegalArgumentException("账号状态无效");
        if (user.getUserType() == 2) throw new SecurityException("不能封禁管理员");
        User changed = new User();
        changed.setId(id);
        changed.setStatus(targetStatus);
        userMapper.updateById(changed);
        if (targetStatus == 1) sessions.revokeAll(id);
        userAuthCacheService.invalidateUserAuth(id);
    }

    /**
     * 保存权限变动通知，并推送给在线用户
     */
    private void sendSystemNotice(Long toUserId, String content, BiConsumer<Long, ChatMessage> wsPusher) {
        ChatMessage msg = new ChatMessage();
        msg.setFromUserId(0L);
        msg.setToUserId(toUserId);
        msg.setMsgType(1);
        msg.setContent(content);
        msg.setIsRead((byte) 0);
        msg.setCreateTime(LocalDateTime.now());

        chatMessageMapper.insert(msg);

        if (wsPusher != null) {
            wsPusher.accept(toUserId, msg);
        }
    }
}
