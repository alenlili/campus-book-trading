package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.system.entity.*;
import com.campus.system.entity.dto.OrderDetailDTO;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.mapper.OrderReviewMapper;
import com.campus.system.service.*;
import com.campus.system.payment.AlipaySandbox;
import com.campus.system.payment.PaymentService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.Map;
import java.util.List;
import java.util.function.BiConsumer;

@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements IOrderService {
    @Autowired
    private IUserService userService;
    @Autowired
    private IUserRelationService relations;
    @Autowired
    private PaymentService paymentService;
    @Autowired
    private AlipaySandbox gateway;
    @Autowired
    private IBookService bookService;
    @Autowired
    private IFavoriteService favoriteService;
    @Autowired
    private IChatMessageService chatMessageService;
    @Autowired
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;
    @Autowired
    private IOrderReviewService orderReviewService;
    @Autowired
    private OrderReviewMapper orderReviewMapper;
    @Autowired
    private ISystemFeedbackService feedbackService;

    /**
     * 发送订单状态通知
     * 先保存消息，再通过回调推送给在线用户
     */
    private void saveAndPushSystemMsg(Long fromUserId, Long toUserId, String content, BiConsumer<Long, ChatMessage> wsPusher) {
        ChatMessage msg = new ChatMessage();
        msg.setFromUserId(fromUserId);
        msg.setToUserId(toUserId);
        msg.setMsgType(1); // 消息类型1表示系统通知
        msg.setContent(content);
        msg.setIsRead((byte) 0);

        chatMessageService.save(msg);

        if (wsPusher != null) {
            wsPusher.accept(toUserId, msg);
        }
    }

    /**
     * 系统通知使用官方账号（fromUserId=0）发送
     */
    private void saveAndPushSystemMsg(Long toUserId, String content, BiConsumer<Long, ChatMessage> wsPusher) {
        saveAndPushSystemMsg(0L, toUserId, content, wsPusher);
    }

    private boolean isPhysicalBook(Book book) {
        return book != null && book.getIsElectronic() != null && book.getIsElectronic() == 0;
    }

    private void checkSellers(List<Book> books, Long buyerId) {
        var ids = books.stream().map(Book::getUserId).distinct().toList();
        if (ids.contains(buyerId)) throw new IllegalArgumentException("不能购买自己发布的书籍");
        var blocked = relations.getMutualBlacklistIds(buyerId);
        if (ids.stream().anyMatch(blocked::contains)) throw new SecurityException("当前无法与该用户交易");
        var sellers = userService.listByIds(ids);
        if (sellers.size() != ids.size() || sellers.stream().anyMatch(seller -> !Integer.valueOf(0).equals(seller.getStatus()))) {
            throw new IllegalArgumentException("卖家账号暂不可交易");
        }
    }

    private void decrementPhysicalStockOrThrow(Book book, int quantity) {
        if (!isPhysicalBook(book)) {
            return;
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("购买数量异常");
        }

        boolean updated = bookService.update()
                .setSql("status = CASE WHEN stock - " + quantity + " <= 0 THEN 2 ELSE status END")
                .setSql("stock = stock - " + quantity)
                .eq("id", book.getId())
                .eq("is_electronic", 0)
                .eq("is_deleted", 0)
                .eq("price", book.getPrice())
                .eq("status", 1)
                .gt("stock", quantity - 1)
                .update();
        if (!updated) {
            throw new IllegalArgumentException("手慢了，商品库存不足或已下架");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createOrder(Order orderRequest, Long buyerId, BiConsumer<Long, ChatMessage> wsPusher) {
        Book book = bookService.getById(orderRequest.getBookId());
        if (book == null || book.getStatus() == null || book.getStatus() != 1
                || (book.getIsDeleted() != null && book.getIsDeleted() == 1)
                || (isPhysicalBook(book) && (book.getStock() == null || book.getStock() <= 0))) {
            throw new IllegalArgumentException("手慢了，商品已被抢光或下架");
        }
        checkSellers(List.of(book), buyerId);

        // 扣减库存。实体书使用条件更新，避免并发下单超卖；电子书视为无限库存。
        decrementPhysicalStockOrThrow(book, 1);

        Order newOrder = createDraft(book, buyerId);

        // 特价卡按消息行加锁。并发下单时，后一个请求读到的是已核销状态。
        java.math.BigDecimal finalPrice = book.getPrice(); // 默认使用商品原价

        if (orderRequest.getExtMsgId() != null) {
            ChatMessage msg = baseMapper.lockCard(orderRequest.getExtMsgId());
            if (msg == null || msg.getMsgType() != 2) throw new IllegalArgumentException("特价卡不存在");
            if (!book.getUserId().equals(msg.getFromUserId()) || !buyerId.equals(msg.getToUserId())) {
                throw new IllegalArgumentException("专属特价卡与当前买卖双方不匹配");
            }
            try {
                com.fasterxml.jackson.databind.JsonNode extData = objectMapper.readTree(msg.getExtData());
                int status = extData.get("status").asInt();
                long expireTime = extData.get("expireTime").asLong();
                java.math.BigDecimal customPrice = new java.math.BigDecimal(extData.get("customPrice").asText());
                if (customPrice.signum() <= 0 || customPrice.scale() > 2) {
                    throw new IllegalArgumentException("专属特价金额异常");
                }

                // 特价卡须未核销、未过期且绑定当前书籍
                if (status == 0 && System.currentTimeMillis() <= expireTime
                        && extData.get("bookId").asLong() == book.getId()) {
                    // 使用卖家给当前买家的报价
                    finalPrice = customPrice;

                    // 标记为已交易（1），防止重复核销
                    ((com.fasterxml.jackson.databind.node.ObjectNode) extData).put("status", 1);
                    msg.setExtData(objectMapper.writeValueAsString(extData));
                    if (!chatMessageService.updateById(msg)) throw new IllegalStateException("卡片核销失败");

                    // 通知卖家同步卡片状态
                    if (wsPusher != null) {
                        wsPusher.accept(msg.getFromUserId(), msg);
                    }
                } else {

                    throw new IllegalArgumentException("该专属特价卡已失效或商品不匹配");
                }
            } catch (com.fasterxml.jackson.core.JsonProcessingException | NumberFormatException e) {
                throw new IllegalArgumentException("特价卡格式有误，请卖家重新发送");
            }
        }

        Integer method = orderRequest.getDeliveryMethod() == null ? null : orderRequest.getDeliveryMethod().intValue();
        OrderPricing.apply(newOrder, book, finalPrice, 1, method, orderRequest.getAddress());
        newOrder.setRemark(orderRequest.getRemark());
        savePricedOrder(newOrder);

        // 买家下单时填写的留言同时发送给卖家
        if (orderRequest.getRemark() != null && !orderRequest.getRemark().trim().isEmpty()) {
            ChatMessage chat = new ChatMessage();
            chat.setFromUserId(buyerId);
            chat.setToUserId(book.getUserId());
            chat.setContent("【快捷提示：我已拍下《" + book.getTitle() + "》，准备付款中】\n" + orderRequest.getRemark());
            chat.setIsRead((byte) 0);
            chat.setMsgType(0);
            chatMessageService.save(chat);
            if (wsPusher != null) wsPusher.accept(book.getUserId(), chat);
        }

        return newOrder.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> batchCreateOrder(Map<String, Object> payload, Long currentUserId) {
        String address = payload.get("address") instanceof String text ? text : null;
        if (!(payload.get("items") instanceof List<?> items) || items.isEmpty() || items.size() > 100) {
            throw new IllegalArgumentException("每次请选择 1 至 100 种商品");
        }
        Map<Long, Map<?, ?>> choices = new java.util.HashMap<>();
        for (Object row : items) {
            if (!(row instanceof Map<?, ?> item) || !(item.get("favoriteId") instanceof Number id)
                    || choices.put(id.longValue(), item) != null) {
                throw new IllegalArgumentException("收藏记录重复或格式有误");
            }
        }

        // 先锁定本人的收藏，再按书籍编号扣库存，避免重复结算和反向加锁。
        List<Favorite> favorites = favoriteService.list(new QueryWrapper<Favorite>()
                .eq("user_id", currentUserId).in("id", choices.keySet()).orderByAsc("id").last("FOR UPDATE"));
        if (favorites.size() != items.size()) throw new IllegalArgumentException("收藏记录已变更，请刷新书单");
        favorites.sort(java.util.Comparator.comparing(Favorite::getBookId));
        var bookIds = favorites.stream().map(Favorite::getBookId).toList();
        var books = bookService.listByIds(bookIds);
        if (books.size() != items.size()) throw new IllegalArgumentException("部分商品已经失效");
        checkSellers(books, currentUserId);
        var byId = books.stream().collect(java.util.stream.Collectors.toMap(Book::getId, b -> b));

        List<Long> createdOrderIds = new java.util.ArrayList<>();
        for (Favorite fav : favorites) {
            Book book = byId.get(fav.getBookId());
            if (book.getStatus() == null || book.getStatus() != 1 || Integer.valueOf(1).equals(book.getIsDeleted())) {
                throw new IllegalArgumentException("《" + book.getTitle() + "》已下架");
            }
            Map<?, ?> choice = choices.get(fav.getId());
            int quantity = choice.containsKey("quantity") ? integer(choice.get("quantity"))
                    : fav.getQuantity() == null ? 1 : fav.getQuantity();
            Integer method = choice.get("deliveryMethod") == null ? null : integer(choice.get("deliveryMethod"));

            Order order = createDraft(book, currentUserId);
            OrderPricing.apply(order, book, book.getPrice(), quantity, method, address);
            decrementPhysicalStockOrThrow(book, quantity);
            savePricedOrder(order);
            createdOrderIds.add(order.getId());
        }

        favoriteService.removeByIds(choices.keySet());
        bookService.update().setSql("want_count = GREATEST(IFNULL(want_count, 0) - 1, 0)")
                .in("id", bookIds).update();
        return createdOrderIds;
    }

    private int integer(Object value) {
        if (!(value instanceof Integer n)) throw new IllegalArgumentException("请检查件数和交付方式");
        return n;
    }

    private Order createDraft(Book book, Long buyerId) {
        Order order = new Order();
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        order.setOrderSn("SN" + time + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        order.setBuyerId(buyerId);
        order.setSellerId(book.getUserId());
        order.setBookId(book.getId());
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void mockPayOrders(List<Long> orderIds, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher) {
        paymentService.mock(orderIds, currentUserId, wsPusher);
    }

    private void savePricedOrder(Order order) {
        if (order.getFreightFee() == null || order.getFreightFee().signum() < 0 || order.getTotalAmount().compareTo(order.getFreightFee()) <= 0) {
            throw new IllegalArgumentException("商品价格或运费异常");
        }
        if (!save(order)) throw new IllegalStateException("订单保存失败");
    }

    @Override
    public List<Order> getOrderList(String role, Long userId) {
        QueryWrapper<Order> queryWrapper = new QueryWrapper<>();

        if ("buyer".equals(role)) {
            queryWrapper.eq("buyer_id", userId).eq("buyer_hidden", 0); // 过滤买家隐藏的订单
        } else if ("seller".equals(role)) {
            queryWrapper.eq("seller_id", userId).eq("seller_hidden", 0); // 过滤卖家隐藏的订单
        } else {
            throw new IllegalArgumentException("未知角色参数");
        }

        queryWrapper.orderByDesc("create_time");
        List<Order> orderList = this.list(queryWrapper);
        if (orderList.isEmpty()) {
            return orderList;
        }

        List<Long> bookIds = orderList.stream().map(Order::getBookId).distinct().toList();
        Map<Long, Book> bookMap = bookService.listByIds(bookIds).stream()
                .collect(java.util.stream.Collectors.toMap(Book::getId, book -> book));

        // 补充书名和封面
        List<Order> resultList = new java.util.ArrayList<>();
        for (Order order : orderList) {
            Book book = bookMap.get(order.getBookId());
            if (book != null) {
                order.setBookTitle(book.getTitle());
                order.setCoverImage(book.getCoverImage());
            } else {
                order.setBookTitle("书籍信息已失效");
            }
            resultList.add(order);
        }
        return resultList;
    }

    @Override
    @Transactional
    public void hideOrder(Long id, Long currentUserId) {
        Order order = baseMapper.lockById(id);
        if (order == null) throw new IllegalArgumentException("订单不存在");

        if (order.getBuyerId().equals(currentUserId)) {
            order.setBuyerHidden(1);
        } else if (order.getSellerId().equals(currentUserId)) {
            order.setSellerHidden(1);
        } else {
            throw new IllegalArgumentException("无权操作该订单");
        }

        this.updateById(order);
    }

    @Override
    public OrderDetailDTO getOrderDetail(Long orderId, Long currentUserId) {
        Order order = this.getById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }

        // 只有买卖双方可查看订单详情
        if (!order.getBuyerId().equals(currentUserId) && !order.getSellerId().equals(currentUserId)) {
            throw new IllegalArgumentException("无权查看该订单详情");
        }

        // 复制订单基础字段和各阶段时间
        OrderDetailDTO detail = new OrderDetailDTO();
        BeanUtils.copyProperties(order, detail);
        detail.setRemainingMs(paymentService.remainingMs(order));

        // 检查订单是否有待处理申诉（type=2，status=0）
        long pendingCount = feedbackService.count(new QueryWrapper<SystemFeedback>()
                .eq("type", 2)
                .eq("target_id", order.getId())
                .eq("status", 0));

        detail.setHasPendingAppeal(pendingCount > 0);

        // 补充书籍和卖家类型
        Book book = bookService.getById(order.getBookId());
        if (book != null) {
            detail.setBookTitle(book.getTitle());
            detail.setCoverImage(book.getCoverImage());
            detail.setSellerType(book.getSellerType()); // 卖家类型决定是否展示物流评分
        } else {
            detail.setBookTitle("书籍信息已失效");
            detail.setSellerType("c2c");
        }

        // 补充买卖双方资料
        User buyer = userService.getById(order.getBuyerId());
        if (buyer != null) {
            detail.setBuyerNickname(buyer.getNickname());
            detail.setBuyerAvatar(buyer.getAvatar());
        }

        User seller = userService.getById(order.getSellerId());
        if (seller != null) {
            detail.setSellerNickname(seller.getNickname());
            detail.setSellerAvatar(seller.getAvatar());
        }

        detail.setSingleSidedReview(ReviewPolicy.singleSided(order, seller, book));

        // 按当前用户的交易角色判断是否已评价
        int evaluateRole = currentUserId.equals(order.getBuyerId()) ? 1 : 2;
        long reviewCount = orderReviewMapper.selectCount(new QueryWrapper<OrderReview>()
                .eq("order_id", order.getId())
                .eq("evaluate_role", evaluateRole));
        detail.setHasReviewed(reviewCount > 0);

        return detail;
    }

    @Override
    @Transactional
    public void deliverOrder(Long id, Map<String, String> params, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher) {
        Order order = baseMapper.lockById(id);
        if (order == null) throw new IllegalArgumentException("订单不存在");

        if (!order.getSellerId().equals(currentUserId)) throw new IllegalArgumentException("仅卖家可发货");
        // 必须是待发货 (0) 且 已支付 (1)
        if (order.getOrderStatus() != 0 || order.getPayStatus() != 1) {
            throw new IllegalArgumentException("订单尚未付款或当前状态无法发货");
        }

        if (order.getDeliveryMethod() != 0) throw new IllegalArgumentException("非快递订单无需发货操作");
        //  运费尚未议定时直接发货，视为卖家免收运费
        if (order.getFreightStatus() != null && order.getFreightStatus() == 1) {

            order.setFreightStatus(0);
            order.setFreightFee(java.math.BigDecimal.ZERO);
        }

        String trackingNumber = params.get("trackingNumber");
        if (trackingNumber == null || trackingNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("快递单号不能为空");
        }

        order.setTrackingNumber(trackingNumber);
        order.setOrderStatus((byte) 1);
        order.setSendTime(LocalDateTime.now());
        this.updateById(order);

        // 通知买家发货信息
        String title = bookService.getById(order.getBookId()).getTitle();
        saveAndPushSystemMsg(currentUserId, order.getBuyerId(),
                "【物流通知】您购买的《" + title + "》商家已发货，快递单号：" + trackingNumber, wsPusher);
    }

    @Override
    @Transactional
    public void receiveOrder(Long id, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher) {
        Order order = baseMapper.lockById(id);
        if (order == null) throw new IllegalArgumentException("订单不存在");

        if (!order.getBuyerId().equals(currentUserId)) throw new IllegalArgumentException("仅买家可确认收货");
        if (order.getOrderStatus() == 2 || order.getOrderStatus() == 3) throw new IllegalArgumentException("订单状态异常");
        if (order.getPayStatus() == null || order.getPayStatus() != 1) throw new IllegalArgumentException("订单尚未支付，不能确认收货");
        if (order.getDeliveryMethod() != null && order.getDeliveryMethod() == 0 && order.getOrderStatus() != 1) {
            throw new IllegalArgumentException("快递订单尚未发货，不能确认收货");
        }

        order.setOrderStatus((byte) 2);
        order.setFinishTime(LocalDateTime.now()); // 评价期限从订单完成时起算
        // 面交时发货和收货时间一致
        if (order.getDeliveryMethod() != null && order.getDeliveryMethod() == 1) {
            order.setSendTime(LocalDateTime.now());
        }

        this.updateById(order);

        // 向卖家发送收货通知
        Book book = bookService.getById(order.getBookId());
        String title = book != null ? book.getTitle() : "未知商品";
        saveAndPushSystemMsg(currentUserId, order.getSellerId(),
                "【收货通知】买家已确认收货，订单《" + title + "》交易完成。", wsPusher);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long id, Map<String, String> params, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher) {
        Order order = baseMapper.lockById(id);
        if (order == null) throw new IllegalArgumentException("订单不存在");

        if (!order.getBuyerId().equals(currentUserId) && !order.getSellerId().equals(currentUserId)) {
            throw new IllegalArgumentException("无权操作该订单");
        }
        if (order.getOrderStatus() == 2 || order.getOrderStatus() == 3) {
            throw new IllegalArgumentException("该订单不可取消");
        }

        if (baseMapper.paymentNo(id) != null || order.getPayStatus() != 0 || order.getOrderStatus() != 0) {
            throw new IllegalStateException("支付中或已付款的订单不可直接取消，请先核对支付状态");
        }

        String reason = (params != null && params.get("reason") != null)
                ? params.get("reason")
                : "用户自主申请取消交易";

        order.setOrderStatus((byte) 3);
        order.setCancelTime(java.time.LocalDateTime.now());
        // 0-买家取消, 1-卖家取消
        order.setCancelType(currentUserId.equals(order.getBuyerId()) ? 0 : 1);

        order.setCancelReason(reason);

        this.updateById(order);

        Book book = bookService.getById(order.getBookId());
        String title = "未知商品";
        if (book != null) {
            title = book.getTitle();
            // 仅实体书按下单件数回补库存
            if (isPhysicalBook(book)) {
                baseMapper.restoreStock(id);
            }
        }

        // 通知交易另一方取消原因
        Long targetId = currentUserId.equals(order.getBuyerId()) ? order.getSellerId() : order.getBuyerId();
        saveAndPushSystemMsg(currentUserId, targetId,
                "【交易关闭】订单《" + title + "》已取消，原因：" + reason + "。", wsPusher);
    }

    @Override
    public List<Order> getActiveChatOrders(Long targetUserId, Long currentUserId) {
        // 查询双方所有待处理和待收货订单，不区分买卖方向
        QueryWrapper<Order> qw = new QueryWrapper<>();
        qw.and(w -> w.eq("buyer_id", currentUserId).eq("seller_id", targetUserId)
                        .or()
                        .eq("buyer_id", targetUserId).eq("seller_id", currentUserId))
                .in("order_status", java.util.Arrays.asList(0, 1))
                .orderByDesc("create_time");

        List<Order> activeOrders = this.list(qw);
        if (activeOrders.isEmpty()) {
            return activeOrders;
        }

        List<Long> bookIds = activeOrders.stream().map(Order::getBookId).distinct().toList();
        Map<Long, Book> bookMap = bookService.listByIds(bookIds).stream()
                .collect(java.util.stream.Collectors.toMap(Book::getId, book -> book));

        // 补充聊天侧栏展示的书名和封面
        for(Order order : activeOrders) {
            Book book = bookMap.get(order.getBookId());
            if(book != null) {
                order.setBookTitle(book.getTitle());
                order.setCoverImage(book.getCoverImage());
            }
        }
        return activeOrders;
    }

    @Override
    public List<Map<String, Object>> getPendingReviewOrders(Long userId) {
        // 待评价订单须已完成，且当前用户参与交易但尚未评价
        QueryWrapper<Order> qw = new QueryWrapper<>();
        qw.eq("order_status", 2)
                .and(wrapper -> wrapper.eq("buyer_id", userId).or().eq("seller_id", userId))
                .notInSql("id", "SELECT order_id FROM order_review WHERE reviewer_id = " + userId)
                .orderByDesc("finish_time");

        List<Order> orderList = this.list(qw);
        if (orderList.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        java.util.Set<Long> userIds = new java.util.HashSet<>();
        java.util.List<Long> bookIds = new java.util.ArrayList<>();
        for (Order order : orderList) {
            userIds.add(order.getBuyerId());
            userIds.add(order.getSellerId());
            bookIds.add(order.getBookId());
        }
        Map<Long, User> userMap = userService.listByIds(userIds).stream()
                .collect(java.util.stream.Collectors.toMap(User::getId, user -> user));
        Map<Long, Book> bookMap = bookService.listByIds(bookIds).stream()
                .collect(java.util.stream.Collectors.toMap(Book::getId, book -> book, (left, right) -> left));

        // 补充书籍和交易双方资料
        List<Map<String, Object>> resultList = new java.util.ArrayList<>();
        for (Order order : orderList) {
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("id", order.getId());
            map.put("finishTime", order.getFinishTime());
            map.put("buyerId", order.getBuyerId()); // 供前端判断当前用户的交易角色
            map.put("sellerId", order.getSellerId());
            // 买家资料
            User buyer = userMap.get(order.getBuyerId());
            if (buyer != null) {
                map.put("buyerNickname", buyer.getNickname());
                map.put("buyerAvatar", buyer.getAvatar());
            }
            // 卖家资料
            User seller = userMap.get(order.getSellerId());
            if (seller != null) {
                map.put("sellerNickname", seller.getNickname());
                map.put("sellerAvatar", seller.getAvatar());
            }
            // 书籍信息
            Book book = bookMap.get(order.getBookId());
            map.put("singleSidedReview", ReviewPolicy.singleSided(order, seller, book));
            if (book != null) {
                map.put("bookTitle", book.getTitle());
                map.put("coverImage", book.getCoverImage());
                map.put("sellerType", book.getSellerType());
            }
            resultList.add(map);
        }

        return resultList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void payFreight(Map<String, Object> params, Long buyerId, BiConsumer<Long, ChatMessage> wsPusher) {
        gateway.requireMock();
        Long orderId = Long.valueOf(params.get("orderId").toString());
        Long extMsgId = Long.valueOf(params.get("extMsgId").toString());

        Order order = baseMapper.lockById(orderId);
        if (order == null || !order.getBuyerId().equals(buyerId)) {
            throw new IllegalArgumentException("订单异常或无权操作");
        }
        if (order.getPayStatus() == null || order.getPayStatus() != 1) {
            throw new IllegalArgumentException("订单尚未支付，无法补交运费");
        }

        // 模拟补交仅适用于已付款、待发货且未绑定沙箱支付单的快递订单
        // 原订单包邮或已付固定运费时，也可凭有效卡片补交
        if (order.getOrderStatus() != 0 || order.getDeliveryMethod() != 0 || baseMapper.paymentNo(orderId) != null) {
            throw new IllegalArgumentException("订单已发货或已取消，无法继续补充运费");
        }

        ChatMessage msg = baseMapper.lockCard(extMsgId);
        if (msg == null || msg.getMsgType() != 3) {
            throw new IllegalArgumentException("运费卡数据异常");
        }
        if (!order.getSellerId().equals(msg.getFromUserId()) || !buyerId.equals(msg.getToUserId())) {
            throw new IllegalArgumentException("运费卡与当前买卖双方不匹配");
        }

        try {
            com.fasterxml.jackson.databind.JsonNode extData = objectMapper.readTree(msg.getExtData());
            int status = extData.get("status").asInt();
            long expireTime = extData.get("expireTime").asLong();
            java.math.BigDecimal customFreight = new java.math.BigDecimal(extData.get("freightFee").asText());
            if (!extData.hasNonNull("orderId") || extData.get("orderId").asLong() != order.getId()) {
                throw new IllegalArgumentException("运费卡与当前订单不匹配");
            }
            if (customFreight.signum() <= 0 || customFreight.scale() > 2) {
                throw new IllegalArgumentException("运费金额异常");
            }

            if (status == 0 && System.currentTimeMillis() <= expireTime) {
                // 只累加本次卡片金额，保留已收运费
                java.math.BigDecimal currentFreight = order.getFreightFee() != null ? order.getFreightFee() : java.math.BigDecimal.ZERO;
                order.setFreightFee(currentFreight.add(customFreight));
                order.setTotalAmount(order.getTotalAmount().add(customFreight));

                // 补交后将运费状态设为已结清（0）
                order.setFreightStatus(0);
                this.updateById(order);

                // 在同一事务中核销卡片，避免重复补交
                ((com.fasterxml.jackson.databind.node.ObjectNode) extData).put("status", 1);
                msg.setExtData(objectMapper.writeValueAsString(extData));
                if (!chatMessageService.updateById(msg)) throw new IllegalStateException("卡片核销失败");

                // 通知双方同步卡片状态
                if (wsPusher != null) {
                    wsPusher.accept(msg.getFromUserId(), msg);
                    wsPusher.accept(buyerId, msg);
                }
            } else {
                throw new IllegalArgumentException("该运费补充请求已失效或被撤销");
            }
        } catch (com.fasterxml.jackson.core.JsonProcessingException | NumberFormatException e) {
            throw new IllegalArgumentException("运费卡格式有误，请卖家重新发送");
        }
    }

    @Override
    public List<Map<String, Object>> getEbookLibrary(Long userId) {
        // 仅查询当前买家已付款且未取消的订单
        QueryWrapper<Order> qw = new QueryWrapper<>();
        qw.eq("buyer_id", userId)
                .eq("pay_status", 1)
                .ne("order_status", 3)
                .orderByDesc("pay_time");
        List<Order> myOrders = this.list(qw);
        if (myOrders.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        List<Long> bookIds = myOrders.stream().map(Order::getBookId).distinct().toList();
        Map<Long, Book> bookMap = bookService.listByIds(bookIds).stream()
                .collect(java.util.stream.Collectors.toMap(Book::getId, book -> book));
        java.util.Set<Long> sellerIds = bookMap.values().stream()
                .map(Book::getUserId)
                .collect(java.util.stream.Collectors.toSet());
        Map<Long, User> sellerMap = sellerIds.isEmpty()
                ? new java.util.HashMap<>()
                : userService.listByIds(sellerIds).stream()
                .collect(java.util.stream.Collectors.toMap(User::getId, user -> user));

        // 书库只返回书目信息，下载时由文件接口单独校验订单。
        List<Map<String, Object>> libraryList = new java.util.ArrayList<>();
        for (Order order : myOrders) {
            Book book = bookMap.get(order.getBookId());

            if (book != null && book.getIsElectronic() != null && book.getIsElectronic() == 1) {
                Map<String, Object> map = new java.util.HashMap<>();
                map.put("orderId", order.getId());
                map.put("bookId", book.getId());
                map.put("payTime", order.getPayTime());
                map.put("bookTitle", book.getTitle());
                map.put("author", book.getAuthor());
                map.put("coverImage", book.getCoverImage());

                User seller = sellerMap.get(book.getUserId());
                if (seller != null) {
                    map.put("sellerNickname", seller.getNickname());
                }

                libraryList.add(map);
            }
        }

        return libraryList;
    }
}
