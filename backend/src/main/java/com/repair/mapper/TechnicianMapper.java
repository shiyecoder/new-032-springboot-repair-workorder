package com.repair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.entity.Technician;
import org.apache.ibatis.annotations.Mapper;

/**
 * Technician · 数据访问
 */
@Mapper
public interface TechnicianMapper extends BaseMapper<Technician> {
}
