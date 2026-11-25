package com.repair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.entity.SysFile;
import org.apache.ibatis.annotations.Mapper;

/**
 * 统一上传记录表 · 数据访问
 */
@Mapper
public interface SysFileMapper extends BaseMapper<SysFile> {
}
