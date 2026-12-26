package com.campus.system.controller.admin;

import com.campus.common.result.Result;
import com.campus.system.service.admin.IAdminDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/system/admin/dashboard")
public class AdminDashboardController {
    @Autowired
    private IAdminDashboardService adminDashboardService;

    @GetMapping("/stats")
    public Result getDashboardStats() {
        Map<String, Object> data = adminDashboardService.getDashboardStats();
        return Result.success(data);
    }
}
