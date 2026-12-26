package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.service.IUserRelationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/system/relation")
public class UserRelationController {
    @Autowired
    private IUserRelationService relationService;

    private Long getUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("currentUserId");
    }

    @PostMapping("/action")
    public Result doAction(@RequestBody java.util.Map<String, Object> params, HttpServletRequest request) {
        try {
            Long myId = getUserId(request);
            if (myId == null) return Result.error(401, "请先登录");
            Long targetId = Long.valueOf(params.get("targetId").toString());
            Integer action = (Integer) params.get("action");

            relationService.doAction(myId, targetId, action);
            return Result.success("操作成功");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @GetMapping("/status/{targetId}")
    public Result getStatus(@PathVariable("targetId") Long targetId, HttpServletRequest request) {
        Long myId = getUserId(request);
        if (myId == null) {
            return Result.success(0);
        }
        int status = relationService.getRelationStatus(myId, targetId);
        return Result.success(status);
    }

    @GetMapping("/list")
    public Result getList(
            @RequestParam("targetUserId") Long targetUserId,
            @RequestParam("type") Integer type,
            @RequestParam(value = "keyword", required = false) String keyword,
            HttpServletRequest request){
        Long myId = getUserId(request);
        return Result.success(relationService.getRelationList(myId, targetUserId, type, keyword));
    }

    @GetMapping("/blacklist")
    public Result getBlacklist(HttpServletRequest request) {
        Long myId = getUserId(request);
        return Result.success(relationService.getBlacklist(myId));
    }
}
