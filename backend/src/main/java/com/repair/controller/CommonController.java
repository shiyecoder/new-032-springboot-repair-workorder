package com.repair.controller;

import com.repair.common.Result;
import com.repair.entity.SysNotice;
import com.repair.service.AdminService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 公共接口：公告列表、字典项（需求文档 5.2）
 */
@RestController
@RequestMapping("/api")
public class CommonController {

    @Resource
    private AdminService adminService;

    /** 前台公告：分页，只出已发布且对当前角色可见的 */
    @GetMapping("/notice/list")
    public Result<?> notices(@RequestParam(defaultValue = "1") int page,
                             @RequestParam(defaultValue = "10") int size) {
        return Result.ok(adminService.publicNotices(page, Math.min(size, 100)));
    }

    /** 字典项：品类 / 成色 / 品牌 / 角色 */
    @GetMapping("/dict/{type}")
    public Result<Map<String, Object>> dict(@PathVariable String type) {
        return Result.ok(adminService.dict(type));
    }

    /** 公告详情（正文富文本） */
    @GetMapping("/notice/{id}")
    public Result<SysNotice> noticeDetail(@PathVariable Long id) {
        return Result.ok(adminService.publicNotices(1, 100).getRecords().stream()
                .filter(n -> n.getId().equals(id)).findFirst().orElse(null));
    }
}
