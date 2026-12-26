package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CircleEntry {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String school;
    private String campus;
    private Long userId;
    private Long parentId;
    private String category;
    private String title;
    private String content;
    private Boolean pinned;
    private Integer hidden;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @TableField(exist = false)
    private String nickname;
    @TableField(exist = false)
    private Integer replyCount;
    @TableField(exist = false)
    private String reasons;
}
