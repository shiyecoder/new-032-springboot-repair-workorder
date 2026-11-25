package com.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.repair.common.BizException;
import com.repair.common.Guard;
import com.repair.common.LoginUser;
import com.repair.entity.RepairOrder;
import com.repair.entity.Technician;
import com.repair.mapper.RepairOrderMapper;
import com.repair.mapper.TechnicianMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 维修师傅档案服务
 * 派单时按「技能匹配 + 服务区域 + 在手单量」推荐（需求文档 3.1 智能派单）。
 */
@Service
public class TechnicianService {

    @Resource
    private TechnicianMapper technicianMapper;
    @Resource
    private RepairOrderMapper orderMapper;
    @Resource
    private RepairService repairService;

    public List<Map<String, Object>> list(String keyword, String applianceType) {
        LambdaQueryWrapper<Technician> w = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            w.and(x -> x.like(Technician::getName, keyword).or().like(Technician::getPhone, keyword));
        }
        if (applianceType != null && !applianceType.isBlank()) {
            w.like(Technician::getSkills, applianceType);
        }
        w.orderByDesc(Technician::getOnDuty).orderByDesc(Technician::getRating);
        List<Technician> list = technicianMapper.selectList(w);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Technician t : list) {
            rows.add(row(t));
        }
        return rows;
    }

    /** 师傅行：附带在手单量与完成单量，供调度判断负载 */
    public Map<String, Object> row(Technician t) {
        Long inHand = orderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getTechnicianId, t.getId())
                .in(RepairOrder::getStatus, 1, 2, 3, 4));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("userId", t.getUserId());
        m.put("name", t.getName());
        m.put("phone", t.getPhone());
        m.put("skills", t.getSkills());
        m.put("serviceArea", t.getServiceArea());
        m.put("onDuty", t.getOnDuty());
        m.put("rating", t.getRating());
        m.put("finishCount", t.getFinishCount());
        m.put("entryTime", t.getEntryTime());
        m.put("inHandCount", inHand);
        return m;
    }

    /**
     * 派单候选：在岗 + 技能包含该设备类型，按在手单量升序、评分降序
     * 若没有完全匹配的，退化为全部在岗师傅，避免派单卡死。
     */
    public List<Map<String, Object>> candidates(String applianceType) {
        LambdaQueryWrapper<Technician> w = new LambdaQueryWrapper<Technician>()
                .eq(Technician::getOnDuty, 1);
        if (applianceType != null && !applianceType.isBlank()) {
            w.like(Technician::getSkills, applianceType);
        }
        List<Technician> list = technicianMapper.selectList(w);
        if (list.isEmpty()) {
            list = technicianMapper.selectList(new LambdaQueryWrapper<Technician>()
                    .eq(Technician::getOnDuty, 1));
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Technician t : list) {
            rows.add(row(t));
        }
        rows.sort((a, b) -> {
            long x = Long.parseLong(String.valueOf(a.get("inHandCount")));
            long y = Long.parseLong(String.valueOf(b.get("inHandCount")));
            if (x != y) {
                return Long.compare(x, y);
            }
            return new BigDecimal(String.valueOf(b.get("rating")))
                    .compareTo(new BigDecimal(String.valueOf(a.get("rating"))));
        });
        return rows;
    }

    public void save(Technician t) {
        Guard.require("DISPATCHER", "ADMIN");
        if (t.getName() == null || t.getName().isBlank()) {
            throw new BizException(400, "请填写师傅姓名");
        }
        if (t.getId() == null) {
            if (t.getOnDuty() == null) {
                t.setOnDuty(1);
            }
            if (t.getRating() == null) {
                t.setRating(new BigDecimal("5.00"));
            }
            if (t.getFinishCount() == null) {
                t.setFinishCount(0);
            }
            t.setEntryTime(LocalDateTime.now());
            t.setCreateTime(LocalDateTime.now());
            t.setUpdateTime(LocalDateTime.now());
            t.setDeleted(0);
            technicianMapper.insert(t);
        } else {
            t.setUpdateTime(LocalDateTime.now());
            technicianMapper.updateById(t);
        }
    }

    /** 在岗 / 休假切换 */
    public void toggleDuty(Long id) {
        Guard.require("DISPATCHER", "ADMIN", "WAREHOUSE");
        Technician t = technicianMapper.selectById(id);
        if (t == null) {
            throw new BizException(404, "师傅不存在");
        }
        Technician patch = new Technician();
        patch.setId(id);
        patch.setOnDuty(t.getOnDuty() != null && t.getOnDuty() == 1 ? 0 : 1);
        patch.setUpdateTime(LocalDateTime.now());
        technicianMapper.updateById(patch);
    }

    /** 当前登录人对应的师傅档案 */
    public Technician mine() {
        return repairService.techOfCurrentUser();
    }

    /** 当前登录人档案 + 徽标数据 */
    public Map<String, Object> myProfile() {
        Technician t = repairService.techOfCurrentUser();
        if (t == null) {
            throw new BizException(404, "当前账号未绑定维修师傅档案");
        }
        Long userId = LoginUser.id();
        Map<String, Object> m = row(t);
        m.put("userId", userId);
        return m;
    }
}
