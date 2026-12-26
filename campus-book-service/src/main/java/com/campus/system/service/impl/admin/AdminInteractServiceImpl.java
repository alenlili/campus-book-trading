package com.campus.system.service.impl.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.*;
import com.campus.system.mapper.*;
import com.campus.system.service.admin.IAdminInteractService;
import com.campus.common.utils.FileGCEngine;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 社区内容管理
 */
@Service
public class AdminInteractServiceImpl implements IAdminInteractService {
    @Autowired
    private CommentMapper commentMapper;
    @Autowired
    private OrderReviewMapper orderReviewMapper;
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PostMapper postMapper;
    @Autowired
    private CommunityRelationMapper relationMapper;
    @Autowired
    private FileGCEngine fileGCEngine;

    // 留言管理

    @Override
    public Page<Comment> getComments(String content, Integer status, Integer pageNum, Integer pageSize) {
        Page<Comment> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Comment> qw = new QueryWrapper<>();

        if (content != null && !content.trim().isEmpty()) {
            qw.like("content", content);
        }
        if (status != null) qw.eq("status", status);
        qw.orderByDesc("create_time");

        commentMapper.selectPage(page, qw);
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleCommentStatus(Long id, Integer status) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) throw new IllegalArgumentException("留言记录不存在");
        comment.setStatus(status); // 0-正常, 1-违规屏蔽
        commentMapper.updateById(comment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) return;

        // 回收留言附图
        if (comment.getImages() != null && !comment.getImages().trim().isEmpty()) {
            fileGCEngine.compareAndDestroy(comment.getImages(), "");
        }

        // 删除主楼时同步清理回复
        if (comment.getParentId() == null || comment.getParentId() == 0) {
            QueryWrapper<Comment> childrenQw = new QueryWrapper<Comment>().eq("parent_id", id);
            List<Comment> children = commentMapper.selectList(childrenQw);
            for (Comment child : children) {
                // 回收回复附图
                if (child.getImages() != null && !child.getImages().trim().isEmpty()) {
                    fileGCEngine.compareAndDestroy(child.getImages(), "");
                }
                // 清除回复的点赞记录（target_type=1表示评论）
                relationMapper.delete(new QueryWrapper<CommunityRelation>().eq("target_type", 1).eq("target_id", child.getId()));
            }
            if (!children.isEmpty()) {
                commentMapper.delete(childrenQw);
            }
        }

        // 清除当前评论的点赞记录
        relationMapper.delete(new QueryWrapper<CommunityRelation>().eq("target_type", 1).eq("target_id", id));

        // 删除评论
        commentMapper.deleteById(id);
    }

    @Override
    public List<Map<String, Object>> getCommentThread(Long id) {
        Comment current = commentMapper.selectById(id);
        if (current == null) throw new IllegalArgumentException("留言不存在");

        Long rootId = (current.getParentId() != null && current.getParentId() != 0) ? current.getParentId() : current.getId();
        List<Map<String, Object>> thread = new ArrayList<>();

        Comment root = commentMapper.selectById(rootId);
        if (root != null) {
            thread.add(buildCommentNode(root, root.getId().equals(current.getId()), true));
        }

        List<Comment> children = commentMapper.selectList(new QueryWrapper<Comment>().eq("parent_id", rootId).orderByAsc("create_time"));
        for (Comment child : children) {
            thread.add(buildCommentNode(child, child.getId().equals(current.getId()), false));
        }

        return thread;
    }

    private Map<String, Object> buildCommentNode(Comment c, boolean isTarget, boolean isRoot) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", c.getId());
        map.put("content", c.getContent());
        map.put("createTime", c.getCreateTime());
        map.put("isTarget", isTarget);
        map.put("isRoot", isRoot);
        map.put("status", c.getStatus());

        User u = userMapper.selectById(c.getUserId());
        map.put("nickname", u != null ? u.getNickname() : "未知用户");
        map.put("avatar", u != null ? u.getAvatar() : "");

        if (c.getReplyToUserId() != null) {
            User replyUser = userMapper.selectById(c.getReplyToUserId());
            map.put("replyToNickname", replyUser != null ? replyUser.getNickname() : "未知");
        }
        return map;
    }

    // 评价管理

    @Override
    public Page<OrderReview> getReviews(String content, Integer status, Integer pageNum, Integer pageSize) {
        Page<OrderReview> page = new Page<>(pageNum, pageSize);
        QueryWrapper<OrderReview> qw = new QueryWrapper<>();

        if (content != null && !content.trim().isEmpty()) {
            qw.like("content", content);
        }
        if (status != null) qw.eq("status", status);
        qw.orderByDesc("create_time");

        orderReviewMapper.selectPage(page, qw);
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleReviewStatus(Long id, Integer status) {
        OrderReview review = orderReviewMapper.selectById(id);
        if (review == null) throw new IllegalArgumentException("评价记录不存在");
        review.setStatus(status);
        orderReviewMapper.updateById(review);
    }

    // 动态管理

    @Override
    public Page<Post> getPosts(String content, Integer pageNum, Integer pageSize) {
        Page<Post> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Post> qw = new QueryWrapper<>();

        if (content != null && !content.trim().isEmpty()) {
            // 模糊匹配标题或内容
            qw.and(wrapper -> wrapper.like("title", content).or().like("content", content));
        }
        qw.orderByDesc("create_time");

        postMapper.selectPage(page, qw);
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePost(Long id) {
        Post post = postMapper.selectById(id);
        if (post == null) throw new IllegalArgumentException("动态不存在");

        // 回收动态图片
        if (post.getImages() != null && !post.getImages().trim().isEmpty()) {
            fileGCEngine.compareAndDestroy(post.getImages(), "");
        }

        // 删除评论前先回收附图
        QueryWrapper<Comment> commentPicQw = new QueryWrapper<Comment>().eq("target_type", 2).eq("target_id", id).isNotNull("images").ne("images", "");
        List<Comment> imageComments = commentMapper.selectList(commentPicQw);
        for (Comment c : imageComments) {
            fileGCEngine.compareAndDestroy(c.getImages(), "");
        }

        // 批量删除动态下的评论
        commentMapper.delete(new QueryWrapper<Comment>().eq("target_type", 2).eq("target_id", id));

        // 清除动态的点赞、点踩和收藏记录（target_type=2）
        relationMapper.delete(new QueryWrapper<CommunityRelation>().eq("target_type", 2).eq("target_id", id));

        // 最后删除动态
        postMapper.deleteById(id);
    }
}
