package com.campus.system.service.cache;

import lombok.Data;

@Data
public class CachedUserAuth {
    private Long userId;
    private Integer userType;
    private Integer status;
}
