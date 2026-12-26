package com.campus.system.service.impl.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.system.entity.Book;
import com.campus.system.entity.Category;
import com.campus.system.entity.SysAnnouncement;
import com.campus.system.entity.SysBanner;
import com.campus.system.mapper.BookMapper;
import com.campus.system.mapper.CategoryMapper;
import com.campus.system.mapper.SysAnnouncementMapper;
import com.campus.system.mapper.SysBannerMapper;
import com.campus.system.service.admin.IAdminSysService;
import com.campus.system.service.cache.RedisCacheKeys;
import com.campus.system.service.cache.RedisCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminSysServiceImpl implements IAdminSysService {
    @Autowired
    private SysAnnouncementMapper announcementMapper;

    @Autowired
    private SysBannerMapper bannerMapper;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private BookMapper bookMapper;

    @Autowired
    private RedisCacheService redisCacheService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addAnnouncement(SysAnnouncement announcement) {
        announcementMapper.insert(announcement);
        redisCacheService.delete(RedisCacheKeys.ANNOUNCEMENT_RECENT);
    }

    @Override
    public List<SysAnnouncement> getAnnouncementList() {
        return announcementMapper.selectList(
                new QueryWrapper<SysAnnouncement>().orderByDesc("create_time")
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAnnouncement(Integer id) {
        announcementMapper.deleteById(id);
        redisCacheService.delete(RedisCacheKeys.ANNOUNCEMENT_RECENT);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveBanner(SysBanner banner) {
        Book book = bookMapper.selectById(banner.getBookId());
        if (book == null) {
            throw new IllegalArgumentException("关联的书籍ID不存在");
        }

        if (banner.getId() == null) {
            bannerMapper.insert(banner);
        } else {
            bannerMapper.updateById(banner);
        }
        redisCacheService.delete(RedisCacheKeys.BANNER_LIST);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeBanner(Integer id) {
        bannerMapper.deleteById(id);
        redisCacheService.delete(RedisCacheKeys.BANNER_LIST);
    }

    @Override
    public List<Category> getCategoryTree() {
        return categoryMapper.selectList(new QueryWrapper<Category>().orderByAsc("sort_order"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveCategory(Category category) {
        if (category.getId() == null) {
            categoryMapper.insert(category);
        } else {
            categoryMapper.updateById(category);
        }
        redisCacheService.delete(RedisCacheKeys.CATEGORY_LIST);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Integer id) {
        long count = categoryMapper.selectCount(new QueryWrapper<Category>().eq("parent_id", id));
        if (count > 0) {
            throw new IllegalStateException("请先删除子分类");
        }

        categoryMapper.deleteById(id);
        redisCacheService.delete(RedisCacheKeys.CATEGORY_LIST);
    }
}
