package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.system.entity.SysAnnouncement;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统公告 Mapper 接口
 * 继承 BaseMapper 获取基础 CRUD 能力
 */
@Mapper
public interface SysAnnouncementMapper extends BaseMapper<SysAnnouncement> {
}