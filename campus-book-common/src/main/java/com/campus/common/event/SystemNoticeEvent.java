package com.campus.common.event;

import org.springframework.context.ApplicationEvent;
import lombok.Getter;

@Getter
public class SystemNoticeEvent extends ApplicationEvent {
    private final Long toUserId;    // 接收者
    private final String content;   // 富文本/拼接好的通知文案
    private final String extData;   // JSON格式的扩展数据 (用于前端点击跳转)
    private final Integer msgType;

    // 未指定消息类型时按系统通知处理。
    public SystemNoticeEvent(Object source, Long toUserId, String content, String extData) {
        super(source);
        this.toUserId = toUserId;
        this.content = content;
        this.extData = extData;
        this.msgType = 1;
    }

    // 新构造器，支持自定义 msgType (用于传入 6)
    public SystemNoticeEvent(Object source, Long toUserId, String content, String extData, Integer msgType) {
        super(source);
        this.toUserId = toUserId;
        this.content = content;
        this.extData = extData;
        this.msgType = msgType;
    }
}
