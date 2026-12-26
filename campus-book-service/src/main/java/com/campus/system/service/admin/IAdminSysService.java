package com.campus.system.service.admin;

import com.campus.system.entity.Category;
import com.campus.system.entity.SysAnnouncement;
import com.campus.system.entity.SysBanner;

import java.util.List;

/**
 * 后台管理端 - 系统配置中心服务接口
 */
public interface IAdminSysService {

    void addAnnouncement(SysAnnouncement announcement);

    List<SysAnnouncement> getAnnouncementList();

    void deleteAnnouncement(Integer id);

    void saveBanner(SysBanner banner);

    void removeBanner(Integer id);

    List<Category> getCategoryTree();

    void saveCategory(Category category);

    void deleteCategory(Integer id);
}