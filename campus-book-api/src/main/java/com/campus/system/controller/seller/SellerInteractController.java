package com.campus.system.controller.seller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.common.result.Result;
import com.campus.system.entity.Post;
import com.campus.system.service.seller.ISellerInteractService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/system/seller/interact")
public class SellerInteractController {
    @Autowired
    private ISellerInteractService sellerInteractService;

    private Long getUserId(HttpServletRequest request) {
        Object userIdObj = request.getAttribute("currentUserId");
        if (userIdObj == null) {
            throw new SecurityException("身份校验失败");
        }
        return Long.valueOf(userIdObj.toString());
    }

    // 留言

    @GetMapping("/comments")
    public Result getMyBookComments(
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        try {
            Map<String, Object> resData = sellerInteractService.getMyBookComments(pageNum, pageSize, getUserId(request));
            return Result.success(resData);
        } catch (SecurityException e) {
            return Result.error(401, e.getMessage());
        }
    }

    @GetMapping("/comment/thread/{id}")
    public Result getCommentThread(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            java.util.List<java.util.Map<String, Object>> thread = sellerInteractService.getCommentThread(id, getUserId(request));
            return Result.success(thread);
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @DeleteMapping("/comment/{id}")
    public Result deleteMyComment(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            sellerInteractService.deleteMyComment(id, getUserId(request));
            return Result.success("留言清理成功");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        } catch (Exception e) {
            return Result.error(500, "删除失败");
        }
    }

    // 动态

    @GetMapping("/posts")
    public Result getMyPosts(
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        try {
            Page<Post> page = sellerInteractService.getMyPosts(pageNum, pageSize, getUserId(request));
            return Result.success(page);
        } catch (SecurityException e) {
            return Result.error(401, e.getMessage());
        }
    }

    @PostMapping("/post/publish")
    public Result quickPublishPost(@RequestBody Post post, HttpServletRequest request) {
        sellerInteractService.quickPublishPost(post, getUserId(request));
        return Result.success("动态发布成功");
    }

    @DeleteMapping("/post/{id}")
    public Result deleteMyPost(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            sellerInteractService.deleteMyPost(id, getUserId(request));
            return Result.success("动态删除成功");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        } catch (Exception e) {
            return Result.error(500, "删除失败");
        }
    }
}
