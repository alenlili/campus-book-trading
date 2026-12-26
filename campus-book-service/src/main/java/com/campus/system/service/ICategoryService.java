package com.campus.system.service;

import com.campus.system.entity.Category;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.List;

public interface ICategoryService extends IService<Category> {
    List<Category> getCategoryList();

}
