package com.campus.system.service.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.SystemFeedback;

import java.util.function.BiConsumer;

/**
 * 后台管理端 - 全能反馈仲裁中心服务接口
 */
public interface IAdminFeedbackService {

    Page<SystemFeedback> getFeedbackList(Integer type, Integer status, Integer pageNum, Integer pageSize);

    void handleFeedback(Long id, Integer targetStatus, String adminReply, BiConsumer<Long, ChatMessage> wsPusher);
}