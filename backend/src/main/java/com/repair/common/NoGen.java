package com.repair.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 业务单号生成器
 * 规则：前缀 + yyyyMMddHHmmss + 4 位随机数，可读且并发下基本不重复（库上仍有唯一索引兜底）。
 * 需求文档 4.1 约定业务编号单独成列（xxx_no），不对外暴露自增主键。
 */
public final class NoGen {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private NoGen() {
    }

    private static String gen(String prefix) {
        return prefix + LocalDateTime.now().format(FMT)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    /** 维修工单号 WX202610310930120001 */
    public static String work() {
        return gen("WX");
    }

    /** 备件入库单号 PI... */
    public static String partIn() {
        return gen("PI");
    }
}
