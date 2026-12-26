package com.campus.system.service.impl;

import com.campus.system.entity.Book;
import com.campus.system.entity.Order;

import java.math.BigDecimal;

/** 立即购买和书单结算共用商品价格、件数与交付规则。 */
final class OrderPricing {
    private OrderPricing() {}

    static void checkQuantity(Book book, int quantity) {
        boolean digital = Byte.valueOf((byte) 1).equals(book.getIsElectronic());
        if (quantity < 1 || (quantity > 1 && (digital || !"official".equals(book.getSellerType())))) {
            throw new IllegalArgumentException("电子资料和个人闲置每次只能购买一件");
        }
        if (!digital && (book.getStock() == null || book.getStock() < quantity)) {
            throw new IllegalArgumentException("库存不足，请重新选择数量");
        }
    }

    static void apply(Order order, Book book, BigDecimal unitPrice, int quantity,
                      Integer choice, String address) {
        checkQuantity(book, quantity);
        int method = deliveryMethod(book, choice);
        BigDecimal fee = BigDecimal.ZERO;
        boolean negotiate = false;
        if (method == 0) {
            if (address == null || address.isBlank() || address.length() > 255) {
                throw new IllegalArgumentException("请填写有效的收货地址");
            }
            if (Integer.valueOf(1).equals(book.getShippingType())) {
                fee = book.getFreightFee();
                if (fee == null || fee.signum() < 0) throw new IllegalArgumentException("固定运费设置有误");
            }
            negotiate = Integer.valueOf(2).equals(book.getShippingType());
        }
        // 计价以成交单价为准，固定运费每笔收一次。面交和电子交付不保存收货人信息。
        BigDecimal count = BigDecimal.valueOf(quantity);
        BigDecimal original = book.getOriginalPrice() == null ? book.getPrice() : book.getOriginalPrice().max(book.getPrice());
        BigDecimal total = unitPrice.multiply(count).add(fee);
        if (unitPrice.signum() <= 0 || unitPrice.scale() > 2 || total.precision() - total.scale() > 8
                || original.multiply(count).compareTo(BigDecimal.valueOf(100_000_000)) >= 0) {
            throw new IllegalArgumentException("订单金额超出范围");
        }
        order.setDeliveryMethod((byte) method);
        order.setAddress(method == 0 ? address.trim() : method == 1 ? "面交地点请私信沟通" : "电子交付");
        order.setStockQuantity(quantity);
        order.setFreightFee(fee);
        order.setFreightStatus(negotiate ? 1 : 0);
        order.setTotalAmount(total);
        order.setOriginalAmount(original.multiply(count));
        order.setCouponAmount(BigDecimal.ZERO);
        order.setPayStatus((byte) 0);
        order.setOrderStatus((byte) 0);
    }

    private static int deliveryMethod(Book book, Integer choice) {
        if (Byte.valueOf((byte) 1).equals(book.getIsElectronic())) return 2;
        Integer support = book.getDeliverySupport();
        if (support != null && (support == 0 || support == 1)) {
            if (choice == null || choice.equals(support)) return support;
        } else if (Integer.valueOf(2).equals(support) && choice != null && (choice == 0 || choice == 1)) {
            // 商品的 2 表示支持两种实体交付方式，订单的 2 专指电子交付。
            return choice;
        }
        throw new IllegalArgumentException("该书不支持所选交付方式");
    }
}
