package com.repair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.entity.Quote;
import org.apache.ibatis.annotations.Mapper;

/**
 * Quote · 数据访问
 */
@Mapper
public interface QuoteMapper extends BaseMapper<Quote> {
}
