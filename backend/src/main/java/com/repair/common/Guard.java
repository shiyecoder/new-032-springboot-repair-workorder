package com.repair.common;

import java.util.Arrays;

/**
 * 角色守卫：共享接口（如 /api/chemical/**）前缀无法用路径区分角色，
 * 在 Service / Controller 内显式校验，避免「学生能审批自己的申请」这类越权。
 */
public final class Guard {

    private Guard() {
    }

    /** 任一角色命中即通过 */
    public static void require(String... roles) {
        String current = LoginUser.role();
        if (current == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        if (Arrays.asList(roles).contains(current)) {
            return;
        }
        throw new BizException(403, "当前角色无权执行该操作");
    }

    public static boolean is(String role) {
        return role.equals(LoginUser.role());
    }

    public static boolean isAdmin() {
        return "ADMIN".equals(LoginUser.role());
    }

    /** 管理员或指定角色 */
    public static void requireOrAdmin(String role) {
        if (isAdmin() || role.equals(LoginUser.role())) {
            return;
        }
        throw new BizException(403, "当前角色无权执行该操作");
    }
}
