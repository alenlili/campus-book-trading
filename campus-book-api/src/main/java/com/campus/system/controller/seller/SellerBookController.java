package com.campus.system.controller.seller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.common.result.Result;
import com.campus.system.entity.Book;
import com.campus.system.service.seller.ISellerBookService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/system/seller/book")
public class SellerBookController {
    @Autowired
    private ISellerBookService sellerBookService;

    private Long getUserId(HttpServletRequest request) {
        Object userIdObj = request.getAttribute("currentUserId");
        if (userIdObj == null) {
            throw new SecurityException("身份校验失败");
        }
        return Long.valueOf(userIdObj.toString());
    }

    @GetMapping("/list")
    public Result getMyBookList(
            @RequestParam(value = "title", required = false) String title,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "pageNum", defaultValue = "1") Integer pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") Integer pageSize,
            HttpServletRequest request) {
        try {
            Page<Book> pageData = sellerBookService.getMyBookList(title, status, pageNum, pageSize, getUserId(request));
            return Result.success(pageData);
        } catch (SecurityException e) {
            return Result.error(401, e.getMessage());
        }
    }

    @PostMapping("/publish")
    public Result publish(@RequestBody Book book, HttpServletRequest request) {
        try {
            sellerBookService.publish(book, getUserId(request));
            return Result.success("商品发布成功！");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @PutMapping("/update")
    public Result updateBook(@RequestBody Book book, HttpServletRequest request) {
        try {
            sellerBookService.updateBook(book, getUserId(request));
            return Result.success("商品信息已更新");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @PutMapping("/offline/{id}")
    public Result offlineBook(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            sellerBookService.offlineBook(id, getUserId(request));
            return Result.success("商品已成功下架");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @PutMapping("/online/{id}")
    public Result onlineBook(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            sellerBookService.onlineBook(id, getUserId(request));
            return Result.success("重新上架成功！");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @PutMapping("/softDelete/{id}")
    public Result softDeleteBook(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            sellerBookService.softDeleteBook(id, getUserId(request));
            return Result.success("商品已从您的专属库中移除");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }
}
