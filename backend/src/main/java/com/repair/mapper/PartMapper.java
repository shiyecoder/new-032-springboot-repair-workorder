package com.repair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.entity.Part;
import org.apache.ibatis.annotations.Mapper;

/**
 * Part · 数据访问
 */
@Mapper
public interface PartMapper extends BaseMapper<Part> {
}
