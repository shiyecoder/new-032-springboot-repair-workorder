package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 标准价目表：师傅现场检测后按项勾选，自动合计人工费（需求文档 3.2 检测报价）
 * 表：price_item
 */
@Data
@TableName("price_item")
public class PriceItem {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 项目名称，如「空调加氟」 */
    private String name;

    /** 适配设备类型 */
    private String applianceType;

    /** 标准价 */
    private BigDecimal price;

    /** 计价单位 */
    private String unit;

    /** 1 启用 0 停用 */
    private Integer enabled;

    /** 说明 */
    private String remark;
}
