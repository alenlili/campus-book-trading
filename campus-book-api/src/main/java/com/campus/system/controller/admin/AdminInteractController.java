package com.campus.system.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.common.result.Result;
import com.campus.system.entity.Comment;
import com.campus.system.entity.OrderReview;
import com.campus.system.entity.Post;
import com.campus.system.service.admin.IAdminInteractService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/admin/interact")
public class AdminInteractController {
    @Autowired
    private IAdminInteractService adminInteractService;

    // 留言

    @GetMapping("/comments")
    public Result getComments(
            @RequestParam(value = "content", required = false) String content,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize){

        Page<Comment> page = adminInteractService.getComments(content, status, pageNum, pageSize);
        return Result.success(page);
    }

    // 软处理：屏蔽/解除屏蔽
    @PutMapping("/comment/status/{id}")
    public Result toggleCommentStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status) {
        try {
            adminInteractService.toggleCommentStatus(id, status);
            return Result.success(status == 1 ? "留言已被隐藏" : "留言已恢复显示");
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        }
    }

    // 删除评论
    @DeleteMapping("/comment/{id}")
    public Result deleteComment(@PathVariable("id") Long id) {
        try {
            adminInteractService.deleteComment(id);
            return Result.success("该留言及其关联数据已删除");
        } catch (Exception e) {
            return Result.error(500, "删除失败");
        }
    }

    @GetMapping("/comment/thread/{id}")
    public Result getCommentThread(@PathVariable("id") Long id) {
        try {
            List<Map<String, Object>> thread = adminInteractService.getCommentThread(id);
            return Result.success(thread);
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        }
    }

    // 评价

    @GetMapping("/reviews")
    public Result getReviews(
            @RequestParam(value = "content", required = false) String content,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize){

        Page<OrderReview> page = adminInteractService.getReviews(content, status, pageNum, pageSize);
        return Result.success(page);
    }

    @PutMapping("/review/status/{id}")
    public Result toggleReviewStatus(@PathVariable("id") Long id, @RequestParam("status") Integer status) {
        try {
            adminInteractService.toggleReviewStatus(id, status);
            return Result.success(status == 1 ? "评价已被隐藏" : "评价已恢复显示");
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        }
    }

    // 动态

    @GetMapping("/posts")
    public Result getPosts(
            @RequestParam(value = "content", required = false) String content,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize){

        Page<Post> page = adminInteractService.getPosts(content, pageNum, pageSize);
        return Result.success(page);
    }

    // 删除动态及其关联内容
    @DeleteMapping("/post/{id}")
    public Result deletePost(@PathVariable("id") Long id) {
        try {
            adminInteractService.deletePost(id);
            return Result.success("该动态及其评论、图片已删除");
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        } catch (Exception e) {
            return Result.error(500, "删除失败");
        }
    }
}
