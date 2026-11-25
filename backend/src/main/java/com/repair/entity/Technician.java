package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 维修师傅档案：技能与区域是智能派单的匹配依据（需求文档 3.1）
 * 表：technician
 */
@Data
@TableName("technician")
public class Technician {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联登录账号（sys_user.id，role_code=TECHNICIAN） */
    private Long userId;

    /** 姓名 */
    private String name;

    /** 电话 */
    private String phone;

    /** 擅长设备类型，逗号分隔，如「空调,冰箱」 */
    private String skills;

    /** 服务区域，逗号分隔，如「城东,高新」 */
    private String serviceArea;

    /** 是否在岗 1 在岗 0 休假 */
    private Integer onDuty;

    /** 评分（客户回访累计） */
    private BigDecimal rating;

    /** 累计完成单量 */
    private Integer finishCount;

    /** 入职时间 */
    private LocalDateTime entryTime;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除标记 */
    @TableLogic
    private Integer deleted;
}
