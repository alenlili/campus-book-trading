package com.campus.system.service.seller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.Book;

public interface ISellerBookService {

    Page<Book> getMyBookList(String title, Integer status, Integer pageNum, Integer pageSize, Long currentSellerId);

    void publish(Book book, Long userId);

    void updateBook(Book book, Long currentUserId);

    void offlineBook(Long id, Long currentUserId);

    void onlineBook(Long id, Long currentUserId);

    void softDeleteBook(Long id, Long currentUserId);
}