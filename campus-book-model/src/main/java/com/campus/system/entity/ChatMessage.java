package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@TableName("chat_message")
public class ChatMessage implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 发送者ID
     */
    @TableField("from_user_id")
    private Long fromUserId;

    /**
     * 接收者ID
     */
    @TableField("to_user_id")
    private Long toUserId;

    /**
     * 消息内容
     */
    @TableField("content")
    private String content;

    /**
     * 是否已读: 0-未读, 1-已读
     */
    @TableField("is_read")
    private Byte isRead;

    @TableField("create_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @TableField("msg_type")
    private Integer msgType;

    // 消息类型决定扩展字段的结构。报价和运费卡核销时只更新其中的状态。
    @TableField("ext_data")
    private String extData;

}
