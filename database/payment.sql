-- 旧订单没有保存购物车数量，迁移时只能按一件处理。
ALTER TABLE `order`
  ADD COLUMN stock_quantity INT NOT NULL DEFAULT 1 COMMENT '下单时的购买数量',
  ADD COLUMN payment_no VARCHAR(40) CHARACTER SET ascii COLLATE ascii_bin DEFAULT NULL COMMENT '支付宝沙箱合并支付单号',
  ADD INDEX idx_order_payment (payment_no);

CREATE TABLE sandbox_payment (
  payment_no VARCHAR(40) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
  buyer_id BIGINT NOT NULL,
  amount DECIMAL(14,2) NOT NULL,
  order_count INT NOT NULL,
  expires_at DATETIME NOT NULL,
  trade_no VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin UNIQUE,
  closed TINYINT NOT NULL DEFAULT 0,
  INDEX idx_pending (closed,trade_no,expires_at)
) ENGINE=InnoDB;
