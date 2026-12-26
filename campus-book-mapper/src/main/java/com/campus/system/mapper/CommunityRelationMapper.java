package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.system.entity.CommunityRelation;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper
public interface CommunityRelationMapper extends BaseMapper<CommunityRelation> {

    // 同一个用户可以既点赞又收藏，按目标归组，避免每种动作再查一次。
    default Map<Long, Set<Integer>> actions(Long userId, int targetType, Collection<Long> ids) {
        if (userId == null || ids.isEmpty()) return Map.of();
        return selectList(new QueryWrapper<CommunityRelation>()
                .select("target_id", "relation_type")
                .eq("user_id", userId).eq("target_type", targetType)
                .in("target_id", ids)).stream()
                .collect(Collectors.groupingBy(CommunityRelation::getTargetId,
                        Collectors.mapping(CommunityRelation::getRelationType, Collectors.toSet())));
    }
}
