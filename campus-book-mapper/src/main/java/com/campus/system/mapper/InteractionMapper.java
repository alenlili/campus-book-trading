package com.campus.system.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.dto.InteractionDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface InteractionMapper {

    /**
     * 动态和评论收到的点赞与点踩。
     */
    @Select("SELECT cr.user_id as triggerUserId, u.nickname as triggerUserName, u.avatar as triggerUserAvatar, " +
            "cr.relation_type as actionType, cr.target_id as targetId, cr.target_type as targetType, " +
            "IF(cr.target_type = 2, p.title, c.content) as targetContent, NULL as replyContent, cr.create_time as createTime " +
            "FROM community_relation cr " +
            "LEFT JOIN post p ON cr.target_type = 2 AND cr.target_id = p.id " +
            "LEFT JOIN comment c ON cr.target_type = 1 AND cr.target_id = c.id " +
            "JOIN user u ON cr.user_id = u.id " +
            "WHERE (p.user_id = #{userId} OR (c.user_id = #{userId} AND c.status=0)) AND cr.user_id != #{userId} " +
            "AND cr.relation_type IN (3, 4) " +
            "AND NOT EXISTS (SELECT 1 FROM user_relation ur WHERE ur.relation_type = 2 " +
            "AND ((ur.follower_id = #{userId} AND ur.target_id = cr.user_id) " +
            "OR (ur.follower_id = cr.user_id AND ur.target_id = #{userId}))) " +
            "ORDER BY cr.create_time DESC")
    Page<InteractionDTO> getLikesAndDislikes(Page<InteractionDTO> page, @Param("userId") Long userId);

    /**
     * 收到的回复按原评论和被回复人匹配。
     */
    @Select("SELECT c.user_id as triggerUserId, u.nickname as triggerUserName, u.avatar as triggerUserAvatar, " +
            "6 as actionType, c.target_id as targetId, c.target_type as targetType, " +
            "IF(c.reply_to_user_id = #{userId}, my_c.content, IF(c.target_type = 2, p.title, b.title)) as targetContent, " +
            "c.content as replyContent, c.create_time as createTime " +
            "FROM comment c " +
            "JOIN user u ON c.user_id = u.id " +
            "LEFT JOIN post p ON c.target_type = 2 AND c.target_id = p.id AND (c.parent_id = 0 OR c.parent_id IS NULL) " +
            "LEFT JOIN book b ON c.target_type = 1 AND c.target_id = b.id AND (c.parent_id = 0 OR c.parent_id IS NULL) " +
            "LEFT JOIN comment my_c ON c.reply_to_user_id = #{userId} AND c.parent_id != 0 AND my_c.id = IFNULL(c.parent_id, 0) AND my_c.target_type=c.target_type AND my_c.target_id=c.target_id " +
            "WHERE c.status=0 AND (my_c.id IS NULL OR my_c.status=0) AND c.user_id != #{userId} AND " +
            "(c.reply_to_user_id = #{userId} OR (p.user_id = #{userId} AND (c.parent_id = 0 OR c.parent_id IS NULL)) OR (b.user_id = #{userId} AND (c.parent_id = 0 OR c.parent_id IS NULL))) " +
            "AND NOT EXISTS (SELECT 1 FROM user_relation ur WHERE ur.relation_type = 2 " +
            "AND ((ur.follower_id = #{userId} AND ur.target_id = c.user_id) " +
            "OR (ur.follower_id = c.user_id AND ur.target_id = #{userId}))) " +
            "AND NOT EXISTS (SELECT 1 FROM user_relation ur WHERE ur.relation_type=2 AND " +
            "((ur.follower_id=#{userId} AND ur.target_id=my_c.user_id) OR (ur.target_id=#{userId} AND ur.follower_id=my_c.user_id))) " +
            "ORDER BY c.create_time DESC")
    Page<InteractionDTO> getReplies(Page<InteractionDTO> page, @Param("userId") Long userId);

    // 收藏的动态仍按当前双向拉黑关系筛选。
    @Select("SELECT p.user_id as triggerUserId, u.nickname as triggerUserName, u.avatar as triggerUserAvatar, " +
            "1 as actionType, p.id as targetId, 2 as targetType, " +
            "p.title as targetContent, p.content as replyContent, cr.create_time as createTime " +
            "FROM community_relation cr " +
            "JOIN post p ON cr.target_id = p.id " +
            "JOIN user u ON p.user_id = u.id " +
            "WHERE cr.user_id = #{userId} AND cr.target_type = 2 AND cr.relation_type = 1 " +
            "AND NOT EXISTS (SELECT 1 FROM user_relation ur WHERE ur.relation_type = 2 " +
            "AND ((ur.follower_id = #{userId} AND ur.target_id = p.user_id) " +
            "OR (ur.follower_id = p.user_id AND ur.target_id = #{userId}))) " +
            "ORDER BY cr.create_time DESC")
    Page<InteractionDTO> getMyCollections(Page<InteractionDTO> page, @Param("userId") Long userId);
}
