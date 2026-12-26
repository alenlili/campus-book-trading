package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.campus.common.event.SystemNoticeEvent;
import com.campus.system.entity.Book;
import com.campus.system.entity.Order;
import com.campus.system.entity.OrderReview;
import com.campus.system.entity.User;
import com.campus.system.entity.dto.ReviewSubmitDTO;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.mapper.OrderReviewMapper;
import com.campus.system.service.IBookService;
import com.campus.system.service.IUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderReviewServiceTest {
    private final OrderReviewServiceImpl service = new OrderReviewServiceImpl();
    private final OrderReviewMapper reviews = mock(OrderReviewMapper.class);
    private final IUserService users = mock(IUserService.class);
    private final ApplicationEventPublisher notices = mock(ApplicationEventPublisher.class);
    private final Order order = new Order();
    private final User seller = new User();
    private final Book book = new Book();
    private final ReviewSubmitDTO request = new ReviewSubmitDTO();
    private final OrderReview first = new OrderReview();

    @BeforeEach
    void setUp() {
        OrderMapper orders = mock(OrderMapper.class);
        IBookService books = mock(IBookService.class);
        ReflectionTestUtils.setField(service, "baseMapper", reviews);
        ReflectionTestUtils.setField(service, "orderMapper", orders);
        ReflectionTestUtils.setField(service, "userService", users);
        ReflectionTestUtils.setField(service, "bookService", books);
        ReflectionTestUtils.setField(service, "eventPublisher", notices);

        order.setId(81L);
        order.setOrderSn("20260081");
        order.setBuyerId(11L);
        order.setSellerId(12L);
        order.setOrderStatus((byte) 2);
        order.setDeliveryMethod((byte) 1);
        order.setBookId(51L);
        when(orders.lockById(81L)).thenReturn(order);
        when(books.getById(51L)).thenReturn(book);
        User buyer = new User();
        buyer.setId(11L);
        seller.setId(12L);
        seller.setUserType((byte) 0);
        when(users.list(ArgumentMatchers.<Wrapper<User>>any())).thenReturn(List.of(buyer, seller));
        request.setOrderId(81L);
        request.setScore(new BigDecimal("4.5"));
        first.setId(9L);
        first.setTargetId(12L);
        first.setEvaluateRole(1);
        first.setScore(request.getScore());
        when(reviews.selectList(any())).thenReturn(List.of(first));
        when(reviews.insert(any(OrderReview.class))).thenReturn(1);
    }

    private void submit(Long author, int expectedBlind) {
        service.submitReview(author, request);
        var saved = ArgumentCaptor.forClass(OrderReview.class);
        verify(reviews).insert(saved.capture());
        assertEquals(expectedBlind, saved.getValue().getIsBlind());
    }

    @Test
    void firstPhysicalReviewWaitsWithoutChangingRating() {
        submit(11L, 1);
        verify(users, never()).updateById(any(User.class));
        var notice = ArgumentCaptor.forClass(SystemNoticeEvent.class);
        verify(notices).publishEvent(notice.capture());
        assertEquals(12L, notice.getValue().getToUserId());
        assertTrue(notice.getValue().getContent().contains("7 天"));
    }

    @Test
    void replyPublishesBothReviews() {
        when(reviews.selectOne(any(), anyBoolean())).thenReturn(first);
        when(reviews.publishOnReply(9L)).thenReturn(1);
        submit(12L, 0);
        var updates = ArgumentCaptor.forClass(User.class);
        verify(users, times(2)).updateById(updates.capture());
        assertEquals(List.of(11L, 12L), updates.getAllValues().stream().map(User::getId).sorted().toList());
        verify(notices, times(2)).publishEvent(any(SystemNoticeEvent.class));
    }

    @Test
    void lateReplyOnlyUpdatesTheNewRecipient() {
        when(reviews.selectOne(any(), anyBoolean())).thenReturn(first);
        when(reviews.publishOnReply(9L)).thenReturn(0);
        submit(12L, 0);
        var update = ArgumentCaptor.forClass(User.class);
        verify(users).updateById(update.capture());
        assertEquals(11L, update.getValue().getId());
        assertNotNull(update.getValue().getBuyerRating());
        var notice = ArgumentCaptor.forClass(SystemNoticeEvent.class);
        verify(notices).publishEvent(notice.capture());
        assertEquals(11L, notice.getValue().getToUserId());
    }

    @Test
    void expiryChangesRatingCountAndNoticeOnlyOnce() {
        when(reviews.publishIfDue(9L, 81L)).thenReturn(1, 0);
        when(reviews.selectById(9L)).thenReturn(first);
        when(reviews.selectCount(any())).thenReturn(6L);
        service.publishExpiredReview(9L, 81L);
        service.publishExpiredReview(9L, 81L);

        var update = ArgumentCaptor.forClass(User.class);
        verify(users).updateById(update.capture());
        assertEquals(12L, update.getValue().getId());
        assertEquals(6, update.getValue().getReviewCount());
        assertEquals(0, request.getScore().compareTo(update.getValue().getSellerRating()));
        assertNull(update.getValue().getBuyerRating());
        var notice = ArgumentCaptor.forClass(SystemNoticeEvent.class);
        verify(notices).publishEvent(notice.capture());
        assertEquals(12L, notice.getValue().getToUserId());
    }

    @Test
    void unfinishedOrderCannotBePublished() {
        order.setOrderStatus((byte) 1);
        service.publishExpiredReview(9L, 81L);
        verifyNoInteractions(reviews, users, notices);
    }

    @Test
    void merchantReviewIsPublicImmediately() {
        seller.setUserType((byte) 1);
        submit(11L, 0);
    }

    @Test
    void electronicReviewIsPublicImmediately() {
        book.setIsElectronic((byte) 1);
        submit(11L, 0);
    }

    @Test
    void electronicDeliveryIsRememberedWhenTheBookIsUnavailable() {
        order.setDeliveryMethod((byte) 2);
        assertTrue(ReviewPolicy.singleSided(order, seller, null));
    }
}
