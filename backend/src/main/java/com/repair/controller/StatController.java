package com.repair.controller;

import com.repair.common.Guard;
import com.repair.common.Result;
import com.repair.service.StatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 统计与看板接口
 *
 * GET /api/stat/overview       平台总览（管理员）
 * GET /api/dispatcher/board    调度看板
 * GET /api/technician/board    师傅看板
 * GET /api/warehouse/board     仓库看板
 * GET /api/customer/home       客户首页
 *
 * 看板一次返回整屏数据，图表字段直接给 ECharts 用（{name,value} 数组）。
 */
@RestController
public class StatController {

    @Resource
    private StatService statService;

    @GetMapping("/api/stat/overview")
    public Result<Map<String, Object>> overview() {
        Guard.require("ADMIN", "DISPATCHER");
        return Result.ok(statService.overview());
    }

    @GetMapping("/api/dispatcher/board")
    public Result<Map<String, Object>> dispatcherBoard() {
        Guard.require("DISPATCHER", "ADMIN");
        return Result.ok(statService.dispatcherBoard());
    }

    @GetMapping("/api/technician/board")
    public Result<Map<String, Object>> technicianBoard() {
        Guard.require("TECHNICIAN");
        return Result.ok(statService.technicianBoard());
    }

    @GetMapping("/api/warehouse/board")
    public Result<Map<String, Object>> warehouseBoard() {
        Guard.require("WAREHOUSE", "ADMIN");
        return Result.ok(statService.warehouseBoard());
    }

    @GetMapping("/api/customer/home")
    public Result<Map<String, Object>> customerHome() {
        Guard.require("CUSTOMER", "ADMIN");
        return Result.ok(statService.customerHome());
    }
}
