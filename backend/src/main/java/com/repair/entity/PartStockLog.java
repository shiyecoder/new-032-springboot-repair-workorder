package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 备件出入库流水：入库、出库、盘点调整三条来源，便于仓库对账（需求文档 3.3 库存管理）
 * 表：part_stock_log
 */
@Data
@TableName("part_stock_log")
public class PartStockLog {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 备件 */
    private Long partId;

    /** 1 入库 2 领用出库 3 盘点调整 */
    private Integer type;

    /** 变动数量，正数增加负数减少 */
    private Integer quantity;

    /** 变动前库存 */
    private Integer beforeStock;

    /** 变动后库存 */
    private Integer afterStock;

    /** 操作人 */
    private Long operatorId;

    /** 关联工单（领用出库时记） */
    private Long orderId;

    /** 备注 */
    private String remark;

    /** 发生时间 */
    private LocalDateTime createTime;
}
