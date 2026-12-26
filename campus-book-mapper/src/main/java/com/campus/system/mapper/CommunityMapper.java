package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.system.entity.Community;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CommunityMapper extends BaseMapper<Community> {

    /**
     * 原子更新社区成员数量
     * @param communityId 社区ID
     * @param delta 变化量 (1 或 -1)
     */
    @Update("UPDATE community SET member_count = member_count + (#{delta}) WHERE id = #{communityId}")
    int updateMemberCount(@Param("communityId") Long communityId, @Param("delta") Integer delta);
}