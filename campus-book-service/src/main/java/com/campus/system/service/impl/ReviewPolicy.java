package com.campus.system.service.impl;

import com.campus.system.entity.Book;
import com.campus.system.entity.Order;
import com.campus.system.entity.User;

final class ReviewPolicy {
    private ReviewPolicy() {}

    // 订单详情、待评价列表与提交时共用同一条规则。
    static boolean singleSided(Order order, User seller, Book book) {
        return Byte.valueOf((byte) 2).equals(order.getDeliveryMethod())
                || (seller != null && Byte.valueOf((byte) 1).equals(seller.getUserType()))
                || (book != null && Byte.valueOf((byte) 1).equals(book.getIsElectronic()));
    }
}
