package com.campus.system.service;

import com.campus.system.dto.BookPage;
import com.campus.system.dto.BookSearch;
import com.campus.system.entity.Book;
import com.baomidou.mybatisplus.spring.service.IService;
import java.util.List;
import java.util.Map;

public interface IBookService extends IService<Book> {
    void publishBook(Book book, Long userId);

    BookPage search(BookSearch query, Long viewer);

    List<Map<String, String>> listCampuses(Long viewer);

    Book getBookDetail(Long id);

    List<Book> getUserBooks(Long userId);

    void offlineBook(Long id, Long currentUserId);

    void onlineBook(Long id, Long currentUserId);

    void updateBookInfo(Book book, Long currentUserId);

    void softDeleteBook(Long id, Long currentUserId);

    Book getBookInfoByIsbn(String isbn);

    String cacheRemoteCoverImage(String coverImageUrl, String isbn);
}
