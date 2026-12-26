package com.campus.system.service.impl;

import com.campus.system.entity.ChatMessage;
import com.campus.system.mapper.BookMapper;
import com.campus.system.mapper.OrderMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.time.Duration;

@Component
@RequiredArgsConstructor
class ChatPayload {
    private final ObjectMapper json;
    private final BookMapper books;
    private final OrderMapper orders;

    void prepare(ChatMessage message, Long sender) {
        int type = message.getMsgType() == null ? 0 : message.getMsgType();
        message.setMsgType(type);
        if (type == 0) {
            message.setExtData(null);
            return;
        }
        if (message.getExtData() == null || message.getExtData().length() > 8192) {
            throw new IllegalArgumentException("请检查消息附件或卡片");
        }
        try {
            var input = json.readTree(message.getExtData());
            if (input == null || !input.isObject()) throw new IllegalArgumentException("消息格式有误");
            ObjectNode data = json.createObjectNode();
            switch (type) {
                case 2 -> offer(data, input, sender);
                case 3 -> freight(data, input, sender, message.getToUserId());
                case 4, 5 -> attachment(data, input, sender, type);
                default -> throw new IllegalArgumentException("该消息类型仅限系统发送");
            }
            if (type == 2 || type == 3) {
                // 计时和核销状态由服务器产生，双方看到同一份有效期。
                long now = System.currentTimeMillis();
                data.put("createTime", now);
                data.put("expireTime", now + Duration.ofMinutes(5).toMillis());
                data.put("status", 0);
            }
            message.setExtData(json.writeValueAsString(data));
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("消息格式有误");
        }
    }

    private void offer(ObjectNode data, JsonNode input, Long sender) {
        var book = books.selectById(input.path("bookId").asLong());
        if (book == null || !sender.equals(book.getUserId()) || !Byte.valueOf((byte) 1).equals(book.getStatus())
                || Integer.valueOf(1).equals(book.getIsDeleted())) {
            throw new IllegalArgumentException("只能为自己在售的商品发出报价");
        }
        data.put("bookId", book.getId());
        data.put("bookTitle", book.getTitle());
        data.put("coverImage", book.getCoverImage());
        data.put("originalPrice", book.getPrice());
        data.put("customPrice", amount(input.path("customPrice")));
    }

    private void freight(ObjectNode data, JsonNode input, Long sender, Long buyer) {
        var order = orders.selectById(input.path("orderId").asLong());
        if (order == null || !sender.equals(order.getSellerId()) || !buyer.equals(order.getBuyerId())
                || order.getPayStatus() != 1 || order.getDeliveryMethod() != 0 || order.getOrderStatus() != 0) {
            throw new IllegalArgumentException("请选择双方已付款且待发货的快递订单");
        }
        if (orders.paymentNo(order.getId()) != null) throw new IllegalArgumentException("该订单不支持补交运费");
        var book = books.selectById(order.getBookId());
        data.put("orderId", order.getId());
        data.put("orderSn", order.getOrderSn());
        data.put("bookTitle", book == null ? "已下架商品" : book.getTitle());
        data.put("freightFee", amount(input.path("freightFee")));
    }

    private BigDecimal amount(JsonNode node) {
        String raw = node.asText();
        if (!raw.matches("[0-9]{1,8}(\\.[0-9]{1,2})?") || new BigDecimal(raw).signum() <= 0) {
            throw new IllegalArgumentException("请填写大于 0 的金额，最多保留两位小数");
        }
        return new BigDecimal(raw);
    }

    private void attachment(ObjectNode data, JsonNode input, Long sender, int type) {
        String url = input.path("url").asText();
        String ext = type == 4 ? "jpg|jpeg|png|gif|webp" : "pdf|docx?|xlsx?|pptx?|txt|zip";
        if (!url.matches("/upload/message/" + sender + "-[a-f0-9]{32}\\.(" + ext + ")")) {
            throw new IllegalArgumentException("请选择自己上传的聊天附件");
        }
        String fileName = input.path("fileName").asText("");
        if (fileName.length() > 255) throw new IllegalArgumentException("附件名称过长");
        data.put("url", url);
        data.put("fileName", fileName);
    }
}
