package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.SysAnnouncement;

import java.util.List;

/**
 * 系统公告服务类接口
 */
public interface ISysAnnouncementService extends IService<SysAnnouncement> {

    List<SysAnnouncement> getRecentAnnouncements();
}
