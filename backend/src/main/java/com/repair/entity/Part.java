package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 备件库：库存与安全库存，低库存提醒看 stock <= safety_stock
 * 表：part
 */
@Data
@TableName("part")
public class Part {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 备件名 */
    private String name;

    /** 型号 */
    private String model;

    /** 单位 */
    private String unit;

    /** 售价 */
    private BigDecimal price;

    /** 库存 */
    private Integer stock;

    /** 安全库存 */
    private Integer safetyStock;

    /** 适配设备类型 */
    private String applianceType;

    /** 备件图片 */
    private String image;

    /** 库位 */
    private String location;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除标记 */
    @TableLogic
    private Integer deleted;
}
