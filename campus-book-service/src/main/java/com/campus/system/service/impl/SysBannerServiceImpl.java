package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.system.entity.Book;
import com.campus.system.entity.SysBanner;
import com.campus.system.mapper.SysBannerMapper;
import com.campus.system.service.IBookService;
import com.campus.system.service.ISysBannerService;
import com.campus.system.service.cache.RedisCacheKeys;
import com.campus.system.service.cache.RedisCacheService;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SysBannerServiceImpl extends ServiceImpl<SysBannerMapper, SysBanner> implements ISysBannerService {
    @Autowired
    private IBookService bookService;

    @Autowired
    private RedisCacheService redisCacheService;

    @Override
    public List<Map<String, Object>> getBannerList() {
        return redisCacheService.getOrLoad(
                RedisCacheKeys.BANNER_LIST,
                new TypeReference<List<Map<String, Object>>>() {
                },
                Duration.ofMinutes(10),
                this::loadBannerList
        );
    }

    private List<Map<String, Object>> loadBannerList() {
        List<SysBanner> banners = this.list(
                new QueryWrapper<SysBanner>().orderByAsc("sort_order")
        );

        List<Map<String, Object>> resultList = new ArrayList<>();
        for (SysBanner banner : banners) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", banner.getId());
            map.put("bookId", banner.getBookId());
            map.put("customImage", banner.getCustomImage());
            map.put("sortOrder", banner.getSortOrder());

            Book book = bookService.getById(banner.getBookId());
            map.put("bookCover", book != null ? book.getCoverImage() : "");

            resultList.add(map);
        }
        return resultList;
    }
}
