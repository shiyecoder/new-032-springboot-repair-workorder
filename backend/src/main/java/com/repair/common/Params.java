package com.repair.common;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 请求参数解析工具：前端以 JSON 传字符串，这里统一转成目标类型并给出友好报错。
 */
public final class Params {

    private Params() {
    }

    public static LocalDate date(Object v) {
        if (v == null || String.valueOf(v).isBlank()) {
            return null;
        }
        return LocalDate.parse(String.valueOf(v).substring(0, 10));
    }

    public static BigDecimal decimal(Object v) {
        if (v == null || String.valueOf(v).isBlank()) {
            return null;
        }
        return new BigDecimal(String.valueOf(v));
    }

    public static Long num(Object v) {
        if (v == null || String.valueOf(v).isBlank()) {
            return null;
        }
        return Long.valueOf(String.valueOf(v));
    }

    public static Integer intVal(Object v, Integer def) {
        if (v == null || String.valueOf(v).isBlank()) {
            return def;
        }
        return Integer.valueOf(String.valueOf(v));
    }

    public static String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }
}
