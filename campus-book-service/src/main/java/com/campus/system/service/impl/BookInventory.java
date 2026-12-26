package com.campus.system.service.impl;

import com.campus.system.entity.Book;

public final class BookInventory {
    private BookInventory() {}

    public static final byte OFFLINE = 0;
    public static final byte ON_SALE = 1;
    public static final byte SOLD_OUT = 2;

    // 在持有商品行锁时调用。卖家、管理员都可能在订单扣减库存之前就打开了编辑窗口。
    public static void prepareEdit(Book current, Book edit) {
        if (edit.getIsElectronic() != null && !edit.getIsElectronic().equals(current.getIsElectronic())) {
            throw new IllegalArgumentException("已发布商品不能更改交付类型");
        }
        edit.setUserId(current.getUserId());
        edit.setSellerType(current.getSellerType());
        edit.setIsElectronic(current.getIsElectronic());
        edit.setIsDeleted(current.getIsDeleted());
        edit.setViewCount(null);
        edit.setWantCount(null);
        edit.setCreateTime(null);
        edit.setStatus(current.getStatus());

        Integer stock = edit.getStock();
        if (stock == null || stock.equals(edit.getOriginalStock()) || stock.equals(current.getStock())
                || !"official".equals(current.getSellerType()) || Byte.valueOf((byte) 1).equals(current.getIsElectronic())) {
            edit.setStock(null);
            return;
        }
        if (!java.util.Objects.equals(current.getStock(), edit.getOriginalStock())) {
            throw new IllegalArgumentException("库存已变化，请刷新后再修改");
        }
        if (stock < 0 || stock > 99999) throw new IllegalArgumentException("库存超出范围");
        // 卖家手动下架后可以先补货，何时重新开卖由卖家决定。
        if (current.getStatus() != OFFLINE) edit.setStatus(stock == 0 ? SOLD_OUT : ON_SALE);
    }
}
