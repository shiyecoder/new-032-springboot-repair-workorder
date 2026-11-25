package com.repair.common;

import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 鉴权拦截器：
 * 1) 解析 Authorization: Bearer &lt;token&gt;，写入 LoginUser
 * 2) 按路径前缀校验角色：未登录 401，角色不符 403
 *
 * 角色前缀约定（对应需求文档 1.3 的四个业务角色 + 平台管理员）：
 *   /api/admin/**      平台管理员
 *   /api/dispatcher/** 调度员（派单、改派、回访）
 *   /api/technician/** 维修师傅（签到、报价、领料、完工）
 *   /api/warehouse/**  仓库（备件出入库、盘点）
 *   /api/customer/**   客户（报修、确认报价、支付）
 *
 * 共享前缀（/api/repair、/api/quote、/api/part、/api/stat）
 * 因为多角色都要访问，不能用路径区分，改由 Service 层 Guard 做数据归属与角色校验。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Resource
    private JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        String token = request.getHeader("Authorization");
        if (token == null || !token.startsWith("Bearer ")) {
            write(response, 401, "未登录或登录已过期");
            return false;
        }
        LoginUser user;
        try {
            Claims c = jwtUtil.parse(token.substring(7));
            user = new LoginUser();
            user.setUserId(Long.valueOf(c.getSubject()));
            user.setUsername((String) c.get("username"));
            user.setRealName((String) c.get("realName"));
            user.setRoleCode((String) c.get("role"));
            LoginUser.set(user);
        } catch (Exception e) {
            write(response, 401, "登录令牌无效，请重新登录");
            return false;
        }

        String role = user.getRoleCode();
        boolean admin = "ADMIN".equals(role);
        if (uri.startsWith("/api/admin/") && !admin) {
            return deny(response, "无权限访问平台管理接口");
        }
        if (uri.startsWith("/api/dispatcher/") && !("DISPATCHER".equals(role) || admin)) {
            return deny(response, "无权限访问调度工作台接口");
        }
        if (uri.startsWith("/api/technician/") && !("TECHNICIAN".equals(role) || "DISPATCHER".equals(role) || admin)) {
            return deny(response, "无权限访问师傅工作台接口");
        }
        if (uri.startsWith("/api/warehouse/") && !("WAREHOUSE".equals(role) || admin)) {
            return deny(response, "无权限访问仓库工作台接口");
        }
        if (uri.startsWith("/api/customer/") && !("CUSTOMER".equals(role) || admin)) {
            return deny(response, "无权限访问客户中心接口");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        LoginUser.clear();
    }

    private boolean deny(HttpServletResponse response, String msg) throws IOException {
        write(response, 403, msg);
        return false;
    }

    private void write(HttpServletResponse response, int code, String msg) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + code + ",\"message\":\"" + msg + "\",\"data\":null}");
    }
}
