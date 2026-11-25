package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.OpLog;
import com.repair.common.PageResult;
import com.repair.common.Params;
import com.repair.common.Result;
import com.repair.entity.SysNotice;
import com.repair.entity.SysOperationLog;
import com.repair.entity.SysRole;
import com.repair.service.AdminService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 平台管理接口（用户 / 角色 / 菜单分配 / 公告 / 操作日志）
 * 所有写操作加 @OpLog，由 AOP 落 sys_operation_log，便于审计。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Resource
    private AdminService adminService;

    /* ---------------- 用户 ---------------- */

    @GetMapping("/users")
    public Result<PageResult<Map<String, Object>>> users(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size,
                                                         @RequestParam(required = false) String roleCode,
                                                         @RequestParam(required = false) String keyword) {
        Page<Map<String, Object>> p = adminService.users(page, Math.min(size, 100), roleCode, keyword);
        PageResult<Map<String, Object>> r = new PageResult<>();
        r.setRecords(p.getRecords());
        r.setTotal(p.getTotal());
        r.setPage(p.getCurrent());
        r.setSize(p.getSize());
        r.setPages(p.getPages());
        return Result.ok(r);
    }

    @PutMapping("/users/{id}/status")
    @OpLog(module = "用户", action = "启用/禁用账号")
    public Result<Void> toggle(@PathVariable Long id) {
        adminService.toggleUser(id);
        return Result.ok();
    }

    @PutMapping("/users/{id}/password")
    @OpLog(module = "用户", action = "重置密码")
    public Result<Void> reset(@PathVariable Long id) {
        adminService.resetPassword(id);
        return Result.ok();
    }

    /* ---------------- 角色 ---------------- */

    @GetMapping("/roles")
    public Result<List<SysRole>> roles() {
        return Result.ok(adminService.roles());
    }

    @PostMapping("/roles")
    @OpLog(module = "角色", action = "保存角色")
    public Result<Void> saveRole(@RequestBody SysRole role) {
        adminService.saveRole(role);
        return Result.ok();
    }

    @GetMapping("/roles/{id}/menus")
    public Result<List<Long>> roleMenus(@PathVariable Long id) {
        return Result.ok(adminService.roleMenus(id));
    }

    @PutMapping("/roles/{id}/menus")
    @OpLog(module = "角色", action = "为角色分配菜单")
    public Result<Void> assign(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Object> raw = (List<Object>) body.get("menuIds");
        List<Long> ids = new java.util.ArrayList<>();
        if (raw != null) {
            for (Object o : raw) {
                ids.add(Long.valueOf(String.valueOf(o)));
            }
        }
        adminService.assignMenus(id, ids);
        return Result.ok();
    }

    /* ---------------- 菜单 ---------------- */

    @GetMapping("/menus")
    public Result<List<Map<String, Object>>> menus() {
        return Result.ok(adminService.allMenus());
    }

    @GetMapping("/menus/all")
    public Result<List<Map<String, Object>>> allMenus() {
        return Result.ok(adminService.allMenus());
    }

    @PostMapping("/menus")
    @OpLog(module = "菜单", action = "保存菜单")
    public Result<Void> saveMenu(@RequestBody com.repair.entity.SysMenu menu) {
        adminService.saveMenu(menu);
        return Result.ok();
    }

    @DeleteMapping("/menus/{id}")
    @OpLog(module = "菜单", action = "删除菜单")
    public Result<Void> deleteMenu(@PathVariable Long id) {
        adminService.deleteMenu(id);
        return Result.ok();
    }

    /* ---------------- 公告 ---------------- */

    @GetMapping("/notices")
    public Result<PageResult<SysNotice>> notices(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(required = false) Integer status) {
        Page<SysNotice> p = adminService.notices(page, Math.min(size, 100), status);
        return Result.ok(PageResult.of(p));
    }

    @PostMapping("/notices")
    @OpLog(module = "公告", action = "发布公告")
    public Result<Void> saveNotice(@RequestBody SysNotice notice) {
        adminService.saveNotice(notice);
        return Result.ok();
    }

    @PutMapping("/notices/{id}/status")
    @OpLog(module = "公告", action = "变更公告状态")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        adminService.changeNoticeStatus(id, Params.intVal(body.get("status"), 0));
        return Result.ok();
    }

    /* ---------------- 日志 ---------------- */

    @GetMapping("/logs")
    public Result<PageResult<SysOperationLog>> logs(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "10") int size,
                                                    @RequestParam(required = false) String module,
                                                    @RequestParam(required = false) String keyword) {
        Page<SysOperationLog> p = adminService.logs(page, Math.min(size, 100), module, keyword);
        return Result.ok(PageResult.of(p));
    }
}
