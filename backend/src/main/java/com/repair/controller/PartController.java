package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.OpLog;
import com.repair.common.PageResult;
import com.repair.common.Params;
import com.repair.common.Result;
import com.repair.entity.Part;
import com.repair.service.PartService;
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
 * 备件与库存接口（需求文档 3.3 / 5.3）
 *
 * GET  /api/part/list        备件分页（含低库存标记）
 * GET  /api/part/all         全部备件（下拉）
 * POST /api/part             新增 / 编辑备件
 * POST /api/part/in          入库
 * POST /api/part/stocktake   盘点
 * POST /api/part/use         工单领用（扣库存）
 * GET  /api/part/usage       领用记录
 * GET  /api/part/logs        出入库流水
 * GET  /api/part/low-stock   低库存清单
 */
@RestController
@RequestMapping("/api/part")
public class PartController {

    @Resource
    private PartService partService;

    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> list(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) String applianceType,
                                                        @RequestParam(required = false) Boolean lowOnly) {
        Page<Map<String, Object>> p = partService.page(page, Math.min(size, 100), keyword, applianceType, lowOnly);
        return Result.ok(PageResult.of(p));
    }

    @GetMapping("/all")
    public Result<List<Part>> all() {
        return Result.ok(partService.all());
    }

    @PostMapping
    @OpLog(module = "备件", action = "保存备件档案")
    public Result<Void> save(@RequestBody Part part) {
        partService.save(part);
        return Result.ok();
    }

    @PostMapping("/in")
    @OpLog(module = "备件", action = "备件入库")
    public Result<Map<String, Object>> stockIn(@RequestBody Map<String, Object> body) {
        return Result.ok(partService.stockIn(Params.num(body.get("partId")),
                Params.intVal(body.get("quantity"), 0), Params.str(body.get("remark"))));
    }

    @PostMapping("/stocktake")
    @OpLog(module = "备件", action = "库存盘点")
    public Result<Map<String, Object>> stocktake(@RequestBody Map<String, Object> body) {
        return Result.ok(partService.stocktake(Params.num(body.get("partId")),
                Params.intVal(body.get("stock"), 0), Params.str(body.get("remark"))));
    }

    @PostMapping("/use")
    @OpLog(module = "备件", action = "工单领用备件")
    public Result<Map<String, Object>> use(@RequestBody Map<String, Object> body) {
        return Result.ok(partService.use(Params.num(body.get("orderId")), Params.num(body.get("partId")),
                Params.intVal(body.get("quantity"), 1)));
    }

    @GetMapping("/usage")
    public Result<PageResult<Map<String, Object>>> usage(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size,
                                                         @RequestParam(required = false) Long orderId,
                                                         @RequestParam(required = false) Long technicianId) {
        Page<Map<String, Object>> p = partService.usages(page, Math.min(size, 100), orderId, technicianId);
        return Result.ok(PageResult.of(p));
    }

    @GetMapping("/logs")
    public Result<PageResult<Map<String, Object>>> logs(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) Integer type) {
        Page<Map<String, Object>> p = partService.logs(page, Math.min(size, 100), type);
        return Result.ok(PageResult.of(p));
    }

    @GetMapping("/low-stock")
    public Result<List<Map<String, Object>>> lowStock() {
        return Result.ok(partService.lowStock());
    }
}
