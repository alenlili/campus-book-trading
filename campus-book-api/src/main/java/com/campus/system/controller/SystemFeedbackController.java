package com.campus.system.controller;

import com.campus.system.entity.SystemFeedback;
import com.campus.system.service.ISystemFeedbackService;
import com.campus.common.result.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/system/feedback")
public class SystemFeedbackController {
    @Autowired
    private ISystemFeedbackService feedbackService;

    @PostMapping("/submit")
    public Result submitFeedback(@RequestBody SystemFeedback feedback, HttpServletRequest request) {
        try {
            Long currentUserId = Long.valueOf(request.getAttribute("currentUserId").toString());
            feedbackService.submitFeedback(feedback, currentUserId);
            return Result.success("提交成功，请等待系统审核");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }
}
