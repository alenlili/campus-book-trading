package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.service.ISysAnnouncementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/announcement")
public class SysAnnouncementController {
    @Autowired
    private ISysAnnouncementService announcementService;

    @GetMapping("/recent")
    public Result getRecentAnnouncements() {
        return Result.success(announcementService.getRecentAnnouncements());
    }
}
