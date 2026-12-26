package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.common.event.SystemNoticeEvent;
import com.campus.common.utils.FileGCEngine;
import com.campus.system.entity.*;
import com.campus.system.mapper.CommentMapper;
import com.campus.system.mapper.CommunityRelationMapper;
import com.campus.system.mapper.PostMapper;
import com.campus.system.mapper.UserMapper;
import com.campus.system.service.ICommunityService;
import com.campus.system.service.IPostService;
import com.campus.system.service.IUserRelationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PostServiceImpl extends ServiceImpl<PostMapper, Post> implements IPostService {
    @Autowired
    private IUserRelationService relationService;

    @Autowired
    private FileGCEngine fileGCEngine;

    @Autowired
    private CommentMapper commentMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private CommunityRelationMapper relationMapper;

    @Autowired
    private ICommunityService communityService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishPost(Post post, Long currentUserId) {
        Community space = communityService.getById(post.getCommunityId());
        if (space == null || !Integer.valueOf(0).equals(space.getType()) || !currentUserId.equals(space.getOwnerId())) {
            throw new SecurityException("仅可发布到自己的个人空间");
        }
        post.setCreateTime(java.time.LocalDateTime.now());
        post.setId(null);
        post.setUserId(currentUserId);

        // 初始化交互数据
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setDislikeCount(0);
        post.setCommentCount(0);
        post.setCollectCount(0);

        this.save(post);

        // 发布成功后通知粉丝
        try {
            // 查询关注作者的用户（relation_type=1）
            QueryWrapper<UserRelation> followerQw = new QueryWrapper<>();
            followerQw.select("follower_id")
                    .eq("target_id", currentUserId)
                    .eq("relation_type", 1);
            List<Long> followerIds = relationService.listObjs(followerQw, obj -> Long.valueOf(obj.toString()));

            if (!followerIds.isEmpty()) {
                String extDataJson = String.format("{\"postId\": %d, \"triggerUserId\": %d}", post.getId(), currentUserId);
                for (Long followerId : followerIds) {
                    // 消息类型9表示关注的用户发布了新动态
                    eventPublisher.publishEvent(new SystemNoticeEvent(this, followerId, "", extDataJson, 9));
                }
            }
        } catch (Exception e) {
            log.error("给粉丝发送新帖通知失败", e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePost(Long postId, Long currentUserId) {
        Post post = this.getById(postId);
        if (post == null) throw new IllegalArgumentException("帖子不存在");
        if (!post.getUserId().equals(currentUserId)) throw new IllegalArgumentException("无权删除他人帖子");

        // 回收动态图片
        if (post.getImages() != null && !post.getImages().trim().isEmpty()) {
            fileGCEngine.compareAndDestroy(post.getImages(), "");
        }

        // 评论和动态的主键可能相同，清理互动记录时要区分目标类型。
        QueryWrapper<Comment> commentPicQw = new QueryWrapper<>();
        commentPicQw.select("id", "images").eq("target_type", 2).eq("target_id", postId);
        List<Comment> imageComments = commentMapper.selectList(commentPicQw);
        if (!imageComments.isEmpty()) {
            relationMapper.delete(new QueryWrapper<CommunityRelation>().eq("target_type", 1)
                    .in("target_id", imageComments.stream().map(Comment::getId).toList()));
            for (Comment c : imageComments) {
                if (c.getImages() != null && !c.getImages().isBlank()) fileGCEngine.compareAndDestroy(c.getImages(), "");
            }
        }

        // 删除动态下的全部评论
        commentMapper.delete(new QueryWrapper<Comment>().eq("target_type", 2).eq("target_id", postId));

        // 删除动态的点赞和收藏记录
        relationMapper.delete(new QueryWrapper<CommunityRelation>().eq("target_type", 2).eq("target_id", postId));

        // 最后删除动态
        this.removeById(postId);
    }

    @Override
    public Page<Post> getPostPage(Long communityId, Integer page, Integer size, Long currentUserId, Integer feedType) {
        Page<Post> pageParam = new Page<>(page, size);
        QueryWrapper<Post> qw = new QueryWrapper<>();

        if (currentUserId != null) {
            List<Long> blackIds = relationService.getMutualBlacklistIds(currentUserId);
            qw.notIn("user_id", blackIds);
        }

        if (feedType != null && feedType == 1) {
            if (currentUserId == null) throw new IllegalArgumentException("未登录");

            QueryWrapper<UserRelation> followQw = new QueryWrapper<>();
            followQw.select("target_id")
                    .eq("follower_id", currentUserId)
                    .eq("relation_type", 1);
            List<Long> followedIds = relationService.listObjs(followQw, obj -> Long.valueOf(obj.toString()));
            if (followedIds.isEmpty()) return new Page<>();

            QueryWrapper<Community> spaceQw = new QueryWrapper<>();
            spaceQw.select("id").in("owner_id", followedIds).eq("type", 0);
            List<Long> spaceIds = communityService.listObjs(spaceQw, obj -> Long.valueOf(obj.toString()));

            if (spaceIds.isEmpty()) return new Page<>();

            qw.in("community_id", spaceIds);
        }
        else {
            if (communityId != null && communityId > 0) {
                qw.eq("community_id", communityId);
            }
        }

        qw.orderByDesc("create_time", "id");
        return this.getPostPageWithDetails(pageParam, qw, currentUserId);
    }

    @Override
    public Post getPostDetail(Long id, Long currentUserId) {
        Post post = this.getById(id);
        if (post != null && currentUserId != null && relationService.getMutualBlacklistIds(currentUserId).contains(post.getUserId())) {
            return null;
        }
        if (post != null) {
            post.setViewCount((post.getViewCount() == null ? 0 : post.getViewCount()) + 1);
            this.update()
                    .setSql("view_count = IFNULL(view_count, 0) + 1")
                    .eq("id", id)
                    .update();

            fillDetails(List.of(post), currentUserId);
        }
        return post;
    }

    @Override
    public Page<Post> getPrivateSpaceFeed(Long currentUserId, Integer page, Integer size) {
        Page<Post> pageParam = new Page<>(page, size);
        QueryWrapper<Post> qw = new QueryWrapper<>();

        List<Long> followedIds = relationService.listObjs(
                new QueryWrapper<UserRelation>()
                        .select("target_id")
                        .eq("follower_id", currentUserId)
                        .eq("relation_type", 1),
                obj -> Long.valueOf(obj.toString())
        );

        qw.and(wrapper -> {
            wrapper.eq("user_id", currentUserId);
            if (!followedIds.isEmpty()) {
                wrapper.or().in("user_id", followedIds);
            }
        });

        List<Long> blackIds = relationService.getMutualBlacklistIds(currentUserId);
        qw.notIn("user_id", blackIds);

        qw.orderByDesc("create_time", "id");
        return this.getPostPageWithDetails(pageParam, qw, currentUserId);
    }

    private Page<Post> getPostPageWithDetails(Page<Post> pageParam, QueryWrapper<Post> qw, Long currentUserId) {
        Page<Post> resultPage = this.page(pageParam, qw);
        fillDetails(resultPage.getRecords(), currentUserId);
        return resultPage;
    }

    private void fillDetails(List<Post> posts, Long currentUserId) {
        if (posts.isEmpty()) return;
        List<Long> authorIds = posts.stream().map(Post::getUserId).distinct().toList();
        Map<Long, User> authors = userMapper.selectList(Wrappers.<User>lambdaQuery()
                .select(User::getId, User::getNickname, User::getAvatar)
                .in(User::getId, authorIds)).stream().collect(Collectors.toMap(User::getId, u -> u));
        var actions = relationMapper.actions(currentUserId, 2, posts.stream().map(Post::getId).toList());
        for (Post post : posts) {
            User author = authors.get(post.getUserId());
            if (author != null) {
                post.setAuthorName(author.getNickname() != null ? author.getNickname() : "热心校友");
                post.setAuthorAvatar(author.getAvatar());
            }
            Set<Integer> types = actions.getOrDefault(post.getId(), Set.of());
            post.setIsCollected(types.contains(1));
            post.setIsLiked(types.contains(3));
            post.setIsDisliked(types.contains(4));
        }
    }
}
