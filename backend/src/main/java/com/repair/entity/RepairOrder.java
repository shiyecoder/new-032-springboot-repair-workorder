package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 维修工单（全流程主单）
 * 表：repair_order
 *
 * 状态机（需求文档 4.4 status 注释）：
 *   0 待派 → 1 已派 → 2 已上门 → 3 已报价 → 4 维修中 → 5 已完成
 *   任意未完成状态可 → 6 已取消
 * 「已报价 → 维修中」必须由客户确认报价触发（需求文档 3.4 规则 1）。
 */
@Data
@TableName("repair_order")
public class RepairOrder {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 工单号，如 WX2026050410070001，对外展示用 */
    private String orderNo;

    /** 客户（sys_user.id，role_code=CUSTOMER） */
    private Long customerId;

    /** 设备类型：空调 / 冰箱 / 洗衣机 / 热水器 / 油烟机 / 燃气灶 / 电路 / 水路 */
    private String applianceType;

    /** 故障描述 */
    private String faultDesc;

    /** 故障照片，JSON 数组字符串 */
    private String images;

    /** 上门地址 */
    private String address;

    /** 联系人 */
    private String contactName;

    /** 联系电话 */
    private String contactPhone;

    /** 1 普通 2 加急 3 紧急（需求文档 3.1 紧急插队） */
    private Integer priority;

    /** 0 待派 1 已派 2 已上门 3 已报价 4 维修中 5 已完成 6 已取消 */
    private Integer status;

    /** 负责师傅（technician.id） */
    private Long technicianId;

    /** 派单时间，紧急单 2 小时未接单自动改派以此为基准（需求文档 3.4 规则 4） */
    private LocalDateTime dispatchTime;

    /** 上门签到时间 */
    private LocalDateTime arriveTime;

    /** 签到定位（演示环境存文本坐标） */
    private String arriveLocation;

    /** 完工时间 */
    private LocalDateTime finishTime;

    /** 完工照片，JSON 数组字符串 */
    private String finishImages;

    /** 客户电子签字（base64 或图片路径） */
    private String signature;

    /** 实收金额 */
    private BigDecimal payAmount;

    /** 0 未支付 1 已支付 */
    private Integer payStatus;

    /** 0 待回访 1 已回访 */
    private Integer revisitStatus;

    /** 回访时间 */
    private LocalDateTime revisitTime;

    /** 回访评分 1-5 */
    private Integer revisitScore;

    /** 回访备注 */
    private String revisitRemark;

    /** 1 返修单（同一设备 7 天内同故障，免上门费） */
    private Integer reworkFlag;

    /** 返修来源工单 */
    private Long sourceOrderId;

    /** 取消原因 */
    private String cancelReason;

    /** 创建（报修）时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除标记 */
    @TableLogic
    private Integer deleted;
}
