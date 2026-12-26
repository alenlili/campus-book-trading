package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.system.entity.Category;
import com.campus.system.mapper.CategoryMapper;
import com.campus.system.service.ICategoryService;
import com.campus.system.service.cache.RedisCacheKeys;
import com.campus.system.service.cache.RedisCacheService;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements ICategoryService {
    @Autowired
    private RedisCacheService redisCacheService;

    @Override
    public List<Category> getCategoryList() {
        return redisCacheService.getOrLoad(
                RedisCacheKeys.CATEGORY_LIST,
                new TypeReference<List<Category>>() {
                },
                Duration.ofHours(6),
                this::loadCategoryList
        );
    }

    private List<Category> loadCategoryList() {
        QueryWrapper<Category> queryWrapper = new QueryWrapper<>();
        queryWrapper.orderByAsc("sort_order");
        return this.list(queryWrapper);
    }
}
