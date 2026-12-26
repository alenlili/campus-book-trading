package com.campus.system.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.Comment;

import java.util.List;

public interface ICommentService extends IService<Comment> {

    void addComment(Comment comment, Long currentUserId);

    List<Comment> getCommentList(Integer targetType, Long targetId, Long currentUserId);

    /**
     * 添加社区帖子评论
     */
    void addPostComment(Comment comment, Long currentUserId);

    /**
     * 删除留言/评论及其子评论
     */
    void deleteComment(Long commentId, Long currentUserId);
}
