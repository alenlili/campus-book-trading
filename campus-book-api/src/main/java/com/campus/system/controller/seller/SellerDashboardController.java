package com.campus.system.controller.seller;

import com.campus.common.result.Result;
import com.campus.system.service.seller.ISellerDashboardService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/system/seller/dashboard")
public class SellerDashboardController {
    @Autowired
    private ISellerDashboardService sellerDashboardService;

    @GetMapping("/stats")
    public Result getSellerStats(@RequestAttribute Long currentUserId) {
        return Result.success(sellerDashboardService.getSellerStats(currentUserId));
    }
}
