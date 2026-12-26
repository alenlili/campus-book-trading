package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.system.entity.SystemFeedback;
import com.campus.system.mapper.SystemFeedbackMapper;
import com.campus.system.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import com.campus.system.service.ISystemFeedbackService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 反馈与申诉提交
 */
@Service
@RequiredArgsConstructor
public class SystemFeedbackServiceImpl extends ServiceImpl<SystemFeedbackMapper, SystemFeedback> implements ISystemFeedbackService {
    private final OrderMapper orders;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitFeedback(SystemFeedback feedback, Long currentUserId) {
        Integer type = feedback.getType();
        if (type == null || type < 0 || type > 5 || (type >= 2 && feedback.getTargetId() == null)) {
            throw new IllegalArgumentException("请检查反馈类型和关联记录");
        }
        if (feedback.getContent() == null || feedback.getContent().isBlank() || feedback.getContent().length() > 2000) {
            throw new IllegalArgumentException("请填写 1 至 2000 字的反馈内容");
        }
        if (feedback.getImages() != null && !feedback.getImages().isBlank()) {
            String[] paths = feedback.getImages().split(",", -1);
            if (paths.length > 3) throw new IllegalArgumentException("最多上传三张图片");
            for (String path : paths) {
                if (!path.matches("/upload/feedback/" + currentUserId + "-[a-f0-9]{32}\\.(jpg|jpeg|png|gif|webp)")) {
                    throw new IllegalArgumentException("请选择自己上传的反馈图片");
                }
            }
        } else if (type == 1) {
            throw new IllegalArgumentException("请上传商家申请材料");
        }
        if (type == 2) {
            // 同一笔订单的买卖双方可能同时提交，串行检查保证最多一条待处理申诉。
            var order = orders.lockById(feedback.getTargetId());
            if (order == null || !(currentUserId.equals(order.getBuyerId()) || currentUserId.equals(order.getSellerId()))) {
                throw new SecurityException("仅交易双方可对该订单申诉");
            }
            if (count(new QueryWrapper<SystemFeedback>().eq("type", 2)
                    .eq("target_id", order.getId()).eq("status", 0)) > 0) {
                throw new IllegalArgumentException("该订单已有申诉在处理中，请勿重复提交");
            }
        }

        SystemFeedback submission = new SystemFeedback();
        submission.setType(type);
        submission.setUserId(currentUserId);
        submission.setStatus(0);
        if (type >= 2) submission.setTargetId(feedback.getTargetId());
        submission.setContent(feedback.getContent().trim());
        submission.setImages(feedback.getImages());
        save(submission);
    }
}
