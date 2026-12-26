package com.campus.system.service.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.Comment;
import com.campus.system.entity.OrderReview;
import com.campus.system.entity.Post;

import java.util.List;
import java.util.Map;

/**
 * 后台管理 - 互动与内容管控服务接口
 */
public interface IAdminInteractService {
    // 留言管控
    Page<Comment> getComments(String content, Integer status, Integer pageNum, Integer pageSize);
    void toggleCommentStatus(Long id, Integer status);
    List<Map<String, Object>> getCommentThread(Long id);
    void deleteComment(Long id);

    // 评价管控
    Page<OrderReview> getReviews(String content, Integer status, Integer pageNum, Integer pageSize);
    void toggleReviewStatus(Long id, Integer status);

    Page<Post> getPosts(String content, Integer pageNum, Integer pageSize);
    void deletePost(Long id);
}
