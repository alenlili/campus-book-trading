package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.CommunityRelation;

public interface ICommunityRelationService extends IService<CommunityRelation> {

    boolean toggleAction(Long userId, Integer targetType, Long targetId, Integer relationType);

}
