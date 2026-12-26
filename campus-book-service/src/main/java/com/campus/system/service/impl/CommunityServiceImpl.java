package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.system.entity.Community;
import com.campus.system.entity.User;
import com.campus.system.mapper.CommunityMapper;
import com.campus.system.mapper.UserMapper;
import com.campus.common.utils.FileGCEngine;
import com.campus.system.service.ICommunityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CommunityServiceImpl extends ServiceImpl<CommunityMapper, Community> implements ICommunityService {
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private FileGCEngine fileGCEngine;

    @Override
    public Community openOrGetPersonalSpace(Long userId) {
        // 检查个人空间是否已开通
        QueryWrapper<Community> qw = new QueryWrapper<>();
        qw.eq("type", 0).eq("owner_id", userId);
        Community existSpace = this.getOne(qw);

        if (existSpace != null) {
            // 已有空间时同步最新个人简介
            User user = userMapper.selectById(userId);
            if (user != null && user.getBio() != null && !user.getBio().equals(existSpace.getDescription())) {
                existSpace.setDescription(user.getBio());
                this.updateById(existSpace);
            }
            return existSpace;
        }

        // 首次访问时创建个人空间
        User user = userMapper.selectById(userId);
        if (user == null) throw new IllegalArgumentException("用户异常");

        Community newSpace = new Community();
        newSpace.setName(user.getNickname() + " 的个人空间");
        newSpace.setType(0); // type=0 代表个人动态
        newSpace.setOwnerId(userId); // 绑定空间所属用户
        newSpace.setCoverImage(""); // 默认留空，让前端展示默认图
        newSpace.setDescription(user.getBio() != null ? user.getBio() : "这个人很懒，什么都没写~");
        newSpace.setMemberCount(1); // 自己是唯一成员
        newSpace.setCreateTime(LocalDateTime.now());

        this.save(newSpace);
        return newSpace;
    }

    @Override
    public void updateSpaceCover(Long userId, String newCoverImage) {
        QueryWrapper<Community> qw = new QueryWrapper<>();
        qw.eq("type", 0).eq("owner_id", userId);
        Community space = this.getOne(qw);

        if (space == null) {
            throw new IllegalArgumentException("请先开通个人空间");
        }

        // 比对新旧封面，回收被替换的图片
        if (space.getCoverImage() != null && !space.getCoverImage().trim().isEmpty()) {
            fileGCEngine.compareAndDestroy(space.getCoverImage(), newCoverImage);
        }

        space.setCoverImage(newCoverImage);
        this.updateById(space);
    }

    @Override
    public List<Community> getCommunityList(Integer type) {
        QueryWrapper<Community> qw = new QueryWrapper<>();
        // 未指定类型时仅查询公共圈子，排除个人空间（type=0）
        if (type != null) {
            qw.eq("type", type);
        } else {
            qw.ne("type", 0);
        }
        qw.orderByDesc("member_count"); // 按热度排序
        return this.list(qw);
    }
}
