package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.SysBanner;

import java.util.List;
import java.util.Map;

/**
 * 轮播图服务类接口
 */
public interface ISysBannerService extends IService<SysBanner> {

    List<Map<String, Object>> getBannerList();
}
