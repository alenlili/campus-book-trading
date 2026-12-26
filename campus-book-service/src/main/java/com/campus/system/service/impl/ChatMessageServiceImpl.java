package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.dto.ConversationDTO;
import com.campus.system.mapper.ChatMessageMapper;
import com.campus.system.mapper.OrderMapper;
import com.campus.system.service.IChatMessageService;
import com.campus.system.service.IUserRelationService;
import com.campus.system.service.IUserService;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;

@Service
public class ChatMessageServiceImpl extends ServiceImpl<ChatMessageMapper, ChatMessage> implements IChatMessageService {
    @Autowired
    private IUserService userService;
    @Autowired
    private ChatPayload payload;
    @Autowired
    private com.fasterxml.jackson.databind.ObjectMapper json;

    @Autowired
    private IUserRelationService relationService;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private ChatMessageMapper chatMessageMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChatMessage sendMessage(ChatMessage message, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher) {
        // 封禁账号不能发送消息
        com.campus.system.entity.User currentUser = userService.getById(currentUserId);
        if (currentUser != null && currentUser.getStatus() != null && currentUser.getStatus() == 1) {
            throw new SecurityException("您的账号已被封禁，无法发送消息");
        }

        message.setId(null);
        if (message.getContent() == null || message.getContent().isBlank() || message.getContent().length() > 2000) {
            throw new IllegalArgumentException("消息内容须为 1 至 2000 字");
        }
        Long targetUserId = message.getToUserId();
        if (targetUserId == null || targetUserId < 0 || targetUserId.equals(currentUserId)
                || (targetUserId != 0 && userService.getById(targetUserId) == null)) {
            throw new IllegalArgumentException("请选择有效的接收方");
        }

        // 双方任一方已拉黑时，私信和点赞通知均不发送
        List<Long> blackIds = relationService.getMutualBlacklistIds(currentUserId);
        if (blackIds.contains(targetUserId)) {
            throw new SecurityException("由于一方隐私设置，无法与该用户进行互动");
        }

        // 私信（msgType小于6）受防骚扰规则限制，互动通知不受此限制
        if (targetUserId != 0L && currentUserId != 0L && (message.getMsgType() == null || message.getMsgType() < 6)) {
            long activeOrderCount = orderMapper.selectCount(new QueryWrapper<com.campus.system.entity.Order>()
                    .and(w -> w.eq("buyer_id", currentUserId).eq("seller_id", targetUserId)
                            .or()
                            .eq("buyer_id", targetUserId).eq("seller_id", currentUserId))
                    .in("order_status", Arrays.asList(0, 1)));

            if (activeOrderCount == 0) {
                long replyCount = this.count(new QueryWrapper<ChatMessage>()
                        .eq("from_user_id", targetUserId)
                        .eq("to_user_id", currentUserId));

                if (replyCount == 0) {
                    long sentCount = this.count(new QueryWrapper<ChatMessage>()
                            .eq("from_user_id", currentUserId)
                            .eq("to_user_id", targetUserId));

                    if (sentCount >= 3) {
                        throw new SecurityException("对方回复前，最多只能发送3条消息哦");
                    }
                }
            }
        }

        message.setFromUserId(currentUserId);
        message.setCreateTime(LocalDateTime.now());
        message.setIsRead((byte) 0);
        payload.prepare(message, currentUserId);

        // 保存消息
        this.save(message);

        if (wsPusher != null) {
            wsPusher.accept(targetUserId, message);
        }

        return message;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<ChatMessage> getHistory(Long targetUserId, Long currentUserId) {
        QueryWrapper<ChatMessage> query = new QueryWrapper<>();
        query.lt("msg_type", 6).and(pair -> pair
                .and(out -> out.eq("from_user_id", currentUserId).eq("to_user_id", targetUserId))
                .or(in -> in.eq("from_user_id", targetUserId).eq("to_user_id", currentUserId)))
                .orderByAsc("create_time", "id");
        List<ChatMessage> list = this.list(query);

        // 查询后新到的消息可能还没在页面显示，只回写本次实际读到的未读记录。
        List<Long> ids = list.stream().filter(msg -> currentUserId.equals(msg.getToUserId()) && Byte.valueOf((byte) 0).equals(msg.getIsRead()))
                .map(ChatMessage::getId).toList();
        if (!ids.isEmpty()) markRead(ids, currentUserId);
        return list;
    }

    @Override
    public void markRead(Long messageId, Long currentUserId) {
        markRead(List.of(messageId), currentUserId);
    }

    private void markRead(List<Long> ids, Long currentUserId) {
        ChatMessage receipt = new ChatMessage();
        receipt.setToUserId(currentUserId);
        receipt.setIsRead((byte) 1);
        for (int start = 0; start < ids.size(); start += 500) {
            this.update(receipt, new QueryWrapper<ChatMessage>()
                    .eq("to_user_id", currentUserId).eq("is_read", 0).lt("msg_type", 6)
                    .in("id", ids.subList(start, Math.min(start + 500, ids.size()))));
        }
    }

    @Override
    public List<ConversationDTO> getConversations(Long currentUserId) {
        // 通过自定义查询获取会话列表
        return chatMessageMapper.getConversations(currentUserId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChatMessage updateMessageExt(ChatMessage msg, Long currentUserId, BiConsumer<Long, ChatMessage> wsPusher) {
        // 封禁用户拦截
        com.campus.system.entity.User currentUser = userService.getById(currentUserId);
        if (currentUser != null && currentUser.getStatus() != null && currentUser.getStatus() == 1) {
            throw new SecurityException("您的账号已被封禁，无法操作卡片");
        }

        ChatMessage oldMsg = orderMapper.lockCard(msg.getId());
        // 只有发卡人可撤销未核销的卡片。
        if (oldMsg == null || !oldMsg.getFromUserId().equals(currentUserId)) {
            throw new SecurityException("无权操作此消息");
        }

        // 仅更新扩展数据ext_data
        // 客户端只能撤销未使用的报价，不能改写金额、收款方或已核销状态。
        if (oldMsg.getMsgType() != 2 && oldMsg.getMsgType() != 3) throw new IllegalArgumentException("不支持此操作");
        try {
            var data = (com.fasterxml.jackson.databind.node.ObjectNode) json.readTree(oldMsg.getExtData());
            if (data.path("status").asInt(-1) != 0 || json.readTree(msg.getExtData()).path("status").asInt(-1) != 2) {
                throw new IllegalArgumentException("仅可撤销未使用的卡片");
            }
            data.put("status",2);
            oldMsg.setExtData(json.writeValueAsString(data));
        } catch (com.fasterxml.jackson.core.JsonProcessingException | ClassCastException e) {
            throw new IllegalArgumentException("卡片数据无效");
        }
        this.updateById(oldMsg);

        // 通知对方同步更新卡片状态
        if (wsPusher != null) {
            wsPusher.accept(oldMsg.getToUserId(), oldMsg);
        }

        return oldMsg;
    }

    @Override
    public Integer getMyStatus(Long currentUserId) {
        com.campus.system.entity.User currentUser = userService.getById(currentUserId);
        if (currentUser != null) {
            // 返回具体的 status 数字（0正常，1封禁）
            return currentUser.getStatus();
        }
        return 0;
    }

    @Override
    public List<ChatMessage> getCommunityNotices(Long currentUserId, Integer type) {
        QueryWrapper<ChatMessage> qw = new QueryWrapper<>();
        qw.eq("to_user_id", currentUserId).orderByDesc("create_time");

        if (type != null) {
            if (type < 6 || type > 8) throw new IllegalArgumentException("互动消息类型不正确");
            qw.eq("msg_type", type);
        } else {
            qw.in("msg_type", Arrays.asList(6, 7, 8));
        }
        return this.list(qw);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCommunityNotice(Long msgId, Long currentUserId) {
        ChatMessage msg = this.getById(msgId);
        // 只能删除本人收到的互动通知
        if (msg != null && msg.getToUserId().equals(currentUserId) && msg.getMsgType() >= 6) {
            this.removeById(msgId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearCommunityNotices(Long currentUserId, Integer type) {
        QueryWrapper<ChatMessage> qw = new QueryWrapper<>();
        qw.eq("to_user_id", currentUserId);

        // 指定消息类型时只删除对应通知，例如7表示点赞
        if (type != null) {
            if (type < 6 || type > 8) throw new IllegalArgumentException("互动消息类型不正确");
            qw.eq("msg_type", type);
        } else {
            qw.in("msg_type", Arrays.asList(6, 7, 8));
        }
        this.remove(qw);
    }
}
