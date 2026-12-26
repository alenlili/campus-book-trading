package com.campus.system.service.impl;

import com.campus.system.entity.Book;
import com.campus.system.entity.User;
import com.campus.system.service.IUserService;

import java.math.BigDecimal;
import com.campus.system.mapper.BookMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookInventoryTest {
    private Book listing(byte status, int stock) {
        Book book = new Book();
        book.setId(31L);
        book.setUserId(7L);
        book.setSellerType("official");
        book.setStatus(status);
        book.setStock(stock);
        book.setIsElectronic((byte) 0);
        book.setIsDeleted(0);
        return book;
    }

    private Book edit(int before, int after) {
        Book change = new Book();
        change.setOriginalStock(before);
        change.setStock(after);
        return change;
    }

    @Test
    void onlyMerchantListingsKeepTheRequestedQuantity() {
        User owner = new User();
        owner.setStatus(0);
        IUserService users = mock(IUserService.class);
        when(users.getById(7L)).thenReturn(owner);
        BookMapper mapper = mock(BookMapper.class);
        when(mapper.insert(any(Book.class))).thenReturn(1);
        BookServiceImpl service = new BookServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        ReflectionTestUtils.setField(service, "userService", users);

        for (byte type : new byte[]{0, 1}) {
            owner.setUserType(type);
            Book book = listing(BookInventory.ON_SALE, 4);
            book.setTitle("图书");
            book.setPrice(BigDecimal.TEN);
            service.publishBook(book, 7L);
            assertEquals(type == 1 ? 4 : 1, book.getStock());
            assertEquals(type == 1 ? "official" : "c2c", book.getSellerType());
        }
    }

    @Test
    void editingTitleDoesNotUndoASaleOrARestriction() {
        Book current = listing(BookInventory.OFFLINE, 3);
        current.setIsDeleted(1);
        Book change = edit(4, 4);
        change.setStatus(BookInventory.ON_SALE);
        change.setIsDeleted(0);
        change.setTitle("图书新版");
        BookInventory.prepareEdit(current, change);
        assertNull(change.getStock());
        assertEquals(1, change.getIsDeleted());
        assertEquals(BookInventory.OFFLINE, change.getStatus());
    }

    @Test
    void rejectStockChangeWhenAnotherOrderHasReservedOneCopy() {
        Book current = listing(BookInventory.ON_SALE, 3);
        assertThrows(IllegalArgumentException.class, () -> BookInventory.prepareEdit(current, edit(4, 5)));
    }

    @Test
    void restockingDoesNotRelistAManuallyWithdrawnBook() {
        Book change = edit(0, 5);
        BookInventory.prepareEdit(listing(BookInventory.OFFLINE, 0), change);
        assertEquals(5, change.getStock());
        assertEquals(BookInventory.OFFLINE, change.getStatus());
        BookInventory.prepareEdit(listing(BookInventory.SOLD_OUT, 0), change);
        assertEquals(BookInventory.ON_SALE, change.getStatus());
        Book empty = edit(5, 0);
        BookInventory.prepareEdit(listing(BookInventory.ON_SALE, 5), empty);
        assertEquals(BookInventory.SOLD_OUT, empty.getStatus());
    }

    @Test
    void personalCopyCannotBeRelistedWhileItsOrderIsOpen() {
        Book personal = listing(BookInventory.SOLD_OUT, 0);
        personal.setSellerType("c2c");
        BookMapper mapper = mock(BookMapper.class);
        when(mapper.lockById(31L)).thenReturn(personal);
        when(mapper.hasOpenOrder(31L)).thenReturn(true);
        BookServiceImpl service = new BookServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        assertThrows(IllegalArgumentException.class, () -> service.onlineBook(31L, 7L));
        assertEquals(0, personal.getStock());
        Book change = edit(0, 1);
        BookInventory.prepareEdit(personal, change);
        assertNull(change.getStock());
    }
}
