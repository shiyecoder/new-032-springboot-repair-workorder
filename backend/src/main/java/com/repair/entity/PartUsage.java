package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 备件领用：工单与库存的联动记录，领用时同步扣减 part.stock
 * 表：part_usage
 */
@Data
@TableName("part_usage")
public class PartUsage {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 工单 */
    private Long orderId;

    /** 备件 */
    private Long partId;

    /** 数量 */
    private Integer quantity;

    /** 领用人（technician.id） */
    private Long technicianId;

    /** 领用时间 */
    private LocalDateTime useTime;

    /** 领用单价快照，防止备件调价影响历史成本 */
    private BigDecimal unitPrice;
}
