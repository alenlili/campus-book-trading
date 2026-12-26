package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.common.event.SystemNoticeEvent;
import com.campus.system.entity.Comment;
import com.campus.system.entity.CommunityRelation;
import com.campus.system.entity.Post;
import com.campus.system.mapper.CommentMapper;
import com.campus.system.mapper.CommunityRelationMapper;
import com.campus.system.mapper.PostMapper;
import com.campus.system.service.ICommunityRelationService;
import com.campus.system.service.IUserRelationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class CommunityRelationServiceImpl extends ServiceImpl<CommunityRelationMapper, CommunityRelation> implements ICommunityRelationService {
    @Autowired
    private PostMapper postMapper;

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private IUserRelationService userRelationService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleAction(Long userId, Integer targetType, Long targetId, Integer relationType) {
        if (targetId == null || targetId <= 0 || targetType == null || relationType == null
                || (targetType != 1 && targetType != 2)
                || (relationType != 3 && relationType != 4 && !(relationType == 1 && targetType == 2))) {
            throw new IllegalArgumentException("不支持该互动操作");
        }
        assertCommunityInteractionAllowed(userId, targetType, targetId);

        // 查询现有互动记录
        QueryWrapper<CommunityRelation> qw = new QueryWrapper<>();
        qw.eq("user_id", userId)
                .eq("target_type", targetType)
                .eq("target_id", targetId)
                .eq("relation_type", relationType);

        CommunityRelation existRelation = this.getOne(qw.last("FOR UPDATE"));

        boolean isAdd = existRelation == null;
        if (isAdd) {
            CommunityRelation relation = new CommunityRelation();
            relation.setUserId(userId);
            relation.setTargetType(targetType);
            relation.setTargetId(targetId);
            relation.setRelationType(relationType);
            relation.setCreateTime(LocalDateTime.now());
            this.save(relation);
        } else {
            this.removeById(existRelation.getId());
        }

        String column = switch (relationType) {
            case 1 -> "collect_count";
            case 3 -> "like_count";
            case 4 -> "dislike_count";
            default -> throw new IllegalArgumentException("不支持该互动操作");
        };
        updateTargetCount(targetType, targetId, column, isAdd ? 1 : -1);
        // 收藏和点踩不向作者发通知。
        if (isAdd && relationType == 3) sendInteractiveNotice(userId, targetType, targetId, relationType);
        return isAdd;
    }

    private void assertCommunityInteractionAllowed(Long userId, Integer targetType, Long targetId) {
        List<Long> blocked = userRelationService.getMutualBlacklistIds(userId);
        if (targetType == 1) {
            Comment comment = commentMapper.selectById(targetId);
            if (comment == null || !Integer.valueOf(0).equals(comment.getStatus()) || blocked.contains(comment.getUserId()))
                throw new SecurityException("该评论不可用");
            if (!Integer.valueOf(2).equals(comment.getTargetType())) return;
            targetId = comment.getTargetId();
        }
        Post post = postMapper.selectById(targetId);
        if (post == null || blocked.contains(post.getUserId()))
            throw new SecurityException("该动态不可用");
    }

    /**
     * 原子更新评论或动态的互动计数
     */
    private void updateTargetCount(Integer targetType, Long targetId, String column, int delta) {
        if (targetType == 1) {
            // 更新留言 (Comment)
            UpdateWrapper<Comment> uw = new UpdateWrapper<>();
            uw.eq("id", targetId).setSql(column + " = GREATEST(IFNULL(" + column + ", 0) + (" + delta + "), 0)");
            commentMapper.update(null, uw);
        } else if (targetType == 2) {
            // 更新帖子 (Post)
            UpdateWrapper<Post> uw = new UpdateWrapper<>();
            uw.eq("id", targetId).setSql(column + " = GREATEST(IFNULL(" + column + ", 0) + (" + delta + "), 0)");
            postMapper.update(null, uw);
        }
    }

    /**
     * 发送无正文的互动通知
     */
    private void sendInteractiveNotice(Long triggerUserId, Integer targetType, Long targetId, Integer relationType) {
        try {
            Long authorId = null;
            String extData = "{}";

            // 确定接收人，并在扩展数据中记录触发人ID
            if (targetType == 1) {
                Comment comment = commentMapper.selectById(targetId);
                if (comment != null) authorId = comment.getUserId();
                extData = String.format("{\"commentId\": %d, \"action\": %d, \"triggerUserId\": %d}", targetId, relationType, triggerUserId);
            } else if (targetType == 2) {
                Post post = postMapper.selectById(targetId);
                if (post != null) authorId = post.getUserId();
                extData = String.format("{\"postId\": %d, \"action\": %d, \"triggerUserId\": %d}", targetId, relationType, triggerUserId);
            }

            // 与自己的内容互动时不通知
            if (authorId != null && !authorId.equals(triggerUserId)) {

                eventPublisher.publishEvent(new SystemNoticeEvent(this, authorId, "", extData, 7));
            }
        } catch (Exception e) {
            // 通知失败不影响互动结果
            log.error("发送互动红点通知失败", e);
        }
    }
}
