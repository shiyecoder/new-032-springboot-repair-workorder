package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.repair.common.BizException;
import com.repair.common.LoginUser;
import com.repair.entity.Part;
import com.repair.entity.PartUsage;
import com.repair.entity.RepairOrder;
import com.repair.entity.Technician;
import com.repair.mapper.PartMapper;
import com.repair.mapper.PartUsageMapper;
import com.repair.mapper.RepairOrderMapper;
import com.repair.mapper.TechnicianMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计服务：平台总览、调度看板、师傅看板、仓库看板、客户首页
 *
 * 看板接口一次返回前端一屏所需的全部数据，避免首页发十几个请求。
 * 复杂聚合直接写 SQL（GROUP BY），不把全表拉到内存里再算。
 */
@Service
public class StatService {

    @Resource
    private RepairOrderMapper orderMapper;
    @Resource
    private TechnicianMapper technicianMapper;
    @Resource
    private PartMapper partMapper;
    @Resource
    private PartUsageMapper usageMapper;
    @Resource
    private RepairService repairService;

    /** 平台总览（管理员） */
    public Map<String, Object> overview() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orderTotal", orderMapper.selectCount(null));
        m.put("finishedTotal", countStatus(5));
        m.put("pendingTotal", countStatus(0));
        m.put("runningTotal", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .in(RepairOrder::getStatus, 1, 2, 3, 4)));
        m.put("technicianTotal", technicianMapper.selectCount(null));
        m.put("partTotal", partMapper.selectCount(null));
        m.put("lowStockTotal", partMapper.selectCount(new LambdaQueryWrapper<Part>()
                .apply("stock <= safety_stock")));

        // 营收：已完成工单实收合计（近 6 个月）
        QueryWrapper<RepairOrder> revenue = new QueryWrapper<>();
        revenue.select("IFNULL(SUM(pay_amount),0) AS amount")
                .eq("status", 5).eq("deleted", 0)
                .ge("create_time", LocalDate.now().withDayOfMonth(1).minusMonths(5).atStartOfDay());
        List<Map<String, Object>> rev = orderMapper.selectMaps(revenue);
        m.put("revenue", rev.isEmpty() ? 0 : rev.get(0).get("amount"));

        m.put("statusDist", statusDist());
        m.put("applianceDist", applianceDist());
        m.put("monthTrend", monthTrend());
        m.put("topTechnicians", topTechnicians());
        m.put("recentOrders", recentOrders(8));
        m.put("revisitAvg", revisitAvg());
        m.put("reworkRate", reworkRate());
        return m;
    }

    /** 调度看板（需求文档 3.1） */
    public Map<String, Object> dispatcherBoard() {
        int reassigned = repairService.autoReassign();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("poolTotal", countStatus(0));
        m.put("urgentTotal", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getPriority, 3)
                .in(RepairOrder::getStatus, 0, 1, 2, 3, 4)));
        m.put("dispatchedToday", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .ge(RepairOrder::getDispatchTime, LocalDate.now().atStartOfDay())));
        m.put("runningTotal", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .in(RepairOrder::getStatus, 1, 2, 3, 4)));
        m.put("finishToday", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getStatus, 5)
                .ge(RepairOrder::getFinishTime, LocalDate.now().atStartOfDay())));
        m.put("waitRevisit", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getStatus, 5).eq(RepairOrder::getRevisitStatus, 0)));
        m.put("autoReassigned", reassigned);

        m.put("poolOrders", topByStatus(0, 6));
        m.put("urgentOrders", urgentOrders());
        m.put("technicians", technicianLoad());
        m.put("applianceDist", applianceDist());
        m.put("priorityDist", priorityDist());
        m.put("weekTrend", weekTrend());
        return m;
    }

    /** 师傅看板 */
    public Map<String, Object> technicianBoard() {
        Technician t = repairService.techOfCurrentUser();
        if (t == null) {
            throw new BizException(404, "当前账号未绑定维修师傅档案");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tech", technicianServiceRow(t));
        m.put("assignedTotal", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getTechnicianId, t.getId())));
        m.put("todayTasks", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getTechnicianId, t.getId())
                .in(RepairOrder::getStatus, 1, 2, 3, 4)));
        m.put("monthFinish", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getTechnicianId, t.getId())
                .eq(RepairOrder::getStatus, 5)
                .ge(RepairOrder::getFinishTime, LocalDate.now().withDayOfMonth(1).atStartOfDay())));
        m.put("urgentCount", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getTechnicianId, t.getId())
                .eq(RepairOrder::getPriority, 3)
                .in(RepairOrder::getStatus, 1, 2, 3, 4)));

        m.put("myOrders", orderMapper.selectList(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getTechnicianId, t.getId())
                .in(RepairOrder::getStatus, 1, 2, 3, 4)
                .orderByDesc(RepairOrder::getPriority)
                .orderByAsc(RepairOrder::getCreateTime)
                .last("limit 6")));
        m.put("statusDist", myStatusDist(t.getId()));

        // 本月领用备件 TOP5
        QueryWrapper<PartUsage> qw = new QueryWrapper<>();
        qw.select("part_id AS partId, SUM(quantity) AS qty")
                .eq("technician_id", t.getId())
                .groupBy("part_id").orderByDesc("qty").last("limit 5");
        List<Map<String, Object>> usages = usageMapper.selectMaps(qw);
        List<Map<String, Object>> parts = new ArrayList<>();
        for (Map<String, Object> u : usages) {
            Long pid = Long.valueOf(String.valueOf(u.get("partId")));
            Part p = partMapper.selectById(pid);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", p == null ? "—" : p.getName());
            row.put("qty", u.get("qty"));
            parts.add(row);
        }
        m.put("topParts", parts);
        m.put("monthTrend", myMonthTrend(t.getId()));
        return m;
    }

    /** 仓库看板（需求文档 3.3） */
    public Map<String, Object> warehouseBoard() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("skuTotal", partMapper.selectCount(null));
        m.put("lowStockTotal", partMapper.selectCount(new LambdaQueryWrapper<Part>()
                .apply("stock <= safety_stock")));
        List<Part> parts = partMapper.selectList(null);
        BigDecimal value = BigDecimal.ZERO;
        int totalStock = 0;
        for (Part p : parts) {
            int s = p.getStock() == null ? 0 : p.getStock();
            totalStock += s;
            if (p.getPrice() != null) {
                value = value.add(p.getPrice().multiply(BigDecimal.valueOf(s)));
            }
        }
        m.put("stockValue", value);
        m.put("totalStock", totalStock);
        m.put("lowStockList", lowStockRows());

        QueryWrapper<com.repair.entity.PartStockLog> in = new QueryWrapper<>();
        in.select("IFNULL(SUM(quantity),0) AS qty").eq("type", 1)
                .ge("create_time", LocalDate.now().withDayOfMonth(1).atStartOfDay());
        m.put("monthIn", oneValue(partsLogSum(in)));

        QueryWrapper<com.repair.entity.PartStockLog> out = new QueryWrapper<>();
        out.select("IFNULL(SUM(ABS(quantity)),0) AS qty").eq("type", 2)
                .ge("create_time", LocalDate.now().withDayOfMonth(1).atStartOfDay());
        m.put("monthOut", oneValue(partsLogSum(out)));

        QueryWrapper<PartUsage> top = new QueryWrapper<>();
        top.select("part_id AS partId, SUM(quantity) AS qty")
                .ge("use_time", LocalDate.now().minusDays(30).atStartOfDay())
                .groupBy("part_id").orderByDesc("qty").last("limit 6");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> u : usageMapper.selectMaps(top)) {
            Part p = partMapper.selectById(Long.valueOf(String.valueOf(u.get("partId"))));
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("name", p == null ? "—" : p.getName());
            r.put("qty", u.get("qty"));
            rows.add(r);
        }
        m.put("topUsed", rows);
        m.put("applianceStock", applianceStock());
        return m;
    }

    /** 客户首页 */
    public Map<String, Object> customerHome() {
        Long uid = LoginUser.id();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("myTotal", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getCustomerId, uid)));
        m.put("running", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getCustomerId, uid)
                .in(RepairOrder::getStatus, 0, 1, 2, 3, 4)));
        m.put("waitPay", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getCustomerId, uid)
                .eq(RepairOrder::getStatus, 5)
                .eq(RepairOrder::getPayStatus, 0)));
        m.put("finished", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getCustomerId, uid)
                .eq(RepairOrder::getStatus, 5)));
        m.put("recent", orderMapper.selectList(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getCustomerId, uid)
                .orderByDesc(RepairOrder::getCreateTime).last("limit 5")));
        m.put("statusDist", myStatusDistByCustomer(uid));
        return m;
    }

    /* ---------------- 聚合工具 ---------------- */

    private Long countStatus(int status) {
        return orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>().eq(RepairOrder::getStatus, status));
    }

    private List<Map<String, Object>> statusDist() {
        QueryWrapper<RepairOrder> qw = new QueryWrapper<>();
        qw.select("status AS name, COUNT(*) AS value").groupBy("status").orderByAsc("status");
        return orderMapper.selectMaps(qw);
    }

    private List<Map<String, Object>> applianceDist() {
        QueryWrapper<RepairOrder> qw = new QueryWrapper<>();
        qw.select("appliance_type AS name, COUNT(*) AS value")
                .groupBy("appliance_type").orderByDesc("value");
        return orderMapper.selectMaps(qw);
    }

    private List<Map<String, Object>> priorityDist() {
        QueryWrapper<RepairOrder> qw = new QueryWrapper<>();
        qw.select("priority AS name, COUNT(*) AS value").groupBy("priority").orderByAsc("priority");
        return orderMapper.selectMaps(qw);
    }

    /** 近 6 个月报修量 */
    private List<Map<String, Object>> monthTrend() {
        QueryWrapper<RepairOrder> qw = new QueryWrapper<>();
        qw.select("DATE_FORMAT(create_time,'%Y-%m') AS name, COUNT(*) AS value")
                .ge("create_time", LocalDate.now().withDayOfMonth(1).minusMonths(5).atStartOfDay())
                .groupBy("DATE_FORMAT(create_time,'%Y-%m')").orderByAsc("name");
        return orderMapper.selectMaps(qw);
    }

    /** 近 7 天报修 / 完工量 */
    private List<Map<String, Object>> weekTrend() {
        QueryWrapper<RepairOrder> qw = new QueryWrapper<>();
        qw.select("DATE_FORMAT(create_time,'%m-%d') AS name, COUNT(*) AS value")
                .ge("create_time", LocalDate.now().minusDays(6).atStartOfDay())
                .groupBy("DATE_FORMAT(create_time,'%m-%d')").orderByAsc("name");
        return orderMapper.selectMaps(qw);
    }

    private List<Map<String, Object>> topTechnicians() {
        QueryWrapper<RepairOrder> qw = new QueryWrapper<>();
        qw.select("technician_id AS techId, COUNT(*) AS value")
                .eq("status", 5).isNotNull("technician_id")
                .groupBy("technician_id").orderByDesc("value").last("limit 5");
        List<Map<String, Object>> raw = orderMapper.selectMaps(qw);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> r : raw) {
            Long id = Long.valueOf(String.valueOf(r.get("techId")));
            Technician t = technicianMapper.selectById(id);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", t == null ? "—" : t.getName());
            row.put("value", r.get("value"));
            rows.add(row);
        }
        return rows;
    }

    private List<Map<String, Object>> topByStatus(int status, int limit) {
        List<RepairOrder> list = orderMapper.selectList(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getStatus, status)
                .orderByDesc(RepairOrder::getPriority)
                .orderByAsc(RepairOrder::getCreateTime).last("limit " + limit));
        List<Map<String, Object>> rows = new ArrayList<>();
        list.forEach(o -> rows.add(repairService.row(o)));
        return rows;
    }

    private List<Map<String, Object>> urgentOrders() {
        List<RepairOrder> list = orderMapper.selectList(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getPriority, 3)
                .in(RepairOrder::getStatus, 0, 1, 2, 3, 4)
                .orderByAsc(RepairOrder::getCreateTime).last("limit 5"));
        List<Map<String, Object>> rows = new ArrayList<>();
        list.forEach(o -> rows.add(repairService.row(o)));
        return rows;
    }

    private List<Map<String, Object>> technicianLoad() {
        List<Technician> list = technicianMapper.selectList(new LambdaQueryWrapper<Technician>()
                .orderByDesc(Technician::getOnDuty).orderByDesc(Technician::getRating));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Technician t : list) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", t.getId());
            r.put("name", t.getName());
            r.put("skills", t.getSkills());
            r.put("serviceArea", t.getServiceArea());
            r.put("onDuty", t.getOnDuty());
            r.put("rating", t.getRating());
            r.put("inHand", orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                    .eq(RepairOrder::getTechnicianId, t.getId())
                    .in(RepairOrder::getStatus, 1, 2, 3, 4)));
            rows.add(r);
        }
        return rows;
    }

    private List<Map<String, Object>> recentOrders(int limit) {
        List<RepairOrder> list = orderMapper.selectList(new LambdaQueryWrapper<RepairOrder>()
                .orderByDesc(RepairOrder::getCreateTime).last("limit " + limit));
        List<Map<String, Object>> rows = new ArrayList<>();
        list.forEach(o -> rows.add(repairService.row(o)));
        return rows;
    }

    private List<Map<String, Object>> myStatusDist(Long techId) {
        QueryWrapper<RepairOrder> qw = new QueryWrapper<>();
        qw.select("status AS name, COUNT(*) AS value")
                .eq("technician_id", techId).groupBy("status").orderByAsc("status");
        return orderMapper.selectMaps(qw);
    }

    private List<Map<String, Object>> myStatusDistByCustomer(Long uid) {
        QueryWrapper<RepairOrder> qw = new QueryWrapper<>();
        qw.select("status AS name, COUNT(*) AS value")
                .eq("customer_id", uid).groupBy("status").orderByAsc("status");
        return orderMapper.selectMaps(qw);
    }

    private List<Map<String, Object>> myMonthTrend(Long techId) {
        QueryWrapper<RepairOrder> qw = new QueryWrapper<>();
        qw.select("DATE_FORMAT(finish_time,'%Y-%m') AS name, COUNT(*) AS value")
                .eq("technician_id", techId).eq("status", 5)
                .ge("finish_time", LocalDate.now().withDayOfMonth(1).minusMonths(3).atStartOfDay())
                .groupBy("DATE_FORMAT(finish_time,'%Y-%m')").orderByAsc("name");
        return orderMapper.selectMaps(qw);
    }

    private List<Map<String, Object>> lowStockRows() {
        List<Part> list = partMapper.selectList(new LambdaQueryWrapper<Part>()
                .apply("stock <= safety_stock").orderByAsc(Part::getStock).last("limit 8"));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Part p : list) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", p.getId());
            r.put("name", p.getName());
            r.put("model", p.getModel());
            r.put("stock", p.getStock());
            r.put("safetyStock", p.getSafetyStock());
            r.put("unit", p.getUnit());
            rows.add(r);
        }
        return rows;
    }

    private List<Map<String, Object>> applianceStock() {
        QueryWrapper<Part> qw = new QueryWrapper<>();
        qw.select("appliance_type AS name, IFNULL(SUM(stock),0) AS value")
                .groupBy("appliance_type").orderByDesc("value");
        return partMapper.selectMaps(qw);
    }

    private List<Map<String, Object>> partsLogSum(QueryWrapper<com.repair.entity.PartStockLog> qw) {
        return stockLogMapper.selectMaps(qw);
    }

    private Object oneValue(List<Map<String, Object>> rows) {
        if (rows.isEmpty()) {
            return 0;
        }
        return rows.get(0).values().iterator().next();
    }

    private Map<String, Object> technicianServiceRow(Technician t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("name", t.getName());
        m.put("phone", t.getPhone());
        m.put("skills", t.getSkills());
        m.put("serviceArea", t.getServiceArea());
        m.put("rating", t.getRating());
        m.put("finishCount", t.getFinishCount());
        m.put("onDuty", t.getOnDuty());
        return m;
    }

    private Double revisitAvg() {
        QueryWrapper<RepairOrder> qw = new QueryWrapper<>();
        qw.select("IFNULL(AVG(revisit_score),0) AS avg").eq("revisit_status", 1);
        List<Map<String, Object>> rows = orderMapper.selectMaps(qw);
        if (rows.isEmpty()) {
            return 0D;
        }
        Object v = rows.get(0).get("avg");
        return v == null ? 0D : Double.valueOf(String.valueOf(v));
    }

    private Double reworkRate() {
        Long total = orderMapper.selectCount(null);
        if (total == null || total == 0) {
            return 0D;
        }
        Long rework = orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getReworkFlag, 1));
        return Math.round(rework * 1000.0 / total) / 10.0;
    }

    @Resource
    private com.repair.mapper.PartStockLogMapper stockLogMapper;
}
