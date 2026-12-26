package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.SystemFeedback;

/** 商家入驻、订单申诉和内容举报共用审核记录。 */
public interface ISystemFeedbackService extends IService<SystemFeedback> {
    void submitFeedback(SystemFeedback feedback, Long currentUserId);
}
