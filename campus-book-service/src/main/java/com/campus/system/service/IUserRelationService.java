package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.UserRelation;
import com.campus.system.entity.dto.UserSimpleDTO;
import java.util.List;

public interface IUserRelationService extends IService<UserRelation> {
    /**
     * 获取双向黑名单集合 (我拉黑的人 + 拉黑我的人)
     * 用于商品流、评论区的无感过滤
     */
    List<Long> getMutualBlacklistIds(Long userId);

    void doAction(Long myId, Long targetId, Integer action);

    int getRelationStatus(Long myId, Long targetId);

    List<UserSimpleDTO> getRelationList(Long myId, Long targetUserId, Integer type, String keyword);

    List<UserSimpleDTO> getBlacklist(Long myId);
}
