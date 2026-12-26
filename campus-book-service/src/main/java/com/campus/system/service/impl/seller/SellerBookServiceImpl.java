package com.campus.system.service.impl.seller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.Book;
import com.campus.system.entity.User;
import com.campus.system.service.IBookService;
import com.campus.system.service.seller.ISellerBookService;
import com.campus.system.service.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SellerBookServiceImpl implements ISellerBookService {
    @Autowired
    private IBookService bookService;

    @Autowired
    private IUserService userService;

    @Override
    public Page<Book> getMyBookList(String title, Integer status, Integer pageNum, Integer pageSize, Long currentSellerId) {
        Page<Book> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Book> qw = new QueryWrapper<>();

        // 仅查询当前商家未删除的商品
        qw.eq("user_id", currentSellerId).eq("is_deleted", 0);

        if (title != null && !title.trim().isEmpty()) {
            qw.like("title", title);
        }
        if (status != null) {
            qw.eq("status", status);
        }

        qw.orderByDesc("create_time");
        return bookService.page(page, qw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Book book, Long userId) {
        if (book.getTitle() == null || book.getPrice() == null) {
            throw new IllegalArgumentException("书名和价格为必填项");
        }
        if (book.getCategoryId() == null) book.setCategoryId(1);

        User user = userService.getById(userId);

        // 检查账号状态
        if (user != null && user.getStatus() != null && user.getStatus() == 1) {
            throw new SecurityException("您的账号处于违规封禁状态，无法发布商品");
        }

        // 仅优选商家（1）可以使用商家发布接口
        if (user == null || user.getUserType() == null || user.getUserType() != 1) {
            throw new SecurityException("仅认证的优选商家可使用专属通道发布商品");
        }

        bookService.publishBook(book, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBook(Book book, Long currentUserId) {
        bookService.updateBookInfo(book, currentUserId);
    }

    @Override
    public void offlineBook(Long id, Long currentUserId) {
        bookService.offlineBook(id, currentUserId);
    }

    @Override
    public void onlineBook(Long id, Long currentUserId) {
        bookService.onlineBook(id, currentUserId);
    }

    @Override
    public void softDeleteBook(Long id, Long currentUserId) {
        bookService.softDeleteBook(id, currentUserId);
    }
}
