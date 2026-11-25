package com.repair.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.repair.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 菜单表 · 数据访问
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 按角色编码取可见菜单（角色-菜单多对多）
     * 复杂查询写成注解 SQL，避免为一张小表再维护一份 XML
     */
    @Select("select m.* from sys_menu m "
            + "join sys_role_menu rm on rm.menu_id = m.id "
            + "join sys_role r on r.id = rm.role_id "
            + "where r.code = #{roleCode} and m.visible = 1 "
            + "order by m.sort asc")
    List<SysMenu> selectByRoleCode(String roleCode);
}
