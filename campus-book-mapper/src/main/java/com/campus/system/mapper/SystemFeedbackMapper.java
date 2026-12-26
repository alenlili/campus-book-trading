package com.campus.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.system.entity.SystemFeedback;
import org.apache.ibatis.annotations.Mapper;

/**
 * 全能反馈与审核 Mapper 接口
 */
@Mapper
public interface SystemFeedbackMapper extends BaseMapper<SystemFeedback> {
    // 继承 BaseMapper 后已具备标准分页与 CRUD 能力
}