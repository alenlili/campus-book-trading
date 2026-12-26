package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.system.entity.UserRelation;
import com.campus.system.entity.dto.UserSimpleDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserRelationMapper extends BaseMapper<UserRelation> {

    /**
     * 查看自己的关注和粉丝时，允许按昵称搜索。
     */
    @Select("<script>" +
            "SELECT u.id, u.nickname, u.avatar, u.bio " +
            "FROM user_relation r " +
            "JOIN user u ON <if test='type == 1'>r.target_id = u.id</if><if test='type == 2'>r.follower_id = u.id</if> " +
            "WHERE <if test='type == 1'>r.follower_id = #{userId}</if><if test='type == 2'>r.target_id = #{userId}</if> " +
            "AND r.relation_type = 1 " +
            "<if test='keyword != null and keyword != \"\"'> " +
            "AND u.nickname LIKE CONCAT('%', #{keyword}, '%') " +
            "</if> " +
            "ORDER BY r.create_time DESC " +
            "</script>")
    List<UserSimpleDTO> getRelationList(@Param("userId") Long userId,
                                        @Param("type") Integer type,
                                        @Param("keyword") String keyword);

    /**
     * 他人主页只展示最近的 20 条记录。
     */
    @Select("<script>" +
            "SELECT u.id, u.nickname, u.avatar, u.bio " +
            "FROM user_relation r " +
            "JOIN user u ON <if test='type == 1'>r.target_id = u.id</if><if test='type == 2'>r.follower_id = u.id</if> " +
            "WHERE <if test='type == 1'>r.follower_id = #{userId}</if><if test='type == 2'>r.target_id = #{userId}</if> " +
            "AND r.relation_type = 1 " +
            "ORDER BY r.create_time DESC LIMIT 20" +
            "</script>")
    List<UserSimpleDTO> getRecentRelations(@Param("userId") Long userId, @Param("type") Integer type);

    /**
     * 黑名单只显示自己主动屏蔽的用户。
     */
    @Select("SELECT u.id, u.nickname, u.avatar, u.bio " +
            "FROM user_relation r " +
            "JOIN user u ON r.target_id = u.id " +
            "WHERE r.follower_id = #{userId} AND r.relation_type = 2 " +
            "ORDER BY r.create_time DESC")
    List<UserSimpleDTO> getBlacklist(@Param("userId") Long userId);
}
