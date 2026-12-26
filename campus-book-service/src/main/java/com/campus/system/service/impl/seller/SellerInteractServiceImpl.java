package com.campus.system.service.impl.seller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.*;
import com.campus.system.mapper.*;
import com.campus.system.service.seller.ISellerInteractService;
import com.campus.system.service.IUserRelationService;
import com.campus.common.utils.FileGCEngine;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商家留言与动态管理
 */
@Service
public class SellerInteractServiceImpl implements ISellerInteractService {
    @Autowired
    private CommentMapper commentMapper;
    @Autowired
    private IUserRelationService relations;
    @Autowired
    private BookMapper bookMapper;
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PostMapper postMapper;
    @Autowired
    private CommunityMapper communityMapper;
    @Autowired
    private CommunityRelationMapper relationMapper;
    @Autowired
    private FileGCEngine fileGCEngine;

    @Override
    public Map<String, Object> getMyBookComments(Integer pageNum, Integer pageSize, Long currentSellerId) {
        List<Long> blocked = relations.getMutualBlacklistIds(currentSellerId);
        Page<Comment> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Comment> qw = new QueryWrapper<>();
        qw.inSql("target_id", "SELECT id FROM book WHERE user_id = " + currentSellerId)
                .eq("target_type", 1).notIn("user_id", blocked).orderByDesc("create_time");
        commentMapper.selectPage(page, qw);

        List<Map<String, Object>> resultList = new ArrayList<>();
        for (Comment comment : page.getRecords()) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", comment.getId());
            map.put("content", Integer.valueOf(0).equals(comment.getStatus()) ? comment.getContent() : "已屏蔽");
            map.put("createTime", comment.getCreateTime());
            map.put("targetId", comment.getTargetId());
            map.put("targetType", comment.getTargetType());
            map.put("userId", comment.getUserId());
            map.put("status", comment.getStatus());

            Book book = bookMapper.selectById(comment.getTargetId());
            if (book != null) {
                map.put("bookTitle", book.getTitle());
                map.put("bookCover", book.getCoverImage());
            }

            User commenter = userMapper.selectById(comment.getUserId());
            if (commenter != null) {
                map.put("commenterNickname", commenter.getNickname());
                map.put("commenterAvatar", commenter.getAvatar());
            }

            if (comment.getParentId() != null && comment.getParentId() != 0) {
                Comment parentNode = commentMapper.selectById(comment.getParentId());
                if (parentNode != null && Integer.valueOf(1).equals(parentNode.getTargetType())
                        && comment.getTargetId().equals(parentNode.getTargetId()) && !blocked.contains(parentNode.getUserId())
                        && Integer.valueOf(0).equals(parentNode.getStatus())) {
                    map.put("parentContent", parentNode.getContent());
                    User parentUser = userMapper.selectById(parentNode.getUserId());
                    map.put("parentNickname", parentUser != null ? parentUser.getNickname() : "未知用户");
                }
            }
            resultList.add(map);
        }
        Map<String, Object> resData = new HashMap<>();
        resData.put("records", resultList);
        resData.put("total", page.getTotal());
        return resData;
    }

    @Override
    public List<Map<String, Object>> getCommentThread(Long id, Long currentSellerId) {
        Comment current = commentMapper.selectById(id);
        if (current == null) throw new IllegalArgumentException("留言不存在");

        List<Long> blocked = relations.getMutualBlacklistIds(currentSellerId);
        if (!Integer.valueOf(1).equals(current.getTargetType()) || blocked.contains(current.getUserId()))
            throw new SecurityException("无法查看该留言");
        Book book = bookMapper.selectById(current.getTargetId());
        if (book == null || !book.getUserId().equals(currentSellerId)) {
            throw new SecurityException("无权查看该商品留言上下文");
        }

        Long rootId = (current.getParentId() != null && current.getParentId() != 0) ? current.getParentId() : current.getId();
        List<Map<String, Object>> thread = new ArrayList<>();

        Comment root = commentMapper.selectById(rootId);
        if (root == null || !Integer.valueOf(1).equals(root.getTargetType())
                || !current.getTargetId().equals(root.getTargetId()) || blocked.contains(root.getUserId()))
            throw new SecurityException("无法查看该留言");
        thread.add(buildCommentNode(root, root.getId().equals(current.getId()), true));

        QueryWrapper<Comment> qw = new QueryWrapper<>();
        qw.eq("parent_id", rootId).eq("target_type", 1).eq("target_id", current.getTargetId())
                .notIn("user_id", blocked).orderByAsc("create_time");
        List<Comment> children = commentMapper.selectList(qw);

        for (Comment child : children) {
            thread.add(buildCommentNode(child, child.getId().equals(current.getId()), false));
        }
        return thread;
    }

    private Map<String, Object> buildCommentNode(Comment c, boolean isTarget, boolean isRoot) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", c.getId());
        map.put("content", Integer.valueOf(0).equals(c.getStatus()) ? c.getContent() : "已屏蔽");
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

    // 商家动态管理

    @Override
    public Page<Post> getMyPosts(Integer pageNum, Integer pageSize, Long currentSellerId) {
        Page<Post> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Post> qw = new QueryWrapper<>();
        qw.eq("user_id", currentSellerId).orderByDesc("create_time");
        postMapper.selectPage(page, qw);
        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void quickPublishPost(Post post, Long currentSellerId) {
        // 查询商家的个人空间（type=0）
        QueryWrapper<Community> spaceQw = new QueryWrapper<>();
        spaceQw.eq("owner_id", currentSellerId).eq("type", 0);
        Community space = communityMapper.selectOne(spaceQw);

        // 首次发布时自动创建个人空间
        if (space == null) {
            space = new Community();
            space.setName("卖家动态空间");
            space.setType(0);
            space.setOwnerId(currentSellerId);
            space.setCreateTime(LocalDateTime.now());
            communityMapper.insert(space);
        }

        // 动态绑定当前卖家及其个人空间
        post.setCommunityId(space.getId());
        post.setUserId(currentSellerId);
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setDislikeCount(0);

        postMapper.insert(post);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMyPost(Long id, Long currentSellerId) {
        Post post = postMapper.selectById(id);
        if (post == null) throw new IllegalArgumentException("动态不存在");

        // 只能删除自己发布的动态
        if (!post.getUserId().equals(currentSellerId)) {
            throw new SecurityException("无权删除他人动态");
        }

        // 先回收动态和评论图片，再依次删除评论、互动关系和动态
        if (post.getImages() != null && !post.getImages().trim().isEmpty()) {
            fileGCEngine.compareAndDestroy(post.getImages(), "");
        }

        QueryWrapper<Comment> commentPicQw = new QueryWrapper<Comment>().eq("target_type", 2).eq("target_id", id).isNotNull("images").ne("images", "");
        List<Comment> imageComments = commentMapper.selectList(commentPicQw);
        for (Comment c : imageComments) {
            fileGCEngine.compareAndDestroy(c.getImages(), "");
        }

        commentMapper.delete(new QueryWrapper<Comment>().eq("target_type", 2).eq("target_id", id));
        relationMapper.delete(new QueryWrapper<CommunityRelation>().eq("target_type", 2).eq("target_id", id));
        postMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMyComment(Long id, Long currentSellerId) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) return;

        // 留言作者和对应内容的发布者均可删除留言
        boolean isMyComment = comment.getUserId().equals(currentSellerId); // 当前用户是留言作者
        boolean isMyTerritory = false; // 检查当前用户是否为书籍或动态的发布者

        if (comment.getTargetType() == 1) { // 书籍留言
            Book book = bookMapper.selectById(comment.getTargetId());
            if (book != null && book.getUserId().equals(currentSellerId)) isMyTerritory = true;
        } else if (comment.getTargetType() == 2) { // 动态评论
            Post post = postMapper.selectById(comment.getTargetId());
            if (post != null && post.getUserId().equals(currentSellerId)) isMyTerritory = true;
        }

        if (!isMyComment && !isMyTerritory) {
            throw new SecurityException("只能管理本人或本店内容下的留言");
        }

        // 清理留言及其关联数据
        if (comment.getImages() != null && !comment.getImages().trim().isEmpty()) {
            fileGCEngine.compareAndDestroy(comment.getImages(), "");
        }

        if (comment.getParentId() == null || comment.getParentId() == 0) {
            QueryWrapper<Comment> childrenQw = new QueryWrapper<Comment>().eq("parent_id", id);
            List<Comment> children = commentMapper.selectList(childrenQw);
            for (Comment child : children) {
                if (child.getImages() != null && !child.getImages().trim().isEmpty()) {
                    fileGCEngine.compareAndDestroy(child.getImages(), "");
                }
                relationMapper.delete(new QueryWrapper<CommunityRelation>().eq("target_type", 1).eq("target_id", child.getId()));
            }
            if (!children.isEmpty()) commentMapper.delete(childrenQw);
        }

        relationMapper.delete(new QueryWrapper<CommunityRelation>().eq("target_type", 1).eq("target_id", id));
        commentMapper.deleteById(id);
    }
}
