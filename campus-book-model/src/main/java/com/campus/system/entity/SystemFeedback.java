package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 反馈、申请和内容举报
 */
@Data
@TableName("system_feedback")
public class SystemFeedback {

    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 提交者ID
     */
    private Long userId;

    /**
     * 类型: 0-建议, 1-商家申请, 2-订单申诉, 3-留言举报, 4-评价举报, 5-动态举报
     */
    private Integer type;

    /**
     * 申诉或举报对应的订单、留言、评价或动态编号
     */
    private Long targetId;

    /**
     * 描述内容
     */
    private String content;

    /**
     * 证明材料/截图(逗号分隔的URL)
     */
    private String images;

    /**
     * 状态: 0-待处理, 1-已通过/已解决, 2-已驳回
     */
    private Integer status;

    /**
     * 管理员回复
     */
    private String adminReply;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    // 虚拟字段：用于存储被举报的原文内容
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String targetContent;

    // 虚拟字段：用于存储被举报的原文图片
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String targetImages;

    // 专门用于装载被举报的完整评价对象，供前端弹窗复用
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private com.campus.system.entity.OrderReview targetReview;

    /**
     * 关联的违规留言实体 (仅用于前端数据溯源展示，不映射数据库列)
     */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private com.campus.system.entity.Comment targetComment;

}
