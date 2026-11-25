package com.repair.controller;

import com.repair.common.OpLog;
import com.repair.common.Params;
import com.repair.common.Result;
import com.repair.entity.Quote;
import com.repair.service.QuoteService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 报价接口（需求文档 5.3）
 *
 * POST /api/quote                 师傅提交报价
 * PUT  /api/quote/{id}/confirm    客户确认 / 拒绝
 * GET  /api/quote/order/{orderId} 按工单查最新报价
 */
@RestController
@RequestMapping("/api/quote")
public class QuoteController {

    @Resource
    private QuoteService quoteService;

    @PostMapping
    @OpLog(module = "报价", action = "提交维修报价")
    public Result<Map<String, Object>> submit(@RequestBody Map<String, Object> body) {
        List<Long> items = new ArrayList<>();
        Object rawItems = body.get("items");
        if (rawItems instanceof List) {
            for (Object o : (List<?>) rawItems) {
                if (o != null) {
                    items.add(Long.valueOf(String.valueOf(o)));
                }
            }
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> parts = (List<Map<String, Object>>) body.get("parts");
        return Result.ok(quoteService.submit(Params.num(body.get("orderId")), items,
                Params.decimal(body.get("laborFee")), parts, Params.str(body.get("remark"))));
    }

    @PutMapping("/{id}/confirm")
    @OpLog(module = "报价", action = "客户确认报价")
    public Result<Map<String, Object>> confirm(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean pass = body.get("pass") == null || Boolean.parseBoolean(String.valueOf(body.get("pass")));
        return Result.ok(quoteService.confirm(id, pass));
    }

    @GetMapping("/order/{orderId}")
    public Result<Quote> byOrder(@PathVariable Long orderId) {
        return Result.ok(quoteService.byOrder(orderId));
    }
}
