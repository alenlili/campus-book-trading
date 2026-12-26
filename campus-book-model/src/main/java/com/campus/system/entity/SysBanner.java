package com.campus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_banner")
public class SysBanner {

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 关联的目标书籍ID，用于点击轮播图后跳转
     */
    private Long bookId;

    /**
     * 自定义图片URL，若为空则前端默认渲染关联书籍的封面
     */
    private String customImage;

    /**
     * 排序权重，数值越大越靠前
     */
    private Integer sortOrder;

    private LocalDateTime createTime;
}
