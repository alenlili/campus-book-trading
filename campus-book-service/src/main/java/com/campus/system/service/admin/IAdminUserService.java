package com.campus.system.service.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.User;

import java.util.function.BiConsumer;

/**
 * 后台管理端 - 用户与权限大厅服务接口
 */
public interface IAdminUserService {

    Page<User> getUserList(String nickname, Integer userType, Integer pageNum, Integer pageSize);

    void changeUserType(Long id, Integer targetType, Long currentAdminId, BiConsumer<Long, ChatMessage> wsPusher);

    void changeUserStatus(Long id, Integer targetStatus, Long currentAdminId);
}