package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.service.ICommunityRelationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/system/community-relation")
public class CommunityRelationController {
    @Autowired
    private ICommunityRelationService relationService;

    private Long getUserId(HttpServletRequest request) {
        Object currentUserIdObj = request.getAttribute("currentUserId");
        return currentUserIdObj != null ? Long.valueOf(currentUserIdObj.toString()) : null;
    }

    @PostMapping("/action")
    public Result doAction(
            @RequestParam("targetType") Integer targetType,
            @RequestParam("targetId") Long targetId,
            @RequestParam("relationType") Integer relationType,
            HttpServletRequest request) {
        try {
            Long currentUserId = getUserId(request);
            if (currentUserId == null) return Result.error(401, "请先登录");

            // true 表示已选中，false 表示已取消。
            boolean isAdded = relationService.toggleAction(currentUserId, targetType, targetId, relationType);

            return Result.success(isAdded);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        } catch (Exception e) {
            return Result.error(500, "操作失败，请稍后重试");
        }
    }
}
