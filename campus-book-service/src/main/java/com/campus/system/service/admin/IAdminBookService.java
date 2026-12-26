package com.campus.system.service.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.Book;

/**
 * 后台管理端 - 书籍审核与管控服务接口
 */
public interface IAdminBookService {

    Page<Book> getBookList(String title, Integer isElectronic, Integer status, Integer pageNum, Integer pageSize);

    void updateBook(Book book);

    void lockBook(Long id, String reason);

    void unlockBook(Long id);

    void permanentDeleteBook(Long id);
}