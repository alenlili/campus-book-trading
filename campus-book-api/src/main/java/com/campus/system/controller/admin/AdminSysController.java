package com.campus.system.controller.admin;

import com.campus.common.result.Result;
import com.campus.system.entity.Category;
import com.campus.system.entity.SysAnnouncement;
import com.campus.system.entity.SysBanner;
import com.campus.system.service.admin.IAdminSysService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/system/admin/config")
public class AdminSysController {
    @Autowired
    private IAdminSysService adminSysService;

    // 系统公告

    @PostMapping("/announcement")
    public Result addAnnouncement(@RequestBody SysAnnouncement announcement) {
        adminSysService.addAnnouncement(announcement);
        // 此处无需循环插入 chat_message
        // 只需要在前端获取消息列表时，额外拉取一下 sys_announcement 即可
        return Result.success("全局公告已发布");
    }

    @GetMapping("/announcement/list")
    public Result getAnnouncementList() {
        return Result.success(adminSysService.getAnnouncementList());
    }

    @DeleteMapping("/announcement/{id}")
    public Result deleteAnnouncement(@PathVariable("id") Integer id) {
        adminSysService.deleteAnnouncement(id);
        return Result.success("公告已撤回并删除");
    }

    // 首页轮播

    @PostMapping("/banner")
    public Result saveBanner(@RequestBody SysBanner banner) {
        try {
            adminSysService.saveBanner(banner);
            return Result.success("轮播配置已保存");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @DeleteMapping("/banner/{id}")
    public Result removeBanner(@PathVariable("id") Integer id) {
        adminSysService.removeBanner(id);
        return Result.success("轮播项已移除");
    }

    // 图书分类

    @GetMapping("/category/tree")
    public Result getCategoryTree() {
        // 简单返回平铺数据，前端 el-table 支持 tree-props 自动转换
        List<Category> all = adminSysService.getCategoryTree();
        return Result.success(all);
    }

    @PostMapping("/category")
    public Result saveCategory(@RequestBody Category category) {
        adminSysService.saveCategory(category);
        return Result.success("分类信息已更新");
    }

    @DeleteMapping("/category/{id}")
    public Result deleteCategory(@PathVariable("id") Integer id) {
        try {
            adminSysService.deleteCategory(id);
            return Result.success("分类已移除");
        } catch (IllegalStateException e) {
            return Result.error(400, e.getMessage());
        }
    }
}
