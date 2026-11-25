package com.repair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志表 · 数据访问
 */
@Mapper
public interface SysOperationLogMapper extends BaseMapper<SysOperationLog> {
}
