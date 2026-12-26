package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.entity.Comment;
import com.campus.system.service.ICommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/system/comment")
public class CommentController {
    @Autowired
    private ICommentService commentService;

    private Long getUserId(HttpServletRequest request) {
        Object uid = request.getAttribute("currentUserId");
        return uid == null ? null : Long.valueOf(uid.toString());
    }

    @PostMapping("/add")
    public Result addComment(@RequestBody Comment comment, HttpServletRequest request) {
        try {
            Long currentUserId = getUserId(request);
            if (currentUserId == null) {
                return Result.error(401, "请先登录");
            }
            commentService.addComment(comment, currentUserId);
            return Result.success("留言成功");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        } catch (Exception e) {
            return Result.error(500, "留言失败，请稍后重试");
        }
    }

    @GetMapping("/list")
    public Result getList(@RequestParam("targetType") Integer targetType,
                          @RequestParam("targetId") Long targetId,
                          HttpServletRequest request) { // 注入 request 获取当前登录用户

        List<Comment> rootComments = commentService.getCommentList(targetType, targetId, getUserId(request));
        return Result.success(rootComments);
    }

    @PostMapping("/addPost")
    public Result addPostComment(@RequestBody Comment comment, HttpServletRequest request) {
        try {
            Long currentUserId = getUserId(request);
            if (currentUserId == null) {
                return Result.error(401, "请先登录");
            }
            commentService.addPostComment(comment, currentUserId);
            return Result.success("评论发表成功");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        } catch (Exception e) {
            return Result.error(500, "评论失败，请稍后重试");
        }
    }

    @DeleteMapping("/delete/{id}")
    public Result deleteComment(@PathVariable("id") Long id, HttpServletRequest request){
        try {
            Long currentUserId = getUserId(request);
            if (currentUserId == null) return Result.error(401, "请先登录");

            commentService.deleteComment(id, currentUserId);
            return Result.success("删除成功");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }
}
