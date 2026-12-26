CREATE INDEX idx_book_listing ON book (status, is_deleted, update_time, id);
CREATE INDEX idx_book_category ON book (category_id, status, is_deleted, stock);
CREATE INDEX idx_category_parent ON category (parent_id);
CREATE INDEX idx_address_default ON user_address (user_id, is_default, create_time, id);
CREATE INDEX idx_favorite_recent ON favorite (user_id, create_time, id);
CREATE INDEX idx_order_interest ON `order` (buyer_id, pay_status, pay_time, book_id, order_status);
CREATE INDEX idx_user_campus ON `user` (school, campus, status);
