package com.repair.controller;

import com.repair.common.OpLog;
import com.repair.common.Result;
import com.repair.entity.Technician;
import com.repair.service.TechnicianService;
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
 * 维修师傅接口
 *
 * GET  /api/technician/list          师傅列表（调度按技能筛选）
 * GET  /api/technician/candidates    派单候选（按技能 + 在手单量排序）
 * GET  /api/technician/mine          当前登录师傅的档案
 * POST /api/technician               新增 / 编辑师傅
 * PUT  /api/technician/{id}/duty     在岗 / 休假切换
 */
@RestController
@RequestMapping("/api/technician")
public class TechnicianController {

    @Resource
    private TechnicianService technicianService;

    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list(@RequestParam(required = false) String keyword,
                                                  @RequestParam(required = false) String applianceType) {
        return Result.ok(technicianService.list(keyword, applianceType));
    }

    @GetMapping("/candidates")
    public Result<List<Map<String, Object>>> candidates(@RequestParam(required = false) String applianceType) {
        return Result.ok(technicianService.candidates(applianceType));
    }

    @GetMapping("/mine")
    public Result<Map<String, Object>> mine() {
        return Result.ok(technicianService.myProfile());
    }

    @PostMapping
    @OpLog(module = "师傅", action = "保存师傅档案")
    public Result<Void> save(@RequestBody Technician technician) {
        technicianService.save(technician);
        return Result.ok();
    }

    @PutMapping("/{id}/duty")
    @OpLog(module = "师傅", action = "切换在岗状态")
    public Result<Void> toggleDuty(@PathVariable Long id) {
        technicianService.toggleDuty(id);
        return Result.ok();
    }
}
