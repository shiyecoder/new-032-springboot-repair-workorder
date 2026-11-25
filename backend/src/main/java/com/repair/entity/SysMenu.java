package com.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 菜单表：按角色下发，驱动前端侧栏与导航
 * 表：sys_menu
 */
@Data
@TableName("sys_menu")
public class SysMenu {

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 父级菜单，0 表示一级 */
    private Long parentId;

    /** 菜单名称 */
    private String name;

    /** 前端路由 */
    private String path;

    /** 图标标识 */
    private String icon;

    /** 排序 */
    private Integer sort;

    /** 1 显示 0 隐藏 */
    private Integer visible;

    /** 创建时间 */
    private LocalDateTime createTime;

}
