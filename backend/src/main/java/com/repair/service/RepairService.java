package com.repair.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.repair.common.BizException;
import com.repair.common.Guard;
import com.repair.common.LoginUser;
import com.repair.common.NoGen;
import com.repair.entity.Part;
import com.repair.entity.PartStockLog;
import com.repair.entity.PartUsage;
import com.repair.entity.PriceItem;
import com.repair.entity.Quote;
import com.repair.entity.RepairOrder;
import com.repair.entity.Technician;
import com.repair.mapper.PartMapper;
import com.repair.mapper.PartStockLogMapper;
import com.repair.mapper.PartUsageMapper;
import com.repair.mapper.PriceItemMapper;
import com.repair.mapper.QuoteMapper;
import com.repair.mapper.RepairOrderMapper;
import com.repair.mapper.TechnicianMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 维修工单服务：报修 → 派单 → 上门 → 报价 → 维修 → 完工 → 支付 → 回访
 *
 * 状态机集中在这里实现（需求文档 4.4 的 status 注释 + 3.4 关键业务规则）：
 *   0 待派 → 1 已派 → 2 已上门 → 3 已报价 → 4 维修中 → 5 已完成
 *   任意未完成状态可 → 6 已取消
 *
 * 硬性规则：
 * 1) 报价未确认不可施工与领用备件（confirmStatus=1 才把工单推进到 4 维修中）
 * 2) 备件库存不足不可领用（PartService 校验）
 * 3) 同一设备 7 天内同故障返修免收上门费（reworkFlag=1，visitFee=0）
 * 4) 紧急工单 2 小时内未接单自动改派（autoReassign 在调度每次查询时惰性执行）
 */
@Service
public class RepairService {

    /** 标准上门费，返修单免收（需求文档 3.4 规则 3） */
    public static final BigDecimal VISIT_FEE = new BigDecimal("30.00");

    /** 紧急工单改派时限（小时） */
    public static final int URGENT_HOURS = 2;

    @Resource
    private RepairOrderMapper orderMapper;
    @Resource
    private TechnicianMapper technicianMapper;
    @Resource
    private QuoteMapper quoteMapper;
    @Resource
    private PartUsageMapper usageMapper;
    @Resource
    private PartMapper partMapper;
    @Resource
    private PartStockLogMapper stockLogMapper;
    @Resource
    private PriceItemMapper priceItemMapper;
    @Resource
    private com.repair.mapper.SysUserMapper userMapper;

    /* ---------------- 查询 ---------------- */

    /**
     * 工单分页
     * scope：mine（客户本人）/ pool（待派单池）/ tech（师傅本人）/ all（调度与管理员）
     */
    public Page<Map<String, Object>> page(int page, int size, Integer status, String keyword,
                                          Integer priority, String scope, String applianceType) {
        autoReassign();
        LambdaQueryWrapper<RepairOrder> w = new LambdaQueryWrapper<>();
        String role = LoginUser.role();
        if ("mine".equals(scope) || "CUSTOMER".equals(role)) {
            w.eq(RepairOrder::getCustomerId, LoginUser.id());
        } else if ("tech".equals(scope) || "TECHNICIAN".equals(role)) {
            Technician t = techOfCurrentUser();
            if (t == null) {
                throw new BizException(403, "当前账号未绑定维修师傅档案");
            }
            w.eq(RepairOrder::getTechnicianId, t.getId());
        } else if ("pool".equals(scope)) {
            w.eq(RepairOrder::getStatus, 0);
        }
        if (status != null && status >= 0) {
            w.eq(RepairOrder::getStatus, status);
        }
        if (priority != null && priority > 0) {
            w.eq(RepairOrder::getPriority, priority);
        }
        if (applianceType != null && !applianceType.isBlank()) {
            w.eq(RepairOrder::getApplianceType, applianceType);
        }
        if (keyword != null && !keyword.isBlank()) {
            w.and(x -> x.like(RepairOrder::getOrderNo, keyword)
                    .or().like(RepairOrder::getFaultDesc, keyword)
                    .or().like(RepairOrder::getContactName, keyword)
                    .or().like(RepairOrder::getAddress, keyword));
        }
        // 紧急工单置顶，其次按报修时间倒序（需求文档 3.1 紧急插队）
        w.orderByDesc(RepairOrder::getPriority).orderByDesc(RepairOrder::getCreateTime);

        Page<RepairOrder> p = orderMapper.selectPage(new Page<>(page, size), w);
        Page<Map<String, Object>> out = new Page<>(p.getCurrent(), p.getSize(), p.getTotal());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (RepairOrder o : p.getRecords()) {
            rows.add(row(o));
        }
        out.setRecords(rows);
        return out;
    }

    /** 列表行：拼客户名、师傅名、报价合计，避免前端二次请求 */
    public Map<String, Object> row(RepairOrder o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("orderNo", o.getOrderNo());
        m.put("customerId", o.getCustomerId());
        m.put("customerName", nameOfUser(o.getCustomerId()));
        m.put("applianceType", o.getApplianceType());
        m.put("faultDesc", o.getFaultDesc());
        m.put("images", parseImages(o.getImages()));
        m.put("address", o.getAddress());
        m.put("contactName", o.getContactName());
        m.put("contactPhone", o.getContactPhone());
        m.put("priority", o.getPriority());
        m.put("status", o.getStatus());
        m.put("technicianId", o.getTechnicianId());
        m.put("technicianName", nameOfTech(o.getTechnicianId()));
        m.put("payAmount", o.getPayAmount());
        m.put("payStatus", o.getPayStatus());
        m.put("revisitStatus", o.getRevisitStatus());
        m.put("revisitScore", o.getRevisitScore());
        m.put("reworkFlag", o.getReworkFlag());
        m.put("dispatchTime", o.getDispatchTime());
        m.put("arriveTime", o.getArriveTime());
        m.put("finishTime", o.getFinishTime());
        m.put("createTime", o.getCreateTime());
        Quote q = quoteMapper.selectOne(new LambdaQueryWrapper<Quote>()
                .eq(Quote::getOrderId, o.getId()).orderByDesc(Quote::getId).last("limit 1"));
        m.put("quoteTotal", q == null ? null : q.getTotal());
        m.put("quoteStatus", q == null ? null : q.getConfirmStatus());
        return m;
    }

    /** 详情：工单 + 客户 + 师傅 + 报价 + 备件领用 + 可选价目项 */
    public Map<String, Object> detail(Long id) {
        RepairOrder o = orderMapper.selectById(id);
        if (o == null) {
            throw new BizException(404, "工单不存在");
        }
        checkReadable(o);
        Map<String, Object> m = row(o);
        m.put("finishImages", parseImages(o.getFinishImages()));
        m.put("signature", o.getSignature());
        m.put("arriveLocation", o.getArriveLocation());
        m.put("cancelReason", o.getCancelReason());
        m.put("revisitTime", o.getRevisitTime());
        m.put("revisitRemark", o.getRevisitRemark());
        m.put("sourceOrderId", o.getSourceOrderId());

        Quote q = quoteMapper.selectOne(new LambdaQueryWrapper<Quote>()
                .eq(Quote::getOrderId, id).orderByDesc(Quote::getId).last("limit 1"));
        m.put("quote", q);
        m.put("priceItems", priceItemMapper.selectList(new LambdaQueryWrapper<PriceItem>()
                .eq(PriceItem::getEnabled, 1)
                .eq(PriceItem::getApplianceType, o.getApplianceType())));

        List<PartUsage> usages = usageMapper.selectList(new LambdaQueryWrapper<PartUsage>()
                .eq(PartUsage::getOrderId, id).orderByAsc(PartUsage::getId));
        List<Map<String, Object>> usageRows = new ArrayList<>();
        for (PartUsage u : usages) {
            Part part = partMapper.selectById(u.getPartId());
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", u.getId());
            r.put("partId", u.getPartId());
            r.put("partName", part == null ? "已删除备件" : part.getName());
            r.put("model", part == null ? "" : part.getModel());
            r.put("unit", part == null ? "" : part.getUnit());
            r.put("quantity", u.getQuantity());
            r.put("unitPrice", u.getUnitPrice());
            r.put("amount", u.getUnitPrice() == null ? null
                    : u.getUnitPrice().multiply(BigDecimal.valueOf(u.getQuantity())));
            r.put("useTime", u.getUseTime());
            r.put("technicianId", u.getTechnicianId());
            usageRows.add(r);
        }
        m.put("usages", usageRows);
        return m;
    }

    /* ---------------- 客户报修 ---------------- */

    /** 提交报修（需求文档 5.3 POST /api/repair） */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> create(Long customerId, String applianceType, String faultDesc, List<String> images,
                                      String address, String contactName, String contactPhone,
                                      Integer priority, Long sourceOrderId) {
        Guard.requireOrAdmin("CUSTOMER");
        if (applianceType == null || applianceType.isBlank()) {
            throw new BizException(400, "请选择设备类型");
        }
        if (faultDesc == null || faultDesc.trim().length() < 5) {
            throw new BizException(400, "故障描述至少 5 个字，便于师傅提前备件");
        }
        if (address == null || address.isBlank()) {
            throw new BizException(400, "请填写上门地址");
        }
        if (images == null || images.isEmpty()) {
            throw new BizException(400, "请至少上传一张故障照片");
        }

        RepairOrder o = new RepairOrder();
        o.setOrderNo(NoGen.work());
        o.setCustomerId(customerId);
        o.setApplianceType(applianceType);
        o.setFaultDesc(faultDesc.trim());
        o.setImages(JSON.toJSONString(images));
        o.setAddress(address);
        o.setContactName(contactName == null || contactName.isBlank() ? nameOfUser(customerId) : contactName);
        o.setContactPhone(contactPhone);
        o.setPriority(priority == null ? 1 : Math.min(Math.max(priority, 1), 3));
        o.setStatus(0);
        o.setPayStatus(0);
        o.setRevisitStatus(0);
        o.setReworkFlag(0);

        // 返修：同一设备 7 天内同故障免上门费（需求文档 3.4 规则 3）
        if (sourceOrderId != null) {
            RepairOrder src = orderMapper.selectById(sourceOrderId);
            if (src == null || !src.getCustomerId().equals(customerId)) {
                throw new BizException(400, "返修来源工单不存在");
            }
            if (src.getFinishTime() == null || Duration.between(src.getFinishTime(), LocalDateTime.now()).toDays() > 7) {
                throw new BizException(400, "已超过 7 天返修期限，请按新工单报修");
            }
            if (!src.getApplianceType().equals(applianceType)) {
                throw new BizException(400, "返修设备类型须与原工单一致");
            }
            o.setReworkFlag(1);
            o.setSourceOrderId(sourceOrderId);
        }
        o.setCreateTime(LocalDateTime.now());
        o.setUpdateTime(LocalDateTime.now());
        o.setDeleted(0);
        orderMapper.insert(o);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", o.getId());
        r.put("orderNo", o.getOrderNo());
        return r;
    }

    /* ---------------- 调度派单 ---------------- */

    /** 派单 / 改派（需求文档 5.3 PUT /api/repair/{id}/assign） */
    @Transactional(rollbackFor = Exception.class)
    public void assign(Long id, Long technicianId) {
        Guard.requireOrAdmin("DISPATCHER");
        RepairOrder o = mustGet(id);
        if (o.getStatus() != 0 && o.getStatus() != 1) {
            throw new BizException(400, "当前状态不可派单，已完成或已上门的工单不能改派");
        }
        Technician t = technicianMapper.selectById(technicianId);
        if (t == null) {
            throw new BizException(404, "维修师傅不存在");
        }
        if (t.getOnDuty() != null && t.getOnDuty() == 0) {
            throw new BizException(400, t.getName() + " 当前休假，请选择在岗师傅");
        }
        RepairOrder patch = new RepairOrder();
        patch.setId(id);
        patch.setTechnicianId(technicianId);
        patch.setStatus(1);
        patch.setDispatchTime(LocalDateTime.now());
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);
    }

    /**
     * 紧急工单 2 小时未接单自动改派（需求文档 3.4 规则 4）
     * 采用惰性触发：调度每次拉列表 / 看板时顺带执行，避免额外引入定时任务依赖。
     */
    public int autoReassign() {
        List<RepairOrder> list = orderMapper.selectList(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getPriority, 3)
                .eq(RepairOrder::getStatus, 1));
        int n = 0;
        LocalDateTime deadline = LocalDateTime.now().minusHours(URGENT_HOURS);
        for (RepairOrder o : list) {
            if (o.getDispatchTime() != null && o.getDispatchTime().isBefore(deadline)) {
                RepairOrder patch = new RepairOrder();
                patch.setId(o.getId());
                patch.setTechnicianId(null);
                patch.setStatus(0);
                patch.setDispatchTime(null);
                patch.setCancelReason("紧急工单超 2 小时未接单，系统自动退回派单池");
                patch.setUpdateTime(LocalDateTime.now());
                orderMapper.update(patch, new LambdaQueryWrapper<RepairOrder>()
                        .eq(RepairOrder::getId, o.getId()));
                n++;
            }
        }
        return n;
    }

    /* ---------------- 现场作业 ---------------- */

    /** 上门签到（需求文档 3.2） */
    public void arrive(Long id, String location) {
        Guard.requireOrAdmin("TECHNICIAN");
        RepairOrder o = mustGet(id);
        checkTechOwner(o);
        if (o.getStatus() != 1) {
            throw new BizException(400, "只有已派单的工单可以签到");
        }
        RepairOrder patch = new RepairOrder();
        patch.setId(id);
        patch.setStatus(2);
        patch.setArriveTime(LocalDateTime.now());
        patch.setArriveLocation(location == null || location.isBlank() ? "定位未开启" : location);
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);
    }

    /** 完工（需求文档 5.3 PUT /api/repair/{id}/finish）：必须报价已确认 */
    @Transactional(rollbackFor = Exception.class)
    public void finish(Long id, List<String> images, String signature) {
        Guard.requireOrAdmin("TECHNICIAN");
        RepairOrder o = mustGet(id);
        checkTechOwner(o);
        if (o.getStatus() != 4) {
            throw new BizException(400, "只有维修中的工单可以完工，请先确认报价并领用备件");
        }
        if (images == null || images.isEmpty()) {
            throw new BizException(400, "请上传完工照片");
        }
        Quote q = quoteMapper.selectOne(new LambdaQueryWrapper<Quote>()
                .eq(Quote::getOrderId, id).orderByDesc(Quote::getId).last("limit 1"));
        if (q == null || q.getConfirmStatus() == null || q.getConfirmStatus() != 1) {
            throw new BizException(400, "客户尚未确认报价，不能完工");
        }

        // 备件费以实际领用为准，回写到报价，避免报价与库存两张皮
        BigDecimal partsFee = actualPartsFee(id);
        RepairOrder patch = new RepairOrder();
        patch.setId(id);
        patch.setStatus(5);
        patch.setFinishTime(LocalDateTime.now());
        patch.setFinishImages(JSON.toJSONString(images));
        patch.setSignature(signature);
        patch.setPayAmount(q.getLaborFee().add(partsFee));
        patch.setPayStatus(1);
        patch.setRevisitStatus(0);
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);

        Quote qp = new Quote();
        qp.setId(q.getId());
        qp.setPartsFee(partsFee);
        qp.setTotal(q.getLaborFee().add(partsFee));
        quoteMapper.updateById(qp);

        // 累计完成单量，评分由回访维护
        if (o.getTechnicianId() != null) {
            Technician t = technicianMapper.selectById(o.getTechnicianId());
            if (t != null) {
                Technician tp = new Technician();
                tp.setId(t.getId());
                tp.setFinishCount((t.getFinishCount() == null ? 0 : t.getFinishCount()) + 1);
                tp.setUpdateTime(LocalDateTime.now());
                technicianMapper.updateById(tp);
            }
        }
    }

    /** 客户支付（演示环境直接置为已支付） */
    public void pay(Long id) {
        RepairOrder o = mustGet(id);
        if (!o.getCustomerId().equals(LoginUser.id()) && !Guard.isAdmin()) {
            throw new BizException(403, "只能支付本人的工单");
        }
        if (o.getStatus() != 5) {
            throw new BizException(400, "工单尚未完工，不能支付");
        }
        RepairOrder patch = new RepairOrder();
        patch.setId(id);
        patch.setPayStatus(1);
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);
    }

    /** 取消工单：已领用备件需退回库存 */
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id, String reason) {
        RepairOrder o = mustGet(id);
        boolean owner = o.getCustomerId().equals(LoginUser.id());
        if (!owner && !"DISPATCHER".equals(LoginUser.role()) && !Guard.isAdmin()) {
            throw new BizException(403, "无权取消该工单");
        }
        if (o.getStatus() == 5) {
            throw new BizException(400, "已完成的工单不能取消，请走返修流程");
        }
        List<PartUsage> usages = usageMapper.selectList(new LambdaQueryWrapper<PartUsage>()
                .eq(PartUsage::getOrderId, id));
        for (PartUsage u : usages) {
            Part part = partMapper.selectById(u.getPartId());
            if (part == null) {
                continue;
            }
            int before = part.getStock() == null ? 0 : part.getStock();
            Part pp = new Part();
            pp.setId(part.getId());
            pp.setStock(before + u.getQuantity());
            pp.setUpdateTime(LocalDateTime.now());
            partMapper.updateById(pp);
            writeStockLog(part.getId(), 1, u.getQuantity(), before, before + u.getQuantity(),
                    LoginUser.id(), id, "工单取消退回备件");
        }
        RepairOrder patch = new RepairOrder();
        patch.setId(id);
        patch.setStatus(6);
        patch.setCancelReason(reason == null ? "用户取消" : reason);
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);
    }

    /** 48 小时内回访（需求文档 3.3） */
    public void revisit(Long id, Integer score, String remark) {
        Guard.require("DISPATCHER", "ADMIN");
        RepairOrder o = mustGet(id);
        if (o.getStatus() != 5) {
            throw new BizException(400, "只有已完成的工单需要回访");
        }
        RepairOrder patch = new RepairOrder();
        patch.setId(id);
        patch.setRevisitStatus(1);
        patch.setRevisitTime(LocalDateTime.now());
        patch.setRevisitScore(score == null ? 5 : Math.min(Math.max(score, 1), 5));
        patch.setRevisitRemark(remark);
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);

        // 回访评分滚动更新师傅评分（简单加权：老评分 * 0.8 + 新评分 * 0.2）
        if (o.getTechnicianId() != null && score != null) {
            Technician t = technicianMapper.selectById(o.getTechnicianId());
            if (t != null) {
                BigDecimal old = t.getRating() == null ? new BigDecimal("5.00") : t.getRating();
                BigDecimal now = old.multiply(new BigDecimal("0.8"))
                        .add(BigDecimal.valueOf(score).multiply(new BigDecimal("0.2")))
                        .setScale(2, java.math.RoundingMode.HALF_UP);
                Technician tp = new Technician();
                tp.setId(t.getId());
                tp.setRating(now);
                tp.setUpdateTime(LocalDateTime.now());
                technicianMapper.updateById(tp);
            }
        }
    }

    /* ---------------- 内部工具 ---------------- */

    public RepairOrder mustGet(Long id) {
        RepairOrder o = orderMapper.selectById(id);
        if (o == null) {
            throw new BizException(404, "工单不存在");
        }
        return o;
    }

    /** 数据归属校验：客户只能看自己的，师傅只能看派给自己的 */
    private void checkReadable(RepairOrder o) {
        String role = LoginUser.role();
        if (Guard.isAdmin() || "DISPATCHER".equals(role) || "WAREHOUSE".equals(role)) {
            return;
        }
        if ("CUSTOMER".equals(role) && o.getCustomerId().equals(LoginUser.id())) {
            return;
        }
        if ("TECHNICIAN".equals(role)) {
            Technician t = techOfCurrentUser();
            if (t != null && t.getId().equals(o.getTechnicianId())) {
                return;
            }
        }
        throw new BizException(403, "无权查看该工单");
    }

    private void checkTechOwner(RepairOrder o) {
        Technician t = techOfCurrentUser();
        if (t == null) {
            throw new BizException(403, "当前账号未绑定维修师傅档案");
        }
        if (!t.getId().equals(o.getTechnicianId())) {
            throw new BizException(403, "该工单未派给你，不能操作");
        }
    }

    public Technician techOfCurrentUser() {
        return technicianMapper.selectOne(new LambdaQueryWrapper<Technician>()
                .eq(Technician::getUserId, LoginUser.id()).last("limit 1"));
    }

    public String nameOfUser(Long userId) {
        if (userId == null) {
            return "—";
        }
        com.repair.entity.SysUser u = userMapper.selectById(userId);
        return u == null ? "—" : (u.getRealName() == null ? u.getUsername() : u.getRealName());
    }

    public String nameOfTech(Long techId) {
        if (techId == null) {
            return "待分配";
        }
        Technician t = technicianMapper.selectById(techId);
        return t == null ? "—" : t.getName();
    }

    @SuppressWarnings("unchecked")
    private List<String> parseImages(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return JSON.parseArray(json, String.class);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private BigDecimal actualPartsFee(Long orderId) {
        List<PartUsage> usages = usageMapper.selectList(new LambdaQueryWrapper<PartUsage>()
                .eq(PartUsage::getOrderId, orderId));
        BigDecimal sum = BigDecimal.ZERO;
        for (PartUsage u : usages) {
            if (u.getUnitPrice() != null) {
                sum = sum.add(u.getUnitPrice().multiply(BigDecimal.valueOf(u.getQuantity())));
            }
        }
        return sum.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    public void writeStockLog(Long partId, int type, int quantity, int before, int after,
                              Long operatorId, Long orderId, String remark) {
        PartStockLog log = new PartStockLog();
        log.setPartId(partId);
        log.setType(type);
        log.setQuantity(quantity);
        log.setBeforeStock(before);
        log.setAfterStock(after);
        log.setOperatorId(operatorId);
        log.setOrderId(orderId);
        log.setRemark(remark);
        log.setCreateTime(LocalDateTime.now());
        stockLogMapper.insert(log);
    }
}
