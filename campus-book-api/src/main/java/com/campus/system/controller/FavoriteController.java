package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.entity.Favorite;
import com.campus.system.service.IFavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@RestController
@RequestMapping("/system/favorite")
public class FavoriteController {
    @Autowired
    private IFavoriteService favoriteService;

    private Long getUserId(HttpServletRequest request) {
        return Long.valueOf(request.getAttribute("currentUserId").toString());
    }

    @GetMapping("/list")
    public Result list(HttpServletRequest request) {
        List<Favorite> favorites = favoriteService.getFavoriteList(getUserId(request));
        return Result.success(favorites);
    }

    @PostMapping("/add")
    public Result add(@RequestBody Favorite favorite, HttpServletRequest request) {
        try {
            favoriteService.addFavorite(favorite, getUserId(request));
            return Result.success("成功加入想要列表！");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @PutMapping("/move")
    public Result moveFolder(@RequestBody Favorite req, HttpServletRequest request) {
        try {
            favoriteService.moveFolder(req, getUserId(request));
            return Result.success("成功移入文件夹");
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @DeleteMapping("/remove/{ids}")
    public Result remove(@PathVariable("ids") String ids, HttpServletRequest request) {
        favoriteService.removeFavorites(ids, getUserId(request));
        return Result.success("移除成功");
    }

    @DeleteMapping("/cancel/{bookId}")
    public Result cancelByBookId(@PathVariable("bookId") Long bookId, HttpServletRequest request) {
        favoriteService.cancelByBookId(bookId, getUserId(request));
        return Result.success("已取消想要");
    }

    @GetMapping("/check/{bookId}")
    public Result checkFavorite(@PathVariable("bookId") Long bookId, HttpServletRequest request) {
        try {
            boolean isFavorite = favoriteService.checkFavorite(bookId, getUserId(request));
            return Result.success(isFavorite);
        } catch (Exception e) {
            return Result.success(false); // 未登录或异常一律视为未收藏
        }
    }
}
