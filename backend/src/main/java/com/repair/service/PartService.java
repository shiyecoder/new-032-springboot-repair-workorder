package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.BizException;
import com.repair.common.Guard;
import com.repair.common.LoginUser;
import com.repair.entity.Part;
import com.repair.entity.PartStockLog;
import com.repair.entity.PartUsage;
import com.repair.entity.RepairOrder;
import com.repair.mapper.PartMapper;
import com.repair.mapper.PartStockLogMapper;
import com.repair.mapper.PartUsageMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 备件与库存服务（需求文档 3.3）
 *
 * 三条库存变更入口全部走同一套「改库存 + 写流水」：
 *   入库 / 领用出库 / 盘点调整，便于仓库对账与追溯。
 * 领用前置条件：报价已确认（工单状态 4 维修中），库存充足（需求文档 3.4 规则 2）。
 */
@Service
public class PartService {

    @Resource
    private PartMapper partMapper;
    @Resource
    private PartUsageMapper usageMapper;
    @Resource
    private PartStockLogMapper stockLogMapper;
    @Resource
    private RepairService repairService;

    /* ---------------- 备件档案 ---------------- */

    public Page<Map<String, Object>> page(int page, int size, String keyword, String applianceType, Boolean lowOnly) {
        LambdaQueryWrapper<Part> w = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            w.and(x -> x.like(Part::getName, keyword).or().like(Part::getModel, keyword));
        }
        if (applianceType != null && !applianceType.isBlank()) {
            w.eq(Part::getApplianceType, applianceType);
        }
        if (Boolean.TRUE.equals(lowOnly)) {
            w.apply("stock <= safety_stock");
        }
        w.orderByAsc(Part::getId);
        Page<Part> p = partMapper.selectPage(new Page<>(page, size), w);
        Page<Map<String, Object>> out = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Part part : p.getRecords()) {
            rows.add(row(part));
        }
        out.setRecords(rows);
        return out;
    }

    public Map<String, Object> row(Part part) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", part.getId());
        m.put("name", part.getName());
        m.put("model", part.getModel());
        m.put("unit", part.getUnit());
        m.put("price", part.getPrice());
        m.put("stock", part.getStock());
        m.put("safetyStock", part.getSafetyStock());
        m.put("applianceType", part.getApplianceType());
        m.put("image", part.getImage());
        m.put("location", part.getLocation());
        m.put("lowStock", part.getStock() != null && part.getSafetyStock() != null
                && part.getStock() <= part.getSafetyStock());
        m.put("stockValue", part.getPrice() == null || part.getStock() == null
                ? BigDecimal.ZERO
                : part.getPrice().multiply(BigDecimal.valueOf(part.getStock())));
        return m;
    }

    /** 全部备件（下拉选择用，不分页） */
    public List<Part> all() {
        return partMapper.selectList(new LambdaQueryWrapper<Part>().orderByAsc(Part::getId));
    }

    public void save(Part part) {
        Guard.require("WAREHOUSE", "ADMIN");
        if (part.getName() == null || part.getName().isBlank()) {
            throw new BizException(400, "请填写备件名称");
        }
        if (part.getId() == null) {
            if (part.getStock() == null) {
                part.setStock(0);
            }
            if (part.getSafetyStock() == null) {
                part.setSafetyStock(5);
            }
            part.setCreateTime(LocalDateTime.now());
            part.setUpdateTime(LocalDateTime.now());
            part.setDeleted(0);
            partMapper.insert(part);
        } else {
            part.setUpdateTime(LocalDateTime.now());
            partMapper.updateById(part);
        }
    }

    /* ---------------- 库存操作 ---------------- */

    /** 入库 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> stockIn(Long partId, int quantity, String remark) {
        Guard.require("WAREHOUSE", "ADMIN");
        if (quantity <= 0) {
            throw new BizException(400, "入库数量必须大于 0");
        }
        Part part = mustGet(partId);
        int before = part.getStock() == null ? 0 : part.getStock();
        Part patch = new Part();
        patch.setId(partId);
        patch.setStock(before + quantity);
        patch.setUpdateTime(LocalDateTime.now());
        partMapper.updateById(patch);
        repairService.writeStockLog(partId, 1, quantity, before, before + quantity,
                LoginUser.id(), null, remark == null ? "备件入库" : remark);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("stock", before + quantity);
        return r;
    }

    /** 盘点：以实盘数覆盖账面库存，差异写流水 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> stocktake(Long partId, int realStock, String remark) {
        Guard.require("WAREHOUSE", "ADMIN");
        if (realStock < 0) {
            throw new BizException(400, "实盘数量不能为负");
        }
        Part part = mustGet(partId);
        int before = part.getStock() == null ? 0 : part.getStock();
        int diff = realStock - before;
        Part patch = new Part();
        patch.setId(partId);
        patch.setStock(realStock);
        patch.setUpdateTime(LocalDateTime.now());
        partMapper.updateById(patch);
        repairService.writeStockLog(partId, 3, diff, before, realStock,
                LoginUser.id(), null, remark == null ? "库存盘点" : remark);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("before", before);
        r.put("after", realStock);
        r.put("diff", diff);
        return r;
    }

    /**
     * 领用备件（需求文档 5.3 POST /api/part/use）
     * 规则：报价未确认（工单不在维修中）不可领用；库存不足不可领用。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> use(Long orderId, Long partId, int quantity) {
        Guard.require("TECHNICIAN", "ADMIN");
        if (quantity <= 0) {
            throw new BizException(400, "领用数量必须大于 0");
        }
        RepairOrder o = repairService.mustGet(orderId);
        if (o.getStatus() != 4) {
            throw new BizException(400, "客户确认报价后才能领用备件");
        }
        var tech = repairService.techOfCurrentUser();
        if (tech != null && !tech.getId().equals(o.getTechnicianId())) {
            throw new BizException(403, "该工单未派给你，不能领用备件");
        }
        Part part = mustGet(partId);
        int stock = part.getStock() == null ? 0 : part.getStock();
        if (stock < quantity) {
            throw new BizException(400, part.getName() + " 库存不足（现有 " + stock
                    + " " + part.getUnit() + "），请先入库或改约");
        }

        Part patch = new Part();
        patch.setId(partId);
        patch.setStock(stock - quantity);
        patch.setUpdateTime(LocalDateTime.now());
        partMapper.updateById(patch);
        repairService.writeStockLog(partId, 2, -quantity, stock, stock - quantity,
                LoginUser.id(), orderId, "工单 " + o.getOrderNo() + " 领用");

        PartUsage u = new PartUsage();
        u.setOrderId(orderId);
        u.setPartId(partId);
        u.setQuantity(quantity);
        u.setTechnicianId(tech == null ? o.getTechnicianId() : tech.getId());
        u.setUnitPrice(part.getPrice());
        u.setUseTime(LocalDateTime.now());
        usageMapper.insert(u);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("usageId", u.getId());
        r.put("stock", stock - quantity);
        r.put("partName", part.getName());
        return r;
    }

    /* ---------------- 流水查询 ---------------- */

    public Page<Map<String, Object>> usages(int page, int size, Long orderId, Long technicianId) {
        LambdaQueryWrapper<PartUsage> w = new LambdaQueryWrapper<>();
        if (orderId != null) {
            w.eq(PartUsage::getOrderId, orderId);
        }
        if (technicianId != null) {
            w.eq(PartUsage::getTechnicianId, technicianId);
        }
        w.orderByDesc(PartUsage::getId);
        Page<PartUsage> p = usageMapper.selectPage(new Page<>(page, size), w);
        Page<Map<String, Object>> out = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PartUsage u : p.getRecords()) {
            Part part = partMapper.selectById(u.getPartId());
            RepairOrder o = null;
            try {
                o = repairService.mustGet(u.getOrderId());
            } catch (Exception ignored) {
                // 工单被删除时仍要能看流水
            }
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", u.getId());
            r.put("orderId", u.getOrderId());
            r.put("orderNo", o == null ? "—" : o.getOrderNo());
            r.put("applianceType", o == null ? "—" : o.getApplianceType());
            r.put("partName", part == null ? "—" : part.getName());
            r.put("model", part == null ? "" : part.getModel());
            r.put("unit", part == null ? "" : part.getUnit());
            r.put("quantity", u.getQuantity());
            r.put("unitPrice", u.getUnitPrice());
            r.put("amount", u.getUnitPrice() == null ? null
                    : u.getUnitPrice().multiply(BigDecimal.valueOf(u.getQuantity())));
            r.put("technicianId", u.getTechnicianId());
            r.put("technicianName", repairService.nameOfTech(u.getTechnicianId()));
            r.put("useTime", u.getUseTime());
            rows.add(r);
        }
        out.setRecords(rows);
        return out;
    }

    public Page<Map<String, Object>> logs(int page, int size, Integer type) {
        LambdaQueryWrapper<PartStockLog> w = new LambdaQueryWrapper<>();
        if (type != null && type > 0) {
            w.eq(PartStockLog::getType, type);
        }
        w.orderByDesc(PartStockLog::getId);
        Page<PartStockLog> p = stockLogMapper.selectPage(new Page<>(page, size), w);
        Page<Map<String, Object>> out = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PartStockLog log : p.getRecords()) {
            Part part = partMapper.selectById(log.getPartId());
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", log.getId());
            r.put("partId", log.getPartId());
            r.put("partName", part == null ? "—" : part.getName());
            r.put("model", part == null ? "" : part.getModel());
            r.put("type", log.getType());
            r.put("quantity", log.getQuantity());
            r.put("beforeStock", log.getBeforeStock());
            r.put("afterStock", log.getAfterStock());
            r.put("orderId", log.getOrderId());
            r.put("remark", log.getRemark());
            r.put("operatorId", log.getOperatorId());
            r.put("createTime", log.getCreateTime());
            rows.add(r);
        }
        out.setRecords(rows);
        return out;
    }

    /** 低库存清单（仓库看板用） */
    public List<Map<String, Object>> lowStock() {
        List<Part> list = partMapper.selectList(new LambdaQueryWrapper<Part>()
                .apply("stock <= safety_stock").orderByAsc(Part::getStock));
        List<Map<String, Object>> rows = new ArrayList<>();
        list.forEach(p -> rows.add(row(p)));
        return rows;
    }

    private Part mustGet(Long id) {
        Part part = partMapper.selectById(id);
        if (part == null) {
            throw new BizException(404, "备件不存在");
        }
        return part;
    }
}
