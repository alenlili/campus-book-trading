package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.system.entity.SysAnnouncement;
import com.campus.system.mapper.SysAnnouncementMapper;
import com.campus.system.service.ISysAnnouncementService;
import com.campus.system.service.cache.RedisCacheKeys;
import com.campus.system.service.cache.RedisCacheService;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Service
public class SysAnnouncementServiceImpl extends ServiceImpl<SysAnnouncementMapper, SysAnnouncement> implements ISysAnnouncementService {
    @Autowired
    private RedisCacheService redisCacheService;

    @Override
    public List<SysAnnouncement> getRecentAnnouncements() {
        return redisCacheService.getOrLoad(
                RedisCacheKeys.ANNOUNCEMENT_RECENT,
                new TypeReference<List<SysAnnouncement>>() {
                },
                Duration.ofMinutes(10),
                this::loadRecentAnnouncements
        );
    }

    private List<SysAnnouncement> loadRecentAnnouncements() {
        QueryWrapper<SysAnnouncement> qw = new QueryWrapper<>();
        qw.orderByDesc("id").last("limit 5");
        return this.list(qw);
    }
}
