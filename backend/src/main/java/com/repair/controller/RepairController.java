package com.repair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.LoginUser;
import com.repair.common.OpLog;
import com.repair.common.PageResult;
import com.repair.common.Params;
import com.repair.common.Result;
import com.repair.service.RepairService;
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
 * 维修工单接口（需求文档 5.3）
 *
 * POST /api/repair                      客户提交报修
 * GET  /api/repair/list                 工单分页（按角色自动收窄）
 * GET  /api/repair/{id}                 工单详情（含报价与备件领用）
 * PUT  /api/repair/{id}/assign          调度派单 / 改派
 * PUT  /api/repair/{id}/arrive          上门签到
 * POST /api/repair/{id}/finish          完工上传照片与签字
 * PUT  /api/repair/{id}/pay             客户支付
 * PUT  /api/repair/{id}/cancel          取消工单
 * PUT  /api/repair/{id}/revisit         48 小时回访
 * POST /api/repair/{id}/rework          7 天内同故障返修
 */
@RestController
@RequestMapping("/api/repair")
public class RepairController {

    @Resource
    private RepairService repairService;

    /** 提交报修 */
    @PostMapping
    @OpLog(module = "报修", action = "提交报修工单")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<String> images = (List<String>) body.get("images");
        Long sourceOrderId = Params.num(body.get("sourceOrderId"));
        return Result.ok(repairService.create(
                LoginUser.id(),
                Params.str(body.get("applianceType")),
                Params.str(body.get("faultDesc")),
                images,
                Params.str(body.get("address")),
                Params.str(body.get("contactName")),
                Params.str(body.get("contactPhone")),
                Params.intVal(body.get("priority"), 1),
                sourceOrderId));
    }

    /** 列表：scope=mine/pool/tech/all */
    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> list(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) Integer priority,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) String applianceType,
                                                        @RequestParam(required = false) String scope) {
        Page<Map<String, Object>> p = repairService.page(page, Math.min(size, 100), status, keyword,
                priority, scope, applianceType);
        return Result.ok(PageResult.of(p));
    }

    /** 详情 */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(repairService.detail(id));
    }

    /** 派单 / 改派（调度） */
    @PutMapping("/{id}/assign")
    @OpLog(module = "派单", action = "调度派单")
    public Result<Void> assign(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        repairService.assign(id, Params.num(body.get("technicianId")));
        return Result.ok();
    }

    /** 上门签到（师傅） */
    @PutMapping("/{id}/arrive")
    @OpLog(module = "现场作业", action = "上门签到")
    public Result<Void> arrive(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        repairService.arrive(id, body == null ? null : Params.str(body.get("location")));
        return Result.ok();
    }

    /** 完工（师傅）：上传照片 + 客户电子签字 */
    @PostMapping("/{id}/finish")
    @OpLog(module = "现场作业", action = "工单完工")
    public Result<Void> finish(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<String> images = (List<String>) body.get("images");
        repairService.finish(id, images, Params.str(body.get("signature")));
        return Result.ok();
    }

    /** 客户支付 */
    @PutMapping("/{id}/pay")
    @OpLog(module = "收款", action = "客户支付维修费")
    public Result<Void> pay(@PathVariable Long id) {
        repairService.pay(id);
        return Result.ok();
    }

    /** 取消工单 */
    @PutMapping("/{id}/cancel")
    @OpLog(module = "报修", action = "取消工单")
    public Result<Void> cancel(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        repairService.cancel(id, body == null ? null : Params.str(body.get("reason")));
        return Result.ok();
    }

    /** 回访 */
    @PutMapping("/{id}/revisit")
    @OpLog(module = "回访", action = "工单回访")
    public Result<Void> revisit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        repairService.revisit(id, Params.intVal(body.get("score"), 5), Params.str(body.get("remark")));
        return Result.ok();
    }

    /** 7 天内同故障返修（免上门费） */
    @PostMapping("/{id}/rework")
    @OpLog(module = "返修", action = "发起返修工单")
    public Result<Map<String, Object>> rework(@PathVariable Long id) {
        var o = repairService.mustGet(id);
        return Result.ok(repairService.create(LoginUser.id(), o.getApplianceType(),
                "【返修】" + o.getFaultDesc(), parse(o.getImages()), o.getAddress(),
                o.getContactName(), o.getContactPhone(), 2, id));
    }

    @SuppressWarnings("unchecked")
    private List<String> parse(String json) {
        try {
            return com.alibaba.fastjson2.JSON.parseArray(json, String.class);
        } catch (Exception e) {
            return List.of();
        }
    }
}
