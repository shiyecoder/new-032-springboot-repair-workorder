package com.repair.controller;

import com.repair.common.LoginUser;
import com.repair.common.Params;
import com.repair.common.Result;
import com.repair.service.AuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 认证与账号接口（需求文档 5.2 公共接口）
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Resource
    private AuthService authService;

    /** 账号密码登录，返回 token + userInfo + permissions + menus */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        return Result.ok(authService.login(Params.str(body.get("username")), Params.str(body.get("password"))));
    }

    /** 卖家 / 买家注册（角色由 roleCode 决定，缺省为买家） */
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, Object> body) {
        return Result.ok(authService.register(
                Params.str(body.get("username")),
                Params.str(body.get("password")),
                Params.str(body.get("realName")),
                Params.str(body.get("phone")),
                Params.str(body.get("roleCode"))));
    }

    /** 退出登录：JWT 无状态，前端清令牌即可，这里保留接口便于审计 */
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok();
    }

    /** 当前登录人资料 */
    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(authService.profile());
    }

    /** 修改资料（姓名 / 手机号 / 头像） */
    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestBody Map<String, Object> body) {
        authService.updateProfile(Params.str(body.get("realName")), Params.str(body.get("phone")),
                Params.str(body.get("avatar")));
        return Result.ok();
    }

    /** 修改密码 */
    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody Map<String, Object> body) {
        authService.changePassword(Params.str(body.get("oldPassword")), Params.str(body.get("newPassword")));
        return Result.ok();
    }

    /** 当前角色可见菜单（前端登录后拉取，驱动侧栏） */
    @GetMapping("/menus")
    public Result<?> menus() {
        return Result.ok(authService.menuTree(LoginUser.role()));
    }
}
