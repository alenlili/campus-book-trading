package com.campus.system.service.impl;

import com.campus.system.entity.Book;
import com.campus.system.entity.Order;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class OrderPricingTest {
    private final Book book = new Book();
    private final Order order = new Order();

    OrderPricingTest() {
        book.setSellerType("official");
        book.setIsElectronic((byte) 0);
        book.setPrice(new BigDecimal("10.00"));
        book.setStock(3);
        book.setDeliverySupport(2);
        book.setShippingType(1);
        book.setFreightFee(new BigDecimal("4.50"));
    }

    @Test
    void multiCopyShippingFeeOnlyChargedOnce() {
        OrderPricing.apply(order, book, book.getPrice(), 3, 0, "校园自提点");
        assertEquals(3, order.getStockQuantity());
        assertEquals(new BigDecimal("34.50"), order.getTotalAmount());
        assertEquals(new BigDecimal("30.00"), order.getOriginalAmount());
    }

    @Test
    void pickupKeepsDiscountWithoutCopyingBuyerAddress() {
        OrderPricing.apply(order, book, new BigDecimal("8.00"), 1, 1, "默认收货地址");
        assertEquals(new BigDecimal("8.00"), order.getTotalAmount());
        assertEquals(BigDecimal.ZERO, order.getFreightFee());
        assertFalse(order.getAddress().contains("默认收货地址"));
        assertEquals(1, order.getDeliveryMethod().intValue());
    }

    @Test
    void electronicCopyNeverNeedsAnAddressOrMultipleCopies() {
        book.setIsElectronic((byte) 1);
        book.setStock(0);
        OrderPricing.apply(order, book, book.getPrice(), 1, null, null);
        assertEquals(2, order.getDeliveryMethod().intValue());
        assertThrows(IllegalArgumentException.class, () -> OrderPricing.checkQuantity(book, 2));
    }

    @Test
    void rejectsIncompatibleDeliveryAndInvalidQuantity() {
        assertThrows(IllegalArgumentException.class, () -> OrderPricing.checkQuantity(book, 4));
        assertThrows(IllegalArgumentException.class, () -> OrderPricing.checkQuantity(book, 0));
        assertThrows(IllegalArgumentException.class, () -> OrderPricing.apply(order, book, book.getPrice(), 1, 0, "  "));
        book.setDeliverySupport(0);
        assertThrows(IllegalArgumentException.class, () -> OrderPricing.apply(order, book, book.getPrice(), 1, 1, "地址"));
        book.setSellerType("c2c");
        assertThrows(IllegalArgumentException.class, () -> OrderPricing.checkQuantity(book, 2));
    }
}
