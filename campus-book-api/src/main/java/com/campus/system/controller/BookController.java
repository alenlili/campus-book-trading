package com.campus.system.controller;

import com.campus.common.result.Result;
import com.campus.system.dto.BookPage;
import com.campus.system.dto.BookSearch;
import com.campus.system.entity.Book;
import com.campus.system.service.IBookService;
import com.campus.system.service.IOrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.Duration;

@RestController
@RequestMapping("/system/book")
public class BookController {
    private static final Logger log = LoggerFactory.getLogger(BookController.class);

    @Autowired
    private IBookService bookService;

    @Autowired
    private IOrderService orderService;

    private Long getCurrentUserId(HttpServletRequest request) {
        Object currentUserId = request.getAttribute("currentUserId");
        return currentUserId != null ? Long.valueOf(currentUserId.toString()) : null;
    }

    @PostMapping("/publish")
    public Result publish(@RequestBody Book book, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);
        if (userId == null) {
            return Result.error(401, "身份校验失败，请重新登录");
        }

        try {
            bookService.publishBook(book, userId);
            return Result.success("书籍发布成功！");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        } catch (Exception e) {
            return Result.error(500, "服务器繁忙，发布失败，请稍后重试");
        }
    }

    @GetMapping("/list")
    public Result list(BookSearch query, HttpServletRequest request) {
        try {
            return Result.success(bookService.search(query, getCurrentUserId(request)).records());
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @GetMapping("/search")
    public Result search(BookSearch query, HttpServletRequest request) {
        try {
            BookPage page = bookService.search(query, getCurrentUserId(request));
            return Result.success(page);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        }
    }

    @GetMapping("/campuses")
    public Result campuses(HttpServletRequest request) {
        return Result.success(bookService.listCampuses(getCurrentUserId(request)));
    }

    @GetMapping("/detail/{id}")
    public Result detail(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            Book book = bookService.getBookDetail(id);
            if (!book.getUserId().equals(getCurrentUserId(request))) {
                book.setFileUrl(null);
            }
            return Result.success(book);
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        }
    }

    @GetMapping("/user/{userId}")
    public Result getUserBooks(@PathVariable("userId") Long userId, HttpServletRequest request) {
        java.util.List<Book> list = bookService.getUserBooks(userId);
        if (!userId.equals(getCurrentUserId(request))) {
            list.forEach(book -> book.setFileUrl(null));
        }
        return Result.success(list);
    }

    @PutMapping("/offline/{id}")
    public Result offlineBook(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            bookService.offlineBook(id, getCurrentUserId(request));
            return Result.success("商品已成功下架");
        } catch (IllegalArgumentException e) {
            return Result.error(404, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @PutMapping("/online/{id}")
    public Result onlineBook(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            bookService.onlineBook(id, getCurrentUserId(request));
            return Result.success("重新上架成功！");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @PutMapping("/update")
    public Result updateBook(@RequestBody Book book, HttpServletRequest request) {
        Long currentUserId = getCurrentUserId(request);
        if (currentUserId == null) {
            return Result.error(401, "身份校验失败，请重新登录");
        }

        try {
            bookService.updateBookInfo(book, currentUserId);
            return Result.success("商品信息已更新");
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @PutMapping("/softDelete/{id}")
    public Result softDeleteBook(@PathVariable("id") Long id, HttpServletRequest request) {
        try {
            bookService.softDeleteBook(id, getCurrentUserId(request));
            return Result.success("商品已下架并从库中移除");
        } catch (SecurityException e) {
            return Result.error(403, e.getMessage());
        }
    }

    @GetMapping("/checkPurchase/{bookId}")
    public Result checkPurchase(@PathVariable("bookId") Long bookId, HttpServletRequest request) {
        Long userId = getCurrentUserId(request);

        // 只有已付款且未取消的订单可以解锁电子书。
        boolean purchased = orderService.exists(new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.campus.system.entity.Order>()
                .eq("buyer_id", userId)
                .eq("book_id", bookId)
                .eq("pay_status", 1)
                .ne("order_status", 3));

        return Result.success(purchased);
    }

    @GetMapping("/cover")
    public ResponseEntity<byte[]> proxyOpenLibraryCover(@RequestParam("url") String url) {
        try {
            String localCoverImage = bookService.cacheRemoteCoverImage(url, null);
            if (localCoverImage != null && !localCoverImage.isEmpty()) {
                return ResponseEntity.status(302)
                        .location(URI.create(localCoverImage))
                        .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                        .build();
            }

            return ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ISBN 自动填充只提供书目信息，售价和库存由发布者确认。
    @GetMapping("/isbn/{isbn}")
    public Result getBookInfoByIsbn(@PathVariable("isbn") String isbn) {
        try {
            Book book = bookService.getBookInfoByIsbn(isbn);
            return Result.success(book);
        } catch (IllegalArgumentException e) {
            return Result.error(400, e.getMessage());
        } catch (IllegalStateException e) {
            return Result.error(404, e.getMessage());
        } catch (Exception e) {
            log.error("ISBN识别服务异常，isbn={}", isbn, e);
            return Result.error(500, "ISBN识别服务异常，请稍后重试");
        }
    }
}
