package com.campus.system.service.impl.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.dto.ConversationDTO;
import com.campus.system.mapper.ChatMessageMapper;
import com.campus.system.service.admin.IAdminChatService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * 人工客服会话
 */
@Service
public class AdminChatServiceImpl implements IAdminChatService {
    @Autowired
    private ChatMessageMapper chatMessageMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ChatMessage replyUser(Long adminId, Long toUserId, String content, BiConsumer<Long, ChatMessage> wsPusher) {
        if (content == null || content.isBlank() || content.length() > 2000) {
            throw new IllegalArgumentException("消息内容须为 1 至 2000 字");
        }
        ChatMessage msg = new ChatMessage();
        // 以系统账号（0）发送消息
        msg.setFromUserId(0L);
        msg.setToUserId(toUserId);
        msg.setContent(content);
        msg.setMsgType(0); // 普通对话
        msg.setCreateTime(LocalDateTime.now());
        msg.setIsRead((byte) 0);

        // 在ext_data中记录实际操作的管理员ID，便于审计
        try {
            msg.setExtData(objectMapper.writeValueAsString(Map.of("adminId", adminId)));
        } catch (Exception e) {}

        chatMessageMapper.insert(msg);

        // 通过回调推送给用户
        if (wsPusher != null) {
            wsPusher.accept(toUserId, msg);
        }

        return msg;
    }

    @Override
    public List<Map<String, Object>> getSessions() {
        // 查询与系统账号有消息往来的用户
        List<ConversationDTO> list = chatMessageMapper.getConversations(0L);
        List<Map<String, Object>> result = new ArrayList<>();

        for (ConversationDTO dto : list) {
            Long userId = dto.getContactId();
            if (userId == 0L) continue;

            // 查找最近一次人工客服请求
            ChatMessage lastRequest = chatMessageMapper.selectOne(new QueryWrapper<ChatMessage>()
                    .eq("from_user_id", userId).eq("to_user_id", 0L)
                    .like("content", "【请求人工客服介入】")
                    .orderByDesc("create_time").last("limit 1"));

            // 仅收到系统通知、未请求人工客服的用户不进入会话列表
            if (lastRequest == null) continue;

            // 查找最近一次结束服务的时间
            ChatMessage lastEnd = chatMessageMapper.selectOne(new QueryWrapper<ChatMessage>()
                    .eq("from_user_id", 0L).eq("to_user_id", userId)
                    .like("content", "本次人工服务已结束")
                    .orderByDesc("create_time").last("limit 1"));

            int status = 2; // 默认：已结束

            // 未结束过服务，或最近一次请求晚于结束时间，视为会话开启
            if (lastEnd == null || lastRequest.getId() > lastEnd.getId()) {
                // 仅统计本轮请求后的客服回复（msg_type=0）
                ChatMessage lastAdminReply = chatMessageMapper.selectOne(new QueryWrapper<ChatMessage>()
                        .eq("from_user_id", 0L).eq("to_user_id", userId).eq("msg_type", 0)
                        .gt("id", lastRequest.getId())
                        .orderByDesc("create_time").last("limit 1"));

                if (lastAdminReply == null) {
                    status = 0; // 尚未回复，等待接入
                } else {
                    status = 1; // 已回复，服务中
                }
            }

            Map<String, Object> map = new HashMap<>();
            map.put("contactId", userId);
            map.put("status", status);
            // 补充用户头像和最后一条消息
            result.add(map);
        }

        // 依次展示待接入（0）、服务中（1）、已结束（2）
        result.sort((a, b) -> Integer.compare((Integer) a.get("status"), (Integer) b.get("status")));

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<ChatMessage> getServiceHistory(Long userId) {
        QueryWrapper<ChatMessage> qw = new QueryWrapper<>();
        qw.and(w -> w.eq("from_user_id", 0L).eq("to_user_id", userId)
                        .or()
                        .eq("from_user_id", userId).eq("to_user_id", 0L))
                .orderByAsc("create_time");

        List<ChatMessage> list = chatMessageMapper.selectList(qw);

        // 打开会话后，将用户发给系统账号的消息标为已读
        ChatMessage updateObj = new ChatMessage();
        updateObj.setIsRead((byte) 1);
        QueryWrapper<ChatMessage> updateQw = new QueryWrapper<>();
        updateQw.eq("from_user_id", userId)
                .eq("to_user_id", 0L)
                .eq("is_read", 0);
        chatMessageMapper.update(updateObj, updateQw);

        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void endService(Long toUserId, BiConsumer<Long, ChatMessage> wsPusher) {
        ChatMessage msg = new ChatMessage();
        msg.setFromUserId(0L);
        msg.setToUserId(toUserId);
        msg.setMsgType(1); // 以系统卡片的形式下发
        msg.setContent("本次人工服务已结束。感谢您的咨询，如果还有其他问题，欢迎随时联系我。");
        msg.setCreateTime(LocalDateTime.now());
        msg.setIsRead((byte) 0);

        chatMessageMapper.insert(msg);

        if (wsPusher != null) {
            wsPusher.accept(toUserId, msg);
        }
    }
}
