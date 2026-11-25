package com.repair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表 · 数据访问
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
