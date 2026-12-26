package com.campus.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.common.result.Result;
import com.campus.system.entity.Post;
import com.campus.system.service.IPostService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/system/post")
public class PostController {
    @Autowired
    private IPostService postService;

    private Long getUserId(HttpServletRequest request) {
        Object uid = request.getAttribute("currentUserId");
        return uid == null ? null : Long.valueOf(uid.toString());
    }

    @PostMapping("/add")
    public Result addPost(@RequestBody Post post, HttpServletRequest request) {
        Long currentUserId = getUserId(request);
        if (currentUserId == null) {
            return Result.error(401, "请先登录");
        }

        if (post.getCommunityId() == null) {
            return Result.error(400, "请选择个人空间");
        }
        if (post.getTitle() == null || post.getTitle().trim().isEmpty()) {
            return Result.error(400, "帖子标题不能为空");
        }

        if (post.getTitle().length() > 200 || post.getContent() == null || post.getContent().isBlank() || post.getContent().length() > 4000) {
            return Result.error(400, "请填写标题和正文，标题最多 200 字，正文最多 4000 字");
        }
        try {
            postService.publishPost(post, currentUserId);
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
        return Result.success("发布成功");
    }

    @PostMapping("/delete")
    public Result deletePost(@RequestParam("id") Long postId, HttpServletRequest request) {
        Long currentUserId = getUserId(request);
        if (currentUserId == null) {
            return Result.error(401, "请先登录");
        }
        postService.deletePost(postId, currentUserId);
        return Result.success("删除成功");
    }

    @GetMapping("/list")
    public Result getPostList(
            @RequestParam(value = "communityId", required = false) Long communityId,
            @RequestParam(value = "feedType", defaultValue = "0") Integer feedType, // 0 为广场，1 为关注流
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "10") Integer size,
            HttpServletRequest request) {
        Long currentUserId = getUserId(request);

        try {
            Page<Post> postPage = postService.getPostPage(communityId, page, size, currentUserId, feedType);
            return Result.success(postPage);
        } catch (IllegalArgumentException e) {
            return Result.error(401, e.getMessage());
        }
    }

    @GetMapping("/detail")
    public Result getPostDetail(@RequestParam("id") Long id, HttpServletRequest request) {
        Long currentUserId = getUserId(request);

        Post post = postService.getPostDetail(id, currentUserId);

        if (post == null) {
            return Result.error(404, "帖子不存在或已被删除");
        }
        return Result.success(post);
    }

    //  获取私密空间动态流 (仅看自己和关注的人)
    @GetMapping("/private-feed")
    public Result getPrivateFeed(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "10") Integer size,
            HttpServletRequest request) {
        Long currentUserId = getUserId(request);
        if (currentUserId == null) return Result.error(401, "请先登录以查看动态");

        Page<Post> postPage = postService.getPrivateSpaceFeed(currentUserId, page, size);
        return Result.success(postPage);
    }
}
