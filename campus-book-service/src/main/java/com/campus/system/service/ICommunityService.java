package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.Community;
import java.util.List;

public interface ICommunityService extends IService<Community> {
    Community openOrGetPersonalSpace(Long userId);
    void updateSpaceCover(Long userId, String newCoverImage);
    List<Community> getCommunityList(Integer type);
}
