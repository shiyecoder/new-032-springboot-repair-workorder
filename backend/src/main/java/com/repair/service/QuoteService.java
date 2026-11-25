package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.common.BizException;
import com.repair.common.Guard;
import com.repair.common.LoginUser;
import com.repair.entity.Part;
import com.repair.entity.PriceItem;
import com.repair.entity.Quote;
import com.repair.entity.RepairOrder;
import com.repair.mapper.PartMapper;
import com.repair.mapper.PriceItemMapper;
import com.repair.mapper.QuoteMapper;
import com.repair.mapper.RepairOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 报价服务：师傅现场检测后提交，客户确认后才可施工
 * 需求文档 3.4 规则 1：报价未确认不可施工与领用备件 —— 本服务把确认动作作为
 * 工单从「3 已报价」推进到「4 维修中」的唯一入口。
 */
@Service
public class QuoteService {

    @Resource
    private QuoteMapper quoteMapper;
    @Resource
    private RepairOrderMapper orderMapper;
    @Resource
    private PriceItemMapper priceItemMapper;
    @Resource
    private PartMapper partMapper;
    @Resource
    private RepairService repairService;

    /**
     * 提交报价（需求文档 5.3 POST /api/quote）
     *
     * @param items    标准价目表勾选项 id
     * @param laborFee 手工填写的额外人工费（可空）
     * @param parts    预计更换备件 [{partId, quantity}]
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submit(Long orderId, List<Long> items, BigDecimal laborFee,
                                      List<Map<String, Object>> parts, String remark) {
        Guard.requireOrAdmin("TECHNICIAN");
        RepairOrder o = repairService.mustGet(orderId);
        var tech = repairService.techOfCurrentUser();
        if (tech == null || !tech.getId().equals(o.getTechnicianId())) {
            throw new BizException(403, "该工单未派给你，不能报价");
        }
        if (o.getStatus() != 2 && o.getStatus() != 3) {
            throw new BizException(400, "请先上门签到，再提交报价");
        }

        // 人工费 = 上门费 + 标准价目勾选合计 + 手工补充
        BigDecimal visitFee = o.getReworkFlag() != null && o.getReworkFlag() == 1
                ? BigDecimal.ZERO : RepairService.VISIT_FEE;
        BigDecimal itemSum = BigDecimal.ZERO;
        if (items != null) {
            for (Long itemId : items) {
                PriceItem pi = priceItemMapper.selectById(itemId);
                if (pi != null && pi.getPrice() != null) {
                    itemSum = itemSum.add(pi.getPrice());
                }
            }
        }
        BigDecimal extra = laborFee == null ? BigDecimal.ZERO : laborFee;
        BigDecimal labor = visitFee.add(itemSum).add(extra).setScale(2, RoundingMode.HALF_UP);

        // 备件费按当前售价预估，实际领用后由完工接口按实际用量回写
        BigDecimal partsFee = BigDecimal.ZERO;
        if (parts != null) {
            for (Map<String, Object> p : parts) {
                Long partId = p.get("partId") == null ? null : Long.valueOf(String.valueOf(p.get("partId")));
                int qty = p.get("quantity") == null ? 1 : Integer.parseInt(String.valueOf(p.get("quantity")));
                Part part = partId == null ? null : partMapper.selectById(partId);
                if (part != null && part.getPrice() != null) {
                    partsFee = partsFee.add(part.getPrice().multiply(BigDecimal.valueOf(Math.max(qty, 1))));
                }
            }
        }
        partsFee = partsFee.setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = labor.add(partsFee);

        Quote last = quoteMapper.selectOne(new LambdaQueryWrapper<Quote>()
                .eq(Quote::getOrderId, orderId).orderByDesc(Quote::getId).last("limit 1"));

        Quote q;
        if (last != null && last.getConfirmStatus() != null && last.getConfirmStatus() == 1) {
            throw new BizException(400, "客户已确认报价，如需调整请先与调度联系");
        }
        if (last != null) {
            q = last;
            q.setLaborFee(labor);
            q.setPartsFee(partsFee);
            q.setTotal(total);
            q.setVisitFee(visitFee);
            q.setConfirmStatus(0);
            q.setConfirmTime(null);
            q.setRemark(remark);
            q.setTechnicianId(tech.getId());
            q.setUpdateTime(LocalDateTime.now());
            quoteMapper.updateById(q);
        } else {
            q = new Quote();
            q.setOrderId(orderId);
            q.setLaborFee(labor);
            q.setPartsFee(partsFee);
            q.setTotal(total);
            q.setVisitFee(visitFee);
            q.setConfirmStatus(0);
            q.setRemark(remark);
            q.setTechnicianId(tech.getId());
            q.setCreateTime(LocalDateTime.now());
            q.setUpdateTime(LocalDateTime.now());
            q.setDeleted(0);
            quoteMapper.insert(q);
        }

        RepairOrder patch = new RepairOrder();
        patch.setId(orderId);
        patch.setStatus(3);
        patch.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(patch);

        Map<String, Object> r = new java.util.LinkedHashMap<>();
        r.put("quoteId", q.getId());
        r.put("laborFee", labor);
        r.put("partsFee", partsFee);
        r.put("total", total);
        r.put("visitFee", visitFee);
        return r;
    }

    /** 客户确认 / 拒绝报价（需求文档 5.3 PUT /api/quote/{id}/confirm） */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> confirm(Long id, boolean pass) {
        Quote q = quoteMapper.selectById(id);
        if (q == null) {
            throw new BizException(404, "报价不存在");
        }
        RepairOrder o = repairService.mustGet(q.getOrderId());
        if (!o.getCustomerId().equals(LoginUser.id()) && !Guard.isAdmin()) {
            throw new BizException(403, "只有本单客户可以确认报价");
        }
        if (q.getConfirmStatus() != null && q.getConfirmStatus() == 1) {
            throw new BizException(400, "该报价已确认，请勿重复操作");
        }

        Quote patch = new Quote();
        patch.setId(id);
        patch.setConfirmStatus(pass ? 1 : 2);
        patch.setConfirmTime(LocalDateTime.now());
        patch.setUpdateTime(LocalDateTime.now());
        quoteMapper.updateById(patch);

        RepairOrder op = new RepairOrder();
        op.setId(o.getId());
        // 确认后进入维修中，师傅才能领备件与完工；拒绝则停留在已报价，等待重新报价
        op.setStatus(pass ? 4 : 3);
        op.setUpdateTime(LocalDateTime.now());
        orderMapper.updateById(op);

        Map<String, Object> r = new java.util.LinkedHashMap<>();
        r.put("orderStatus", op.getStatus());
        r.put("confirmStatus", patch.getConfirmStatus());
        r.put("message", pass ? "报价已确认，师傅可以开始维修" : "已拒绝报价，等待师傅重新报价");
        return r;
    }

    /** 按工单取最新报价 */
    public Quote byOrder(Long orderId) {
        return quoteMapper.selectOne(new LambdaQueryWrapper<Quote>()
                .eq(Quote::getOrderId, orderId).orderByDesc(Quote::getId).last("limit 1"));
    }
}
