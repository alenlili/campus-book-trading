package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.system.entity.ChatMessage;
import com.campus.system.entity.dto.ConversationDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    @Select("SELECT " +
            "  t.contact_id AS contactId, " +
            "  u.nickname AS contactName, " +
            "  u.avatar AS contactAvatar, " +
            "  m.content AS latestMessage, " +
            "  m.msg_type AS msgType, " +
            "  t.last_time AS lastTime, " +
            "  t.unread_count AS unreadCount " +
            "FROM ( " +
            "  SELECT " +
            "    IF(from_user_id = #{userId}, to_user_id, from_user_id) AS contact_id, " +
            "    MAX(id) AS max_msg_id, " +
            "    MAX(create_time) AS last_time, " +
            "    SUM(IF(to_user_id = #{userId} AND is_read = 0, 1, 0)) AS unread_count " +
            "  FROM chat_message " +
            // 6 及以上为社区通知，不参与私信会话排序和未读统计。
            "  WHERE (from_user_id = #{userId} OR to_user_id = #{userId}) AND msg_type < 6 " +
            "  GROUP BY IF(from_user_id = #{userId}, to_user_id, from_user_id) " +
            ") t " +
            "LEFT JOIN chat_message m ON t.max_msg_id = m.id " +
            "LEFT JOIN user u ON t.contact_id = u.id " +
            "ORDER BY t.last_time DESC")
    List<ConversationDTO> getConversations(@Param("userId") Long userId);
}
