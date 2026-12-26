package com.campus.system.service.impl.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.Book;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.Order;
import com.campus.system.entity.User;
import com.campus.system.mapper.BookMapper;
import com.campus.system.mapper.ChatMessageMapper;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.mapper.UserMapper;
import com.campus.common.utils.FileGCEngine;
import com.campus.system.service.admin.IAdminBookService;
import com.campus.system.service.impl.BookInventory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 后台商品管理
 */
@Service
public class AdminBookServiceImpl implements IAdminBookService {
    @Autowired
    private BookMapper bookMapper;
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private ChatMessageMapper chatMessageMapper;
    @Autowired
    private UserMapper userMapper;

    @Autowired
    private FileGCEngine fileGCEngine;

    @Override
    public Page<Book> getBookList(String title, Integer isElectronic, Integer status, Integer pageNum, Integer pageSize) {
        Page<Book> page = new Page<>(pageNum, pageSize);
        QueryWrapper<Book> qw = new QueryWrapper<>();

        if (title != null && !title.trim().isEmpty()) {
            qw.like("title", title);
        }
        if (isElectronic != null) qw.eq("is_electronic", isElectronic);
        if (status != null) qw.eq("status", status);

        qw.orderByDesc("create_time");
        bookMapper.selectPage(page, qw);

        if (page.getRecords().isEmpty()) return page;
        var sellerIds = page.getRecords().stream().map(Book::getUserId).distinct().toList();
        var sellers = userMapper.selectList(new QueryWrapper<User>().select("id", "nickname").in("id", sellerIds))
                .stream().collect(java.util.stream.Collectors.toMap(User::getId, user -> user));
        for (Book book : page.getRecords()) {
            User seller = sellers.get(book.getUserId());
            book.setSellerName(seller == null || seller.getNickname() == null ? "未命名用户" : seller.getNickname());
        }

        return page;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBook(Book book) {
        if (book.getId() == null) {
            throw new IllegalArgumentException("商品ID缺失");
        }

        // 更新前比对旧文件，回收已替换的资源
        Book oldBook = bookMapper.lockById(book.getId());
        if (oldBook == null) throw new IllegalArgumentException("书籍不存在");
        BookInventory.prepareEdit(oldBook, book);
        if (book.getPrice() != null && (book.getPrice().signum() <= 0 || book.getPrice().scale() > 2)) {
            throw new IllegalArgumentException("请填写有效价格");
        }
        if (book.getCoverImage() != null && !book.getCoverImage().equals(oldBook.getCoverImage())) {
            fileGCEngine.deletePhysicalFile(oldBook.getCoverImage());
        }
        if (book.getDetailImages() != null) {
            fileGCEngine.compareAndDestroy(oldBook.getDetailImages(), book.getDetailImages());
        }

        book.setUpdateTime(LocalDateTime.now());
        bookMapper.updateById(book);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void lockBook(Long id, String reason) {
        Book book = bookMapper.lockById(id);
        if (book == null) {
            throw new IllegalArgumentException("书籍不存在");
        }

        // 违规商品下架后同时隐藏，卖家不能自行重新上架
        book.setStatus(BookInventory.OFFLINE);
        book.setIsDeleted(1);
        bookMapper.updateById(book);

        // 通过系统消息通知卖家
        ChatMessage notice = new ChatMessage();
        notice.setFromUserId(0L);
        notice.setToUserId(book.getUserId());
        notice.setContent("《" + book.getTitle() + "》已被平台下架，原因是" + (reason == null || reason.isBlank() ? "违反平台规定" : reason.trim()));
        notice.setMsgType(1);
        notice.setCreateTime(LocalDateTime.now());
        chatMessageMapper.insert(notice);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unlockBook(Long id) {
        Book book = bookMapper.lockById(id);
        if (book == null) {
            throw new IllegalArgumentException("商品不存在");
        }

        if (book.getIsDeleted() == 0) {
            throw new IllegalStateException("该商品未被限制上架");
        }

        // 恢复卖家可见性，仍保持下架
        book.setIsDeleted(0);
        book.setStatus(BookInventory.OFFLINE);
        bookMapper.updateById(book);

        // 通知卖家已解封
        ChatMessage notice = new ChatMessage();
        notice.setFromUserId(0L);
        notice.setToUserId(book.getUserId());
        notice.setContent("《" + book.getTitle() + "》已解封，可以重新上架了。");
        notice.setMsgType(1);
        notice.setCreateTime(LocalDateTime.now());
        chatMessageMapper.insert(notice);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void permanentDeleteBook(Long id) {
        Book book = bookMapper.lockById(id);
        if (book == null) {
            throw new IllegalArgumentException("书籍不存在");
        }

        // 有历史订单的商品保留记录，避免交易明细缺失
        long orderCount = orderMapper.selectCount(new QueryWrapper<Order>().eq("book_id", id));
        if (orderCount > 0) {
            throw new IllegalStateException("商品已有交易记录，不能永久删除。");
        }

        bookMapper.deleteById(id);
    }
}
