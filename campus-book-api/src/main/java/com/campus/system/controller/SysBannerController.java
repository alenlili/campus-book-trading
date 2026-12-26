package com.campus.system.controller;

import com.campus.system.service.ISysBannerService;
import com.campus.common.result.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/banner")
public class SysBannerController {
    @Autowired
    private ISysBannerService bannerService;

    @GetMapping("/list")
    public Result getBannerList() {
        return Result.success(bannerService.getBannerList());
    }
}
