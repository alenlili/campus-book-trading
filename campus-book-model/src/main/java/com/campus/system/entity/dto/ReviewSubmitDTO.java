package com.campus.system.entity.dto;

import lombok.Data;

@Data
public class ReviewSubmitDTO {
    private Long orderId;
    private java.math.BigDecimal score; // 综合星级 (1.0 - 5.0)
    private java.math.BigDecimal logisticsScore; // 物流星级 (选填)
    private String content;
    private String images; // 逗号拼接的图片链接

}
