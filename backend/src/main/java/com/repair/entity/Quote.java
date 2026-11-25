package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 维修报价：客户确认后才可施工与领用备件（需求文档 3.4 规则 1）
 * 表：quote
 */
@Data
@TableName("quote")
public class Quote {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 工单 */
    private Long orderId;

    /** 人工费（标准价目表合计 + 上门费） */
    private BigDecimal laborFee;

    /** 备件费 */
    private BigDecimal partsFee;

    /** 合计 = 人工费 + 备件费 */
    private BigDecimal total;

    /** 上门费，返修单为 0 */
    private BigDecimal visitFee;

    /** 0 待确认 1 已确认 2 已拒绝 */
    private Integer confirmStatus;

    /** 报价说明（检测结论、更换建议） */
    private String remark;

    /** 报价师傅 */
    private Long technicianId;

    /** 客户确认时间 */
    private LocalDateTime confirmTime;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除标记 */
    @TableLogic
    private Integer deleted;
}
