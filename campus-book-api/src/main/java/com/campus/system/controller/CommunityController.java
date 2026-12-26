package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.entity.Community;
import com.campus.system.service.ICommunityService;
import com.campus.system.service.IUserRelationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/system/community")
public class CommunityController {
    @Autowired
    private ICommunityService communityService;

    @Autowired
    private IUserRelationService relations;

    private Long getUserId(HttpServletRequest request) {
        Object currentUserIdObj = request.getAttribute("currentUserId");
        return currentUserIdObj != null ? Long.valueOf(currentUserIdObj.toString()) : null;
    }

    @PostMapping("/open-space")
    public Result openPersonalSpace(HttpServletRequest request) {
        Long currentUserId = getUserId(request);
        if (currentUserId == null) return Result.error(401, "请先登录");

        Community space = communityService.openOrGetPersonalSpace(currentUserId);
        return Result.success(space);
    }

    @PostMapping("/update-cover")
    public Result updateCover(@RequestParam("coverImage") String coverImage, HttpServletRequest request) {
        Long currentUserId = getUserId(request);
        if (currentUserId == null) return Result.error(401, "请先登录");

        communityService.updateSpaceCover(currentUserId, coverImage);
        return Result.success("封面更新成功");
    }

    @GetMapping("/list")
    public Result getCommunityList(@RequestParam(value = "type", required = false) Integer type) {
        if (Integer.valueOf(0).equals(type)) return Result.success(List.of());
        List<Community> list = communityService.getCommunityList(type);
        return Result.success(list);
    }

    @GetMapping("/check-space")
    public Result<Long> checkSpace(HttpServletRequest request) {
        Long currentUserId = getUserId(request);
        if (currentUserId == null) return Result.error(401, "请先登录");

        com.campus.system.entity.Community space = communityService.getOne(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.campus.system.entity.Community>()
                        .eq("type", 0)
                        .eq("owner_id", currentUserId)
        );

        if (space != null) {
            return Result.success(space.getId());
        }
        return Result.success(null);
    }

    @GetMapping("/user-space/{userId}")
    public Result getUserSpace(@PathVariable("userId") Long userId, HttpServletRequest request) {
        Long viewer = getUserId(request);
        if (viewer != null && relations.getMutualBlacklistIds(viewer).contains(userId)) return Result.success(null);
        Community space = communityService.getOne(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<Community>()
                        .eq("owner_id", userId)
                        .eq("type", 0)
        );
        // 找到了返回完整的 space 对象 (前端取 res.data.id)，找不到返回 null
        return Result.success(space);
    }
}
