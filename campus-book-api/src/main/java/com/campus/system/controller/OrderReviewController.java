package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.entity.dto.ReviewSubmitDTO;
import com.campus.system.service.IOrderReviewService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/system/review")
public class OrderReviewController {
    @Autowired
    private IOrderReviewService reviewService;

    private Long getUserId(HttpServletRequest request) {
        return Long.valueOf(request.getAttribute("currentUserId").toString());
    }

    private Long getOptionalUserId(HttpServletRequest request) {
        return (Long) request.getAttribute("currentUserId");
    }

    @PostMapping("/submit")
    public Result submitReview(@RequestBody ReviewSubmitDTO dto, HttpServletRequest request) {
        try {
            reviewService.submitReview(getUserId(request), dto);
            return Result.success("评价提交成功");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @PostMapping("/append")
    public Result appendReview(@RequestBody Map<String, Object> params, HttpServletRequest request) {
        try {
            reviewService.appendReview(getUserId(request), params);
            return Result.success("追评发布成功");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @GetMapping("/list/user")
    public Result getUserReviewList(
            @RequestParam("userId") Long userId,
            @RequestParam("type") String type,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        Long currentUserId = getOptionalUserId(request);
        Map<String, Object> resultData = reviewService.getUserReviewList(userId, type, currentUserId, pageNum, pageSize);
        return Result.success(resultData);
    }

    @GetMapping("/list/book/{bookId}")
    public Result getBookReviewList(
            @PathVariable("bookId") Long bookId,
            @RequestParam(value = "filterType", defaultValue = "all") String filterType,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize) {

        Map<String, Object> resultData = reviewService.getBookReviewList(bookId, filterType, pageNum, pageSize);
        return Result.success(resultData);
    }

    @GetMapping("/stats/book/{bookId}")
    public Result getBookReviewStats(@PathVariable("bookId") Long bookId) {
        Map<String, Object> stats = reviewService.getBookReviewStats(bookId);
        return Result.success(stats);
    }
}
