package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.common.event.SystemNoticeEvent;
import com.campus.common.utils.FileGCEngine;
import com.campus.system.entity.*;
import com.campus.system.mapper.CommentMapper;
import com.campus.system.mapper.CommunityRelationMapper;
import com.campus.system.mapper.PostMapper;
import com.campus.system.mapper.UserMapper;
import com.campus.system.service.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.HashSet;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> implements ICommentService {
    @Autowired
    private IUserService userService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private IBookService bookService;

    @Autowired
    private IUserRelationService relationService;

    @Autowired
    private PostMapper postMapper;

    @Autowired
    private FileGCEngine fileGCEngine;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private CommunityRelationMapper relationMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addComment(Comment comment, Long currentUserId) {
        comment.setId(null);
        comment.setStatus(0);
        comment.setReplyToUserId(null);
        comment.setUserId(currentUserId);

        comment.setTargetType(1);
        prepareReply(comment);
        assertCommentInteractionAllowed(comment, currentUserId);

        this.save(comment);

        // 留言成功后通知相关用户
        try {
            // 查询留言者昵称和书名
            User currentUser = userService.getById(currentUserId);
            String currentUserName = currentUser != null ? currentUser.getNickname() : "热心校友";

            Book book = bookService.getById(comment.getTargetId());
            String bookTitle = book != null ? book.getTitle() : "未知商品";

            // 附带详情页跳转参数
            String extDataJson = String.format("{\"bookId\": %d}", comment.getTargetId());

            if (comment.getParentId() != null && comment.getParentId() != 0) {
                // 回复已有留言
                Long receiverId = comment.getReplyToUserId();
                // 未指定回复对象时，通知主楼作者
                if (receiverId == null) {
                    Comment parentNode = this.getById(comment.getParentId());
                    receiverId = (parentNode != null) ? parentNode.getUserId() : null;
                }

                // 回复自己时不通知
                if (receiverId != null && !receiverId.equals(currentUserId)) {
                    eventPublisher.publishEvent(new SystemNoticeEvent(this, receiverId,
                            String.format("【互动提醒】用户【%s】在闲置《%s》中回复了你的留言，快去看看吧！", currentUserName, bookTitle), extDataJson));
                }
            } else {
                // 直接在书籍下留言
                if (book != null && !book.getUserId().equals(currentUserId)) {
                    eventPublisher.publishEvent(new SystemNoticeEvent(this, book.getUserId(),
                            String.format("【留言提醒】用户【%s】在您的闲置《%s》下发表了新留言。", currentUserName, bookTitle), extDataJson));
                }
            }
        } catch (Exception e) {
            // 通知失败不影响留言保存
            log.error("发送留言通知失败", e);
        }
    }

    @Override
    public List<Comment> getCommentList(Integer targetType, Long targetId, Long currentUserId) {
        Set<Long> blocked = currentUserId == null ? Set.of() : new HashSet<>(relationService.getMutualBlacklistIds(currentUserId));
        if (Integer.valueOf(2).equals(targetType)) {
            Post post = postMapper.selectById(targetId);
            if (post == null || blocked.contains(post.getUserId()))
                return List.of();
        }
        // 按时间正序查询关联留言
        QueryWrapper<Comment> qw = new QueryWrapper<>();
        qw.eq("target_type", targetType)
                .eq("target_id", targetId)
                .orderByAsc("create_time", "id");
        List<Comment> list = this.list(qw);

        if (list.isEmpty()) {
            return new ArrayList<>();
        }

        Set<Long> authorIds = new HashSet<>();
        for (Comment comment : list) {
            authorIds.add(comment.getUserId());
            if (comment.getReplyToUserId() != null) authorIds.add(comment.getReplyToUserId());
        }
        Map<Long, User> userMap = userMapper.selectList(Wrappers.<User>lambdaQuery()
                .select(User::getId, User::getNickname, User::getAvatar, User::getStatus)
                .in(User::getId, authorIds)).stream().collect(Collectors.toMap(User::getId, u -> u));
        var actions = relationMapper.actions(currentUserId, 1, list.stream().map(Comment::getId).toList());

        // 将查询结果填入留言
        for (Comment c : list) {
            // 作者资料
            User u = userMap.get(c.getUserId());
            if (u != null) {
                c.setAuthorName(u.getNickname() != null ? u.getNickname() : "热心校友");
                c.setAuthorAvatar(u.getAvatar());
                c.setUserStatus(u.getStatus());
            }

            // 被回复用户资料
            if (c.getReplyToUserId() != null) {
                User replyUser = userMap.get(c.getReplyToUserId());
                c.setReplyToUserName(replyUser != null ? replyUser.getNickname() : "未知用户");
            }

            // 标记双方的黑名单关系
            c.setRelationStatus(blocked.contains(c.getUserId()) ? 3 : 0);

            if (c.getRelationStatus() == 3 || !Integer.valueOf(0).equals(c.getStatus())) {
                c.setContent("");
                c.setImages(null);
            }

            Set<Integer> types = actions.getOrDefault(c.getId(), Set.of());
            c.setIsLiked(types.contains(3));
            c.setIsDisliked(types.contains(4));
        }

        // 多层回复共用根留言的 parent_id，reply_to_user_id 单独记录回复对象。
        Map<Long, Comment> roots = new HashMap<>();
        List<Comment> rootComments = new ArrayList<>();
        for (Comment comment : list) {
            if (comment.getParentId() == null || comment.getParentId() == 0) {
                comment.setChildren(new ArrayList<>());
                roots.put(comment.getId(), comment);
                rootComments.add(comment);
            }
        }
        for (Comment comment : list) {
            Comment root = roots.get(comment.getParentId());
            if (root != null) root.getChildren().add(comment);
        }
        return rootComments;
    }

    private void prepareReply(Comment comment) {
        if (comment.getParentId() == null || comment.getParentId() == 0) return;
        Comment parent = getById(comment.getParentId());
        if (parent == null || !Integer.valueOf(0).equals(parent.getStatus()) || !parent.getTargetType().equals(comment.getTargetType())
                || !parent.getTargetId().equals(comment.getTargetId()))
            throw new SecurityException("回复与原讨论不匹配");
        if (parent.getParentId() != null && parent.getParentId() != 0)
            comment.setParentId(parent.getParentId());
        comment.setReplyToUserId(parent.getUserId());
    }

    private void assertCommentInteractionAllowed(Comment comment, Long currentUserId) {
        if (comment == null || currentUserId == null) {
            return;
        }

        List<Long> blackIds = relationService.getMutualBlacklistIds(currentUserId);
        if (blackIds == null || blackIds.isEmpty() || (blackIds.size() == 1 && blackIds.contains(-1L))) {
            return;
        }

        Long targetOwnerId = getCommentTargetOwnerId(comment);
        if (targetOwnerId != null && !targetOwnerId.equals(currentUserId) && blackIds.contains(targetOwnerId)) {
            throw new SecurityException("由于一方隐私设置，无法在该内容下互动");
        }

        Long replyToUserId = comment.getReplyToUserId();
        if (replyToUserId == null && comment.getParentId() != null && comment.getParentId() != 0) {
            Comment parentNode = this.getById(comment.getParentId());
            if (parentNode != null) {
                replyToUserId = parentNode.getUserId();
            }
        }

        if (replyToUserId != null && !replyToUserId.equals(currentUserId) && blackIds.contains(replyToUserId)) {
            throw new SecurityException("由于一方隐私设置，无法回复该用户");
        }
    }

    private Long getCommentTargetOwnerId(Comment comment) {
        if (comment.getTargetType() == null || comment.getTargetId() == null) {
            return null;
        }

        if (Integer.valueOf(1).equals(comment.getTargetType())) {
            Book book = bookService.getById(comment.getTargetId());
            return book != null ? book.getUserId() : null;
        }

        if (Integer.valueOf(2).equals(comment.getTargetType())) {
            Post post = postMapper.selectById(comment.getTargetId());
            return post != null ? post.getUserId() : null;
        }

        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId, Long currentUserId) {
        Comment comment = this.getById(commentId);
        if (comment == null) {
            throw new IllegalArgumentException("评论不存在或已被删除");
        }

        // 只有作者可以删除自己的评论
        if (!comment.getUserId().equals(currentUserId)) {
            throw new IllegalArgumentException("无权删除他人的评论");
        }

        // 回收评论附图
        if (comment.getImages() != null && !comment.getImages().trim().isEmpty()) {
            fileGCEngine.compareAndDestroy(comment.getImages(), "");
        }

        // 先查出回复，便于同步删除关联记录
        QueryWrapper<Comment> childQw = new QueryWrapper<>();
        childQw.eq("parent_id", commentId);
        List<Comment> children = this.list(childQw);

        // 区分书籍留言（1）和动态评论（2）
        Integer bizType = comment.getTargetType();
        // 只有动态评论需要清理社区互动关系
        if (bizType != null && bizType == 2) {
            // 清除当前评论的点赞和点踩
            // 关系表中target_type=1表示评论
            relationMapper.delete(new QueryWrapper<CommunityRelation>()
                    .eq("target_type", 1)
                    .eq("target_id", commentId));

            // 清除回复的点赞和点踩
            if (!children.isEmpty()) {
                List<Long> childIds = children.stream().map(Comment::getId).toList();
                relationMapper.delete(new QueryWrapper<CommunityRelation>()
                        .eq("target_type", 1)
                        .in("target_id", childIds));
            }

            // 动态评论数减去主楼和回复的总数
            int deleteCount = 1 + children.size();
            postMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Post>()
                    .eq("id", comment.getTargetId())
                    .setSql("comment_count = GREATEST(comment_count - " + deleteCount + ", 0)"));
        }

        // 删除当前评论
        this.removeById(commentId);

        // 批量删除回复
        if (!children.isEmpty()) {
            this.remove(childQw);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addPostComment(Comment comment, Long currentUserId) {
        comment.setId(null);
        comment.setStatus(0);
        comment.setReplyToUserId(null);
        comment.setUserId(currentUserId);
        if (comment.getTargetId() == null || postMapper.selectById(comment.getTargetId()) == null)
            throw new IllegalArgumentException("帖子不存在");
        comment.setTargetType(2); // 此入口仅处理动态评论

        comment.setLikeCount(0);
        comment.setDislikeCount(0);

        // 仅主楼（parent_id为0或空）允许附图
        boolean isRoot = (comment.getParentId() == null || comment.getParentId() == 0);
        if (!isRoot && comment.getImages() != null && !comment.getImages().trim().isEmpty()) {
            throw new IllegalArgumentException("回复他人时不允许上传图片，仅主楼评论支持配图");
        }

        prepareReply(comment);
        assertCommentInteractionAllowed(comment, currentUserId);

        this.save(comment);

// 同步增加动态的评论数
        postMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Post>()
                .eq("id", comment.getTargetId())
                .setSql("comment_count = comment_count + 1"));
        // 发送社区回复通知
        try {
            // 前端只显示红点，通知无需正文
            // 扩展数据保留评论ID和触发人ID
            String extDataJson = String.format("{\"postId\": %d, \"commentId\": %d, \"triggerUserId\": %d}",
                    comment.getTargetId(), comment.getId(), currentUserId);

            if (!isRoot) {
                // 回复已有评论
                Long receiverId = comment.getReplyToUserId();
                if (receiverId == null) {
                    Comment parentNode = this.getById(comment.getParentId());
                    receiverId = (parentNode != null) ? parentNode.getUserId() : null;
                }

                if (receiverId != null && !receiverId.equals(currentUserId)) {
                    // 社区回复通知使用空正文和msgType=6
                    eventPublisher.publishEvent(new SystemNoticeEvent(this, receiverId, "", extDataJson, 6));
                }
            } else {
                // 直接评论动态
                Post post = postMapper.selectById(comment.getTargetId());
                if (post != null && !post.getUserId().equals(currentUserId)) {

                    eventPublisher.publishEvent(new SystemNoticeEvent(this, post.getUserId(), "", extDataJson, 6));
                }
            }
        } catch (Exception e) {
            log.error("发送社区帖子留言静默通知失败", e);
        }
    }

}
