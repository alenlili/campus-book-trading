package com.campus.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.common.result.Result;
import com.campus.system.entity.dto.InteractionDTO;
import com.campus.system.mapper.InteractionMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/interaction")
public class InteractionController {
    @Autowired
    private InteractionMapper interactionMapper;

    private Long getUserId(HttpServletRequest request) {
        return Long.valueOf(request.getAttribute("currentUserId").toString());
    }

    @GetMapping("/likes")
    public Result getLikesAndDislikes(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "10") Integer size,
            HttpServletRequest request) {
        return Result.success(interactionMapper.getLikesAndDislikes(new Page<>(page, size), getUserId(request)));
    }

    @GetMapping("/replies")
    public Result getReplies(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "10") Integer size,
            HttpServletRequest request) {
        return Result.success(interactionMapper.getReplies(new Page<>(page, size), getUserId(request)));
    }

    @GetMapping("/collections")
    public Result getMyCollections(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "10") Integer size,
            HttpServletRequest request) {
        return Result.success(interactionMapper.getMyCollections(new Page<>(page, size), getUserId(request)));
    }
}
