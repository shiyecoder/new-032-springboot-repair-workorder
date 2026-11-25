package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志表：AOP 统一记录后台写操作，便于审计与问题追溯
 * 表：sys_operation_log
 */
@Data
@TableName("sys_operation_log")
public class SysOperationLog {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 操作人 */
    private Long operatorId;

    /** 模块名 */
    private String module;

    /** 操作描述 */
    private String action;

    /** 请求地址 */
    private String requestUri;

    /** 请求方法 */
    private String requestMethod;

    /** 入参快照（脱敏） */
    private String params;

    /** 客户端 IP */
    private String ip;

    /** 耗时毫秒 */
    private Integer costMs;

    /** 发生时间 */
    private LocalDateTime createTime;

    // ---------- 非数据库字段 ----------
    @TableField(exist = false)
    /** 操作人姓名 */
    private String operatorName;
}
