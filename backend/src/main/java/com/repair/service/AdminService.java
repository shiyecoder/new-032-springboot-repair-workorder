package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.BizException;
import com.repair.common.LoginUser;
import com.repair.entity.SysMenu;
import com.repair.entity.SysNotice;
import com.repair.entity.SysOperationLog;
import com.repair.entity.SysRole;
import com.repair.entity.SysRoleMenu;
import com.repair.entity.SysUser;
import com.repair.mapper.SysMenuMapper;
import com.repair.mapper.SysNoticeMapper;
import com.repair.mapper.SysOperationLogMapper;
import com.repair.mapper.SysRoleMapper;
import com.repair.mapper.SysRoleMenuMapper;
import com.repair.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 平台管理服务：用户、角色、菜单与分配、公告、操作日志
 * 菜单管理里的「菜单管理」项在前端按需求隐藏（见 frontend 的 MenuView 过滤）。
 */
@Service
public class AdminService {

    @Resource
    private SysUserMapper userMapper;
    @Resource
    private SysRoleMapper roleMapper;
    @Resource
    private SysMenuMapper menuMapper;
    @Resource
    private SysRoleMenuMapper roleMenuMapper;
    @Resource
    private SysNoticeMapper noticeMapper;
    @Resource
    private SysOperationLogMapper logMapper;
    @Resource
    private AuthService authService;

    /* ---------------- 用户 ---------------- */

    public Page<Map<String, Object>> users(int page, int size, String roleCode, String keyword) {
        LambdaQueryWrapper<SysUser> w = new LambdaQueryWrapper<>();
        if (roleCode != null && !roleCode.isBlank()) {
            w.eq(SysUser::getRoleCode, roleCode);
        }
        if (keyword != null && !keyword.isBlank()) {
            w.and(x -> x.like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword));
        }
        w.orderByDesc(SysUser::getId);
        Page<SysUser> p = userMapper.selectPage(new Page<>(page, size), w);
        Page<Map<String, Object>> out = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysUser u : p.getRecords()) {
            rows.add(authService.publicUser(u));
        }
        out.setRecords(rows);
        return out;
    }

    /** 启用 / 禁用 */
    public void toggleUser(Long id) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        if ("ADMIN".equals(u.getRoleCode())) {
            throw new BizException(400, "平台管理员账号不允许禁用");
        }
        SysUser patch = new SysUser();
        patch.setId(id);
        patch.setStatus(u.getStatus() != null && u.getStatus() == 1 ? 0 : 1);
        patch.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(patch);
    }

    public void resetPassword(Long id) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        authService.resetPassword(id);
    }

    /* ---------------- 角色与菜单 ---------------- */

    public List<SysRole> roles() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
    }

    public void saveRole(SysRole role) {
        if (role.getId() == null) {
            role.setCreateTime(LocalDateTime.now());
            roleMapper.insert(role);
        } else {
            roleMapper.updateById(role);
        }
    }

    /** 全部菜单（树），菜单管理页用 */
    public List<Map<String, Object>> allMenus() {
        return authService.menuTree("ADMIN");
    }

    /** 某个角色已分配的菜单 id */
    public List<Long> roleMenus(Long roleId) {
        List<SysRoleMenu> list = roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>()
                .eq(SysRoleMenu::getRoleId, roleId));
        List<Long> ids = new ArrayList<>();
        list.forEach(rm -> ids.add(rm.getMenuId()));
        return ids;
    }

    /** 为角色分配菜单：先清后插，保证幂等 */
    @Transactional(rollbackFor = Exception.class)
    public void assignMenus(Long roleId, List<Long> menuIds) {
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
        if (menuIds == null) {
            return;
        }
        for (Long mid : menuIds) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(roleId);
            rm.setMenuId(mid);
            roleMenuMapper.insert(rm);
        }
    }

    public void saveMenu(SysMenu menu) {
        if (menu.getId() == null) {
            menu.setCreateTime(LocalDateTime.now());
            if (menu.getVisible() == null) {
                menu.setVisible(1);
            }
            menuMapper.insert(menu);
        } else {
            menuMapper.updateById(menu);
        }
    }

    public void deleteMenu(Long id) {
        Long child = menuMapper.selectCount(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        if (child != null && child > 0) {
            throw new BizException(400, "请先删除子菜单");
        }
        menuMapper.deleteById(id);
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getMenuId, id));
    }

    /* ---------------- 公告 ---------------- */

    public Page<SysNotice> notices(int page, int size, Integer status) {
        LambdaQueryWrapper<SysNotice> w = new LambdaQueryWrapper<>();
        if (status != null && status >= 0) {
            w.eq(SysNotice::getPublishStatus, status);
        }
        w.orderByDesc(SysNotice::getId);
        return noticeMapper.selectPage(new Page<>(page, size), w);
    }

    public void saveNotice(SysNotice n) {
        if (n.getId() == null) {
            n.setCreateBy(LoginUser.id());
            n.setCreateTime(LocalDateTime.now());
            if (n.getPublishStatus() == null) {
                n.setPublishStatus(0);
            }
            noticeMapper.insert(n);
        } else {
            if (n.getPublishStatus() != null && n.getPublishStatus() == 1) {
                n.setPublishAt(LocalDateTime.now());
            }
            noticeMapper.updateById(n);
        }
    }

    public void changeNoticeStatus(Long id, Integer status) {
        SysNotice patch = new SysNotice();
        patch.setId(id);
        patch.setPublishStatus(status);
        if (status != null && status == 1) {
            patch.setPublishAt(LocalDateTime.now());
        }
        noticeMapper.updateById(patch);
    }

    /** 前台公告：只出已发布的，按角色定向（空 target_role 表示全体） */
    public Page<SysNotice> publicNotices(int page, int size) {
        String role = LoginUser.role();
        LambdaQueryWrapper<SysNotice> w = new LambdaQueryWrapper<SysNotice>()
                .eq(SysNotice::getPublishStatus, 1);
        if (role != null) {
            w.and(x -> x.isNull(SysNotice::getTargetRole)
                    .or().eq(SysNotice::getTargetRole, "")
                    .or().eq(SysNotice::getTargetRole, role));
        }
        w.orderByDesc(SysNotice::getPublishAt);
        return noticeMapper.selectPage(new Page<>(page, size), w);
    }

    /* ---------------- 操作日志 ---------------- */

    public Page<SysOperationLog> logs(int page, int size, String module, String keyword) {
        LambdaQueryWrapper<SysOperationLog> w = new LambdaQueryWrapper<>();
        if (module != null && !module.isBlank()) {
            w.eq(SysOperationLog::getModule, module);
        }
        if (keyword != null && !keyword.isBlank()) {
            w.and(x -> x.like(SysOperationLog::getAction, keyword)
                    .or().like(SysOperationLog::getRequestUri, keyword));
        }
        w.orderByDesc(SysOperationLog::getId);
        Page<SysOperationLog> p = logMapper.selectPage(new Page<>(page, size), w);
        for (SysOperationLog l : p.getRecords()) {
            SysUser u = userMapper.selectById(l.getOperatorId());
            l.setOperatorName(u == null ? "—" : u.getRealName());
        }
        return p;
    }

    /** 字典：设备类型、工单状态、优先级、角色，供前端筛选下拉（需求文档 3、4.4） */
    public Map<String, Object> dict(String type) {
        Map<String, Object> r = new LinkedHashMap<>();
        if ("appliance".equals(type)) {
            r.put("items", List.of("空调", "冰箱", "洗衣机", "热水器", "油烟机", "燃气灶", "电路", "水路"));
        } else if ("status".equals(type)) {
            r.put("items", List.of("待派单", "已派单", "已上门", "已报价", "维修中", "已完成", "已取消"));
        } else if ("priority".equals(type)) {
            r.put("items", List.of("普通", "加急", "紧急"));
        } else if ("role".equals(type)) {
            r.put("items", List.of("ADMIN", "DISPATCHER", "TECHNICIAN", "WAREHOUSE", "CUSTOMER"));
        } else {
            r.put("items", List.of());
        }
        return r;
    }
}
