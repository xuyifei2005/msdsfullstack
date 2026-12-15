package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ruoyi.system.domain.MsdsCompatRule;
import com.ruoyi.system.domain.MsdsStorageSlot;
import com.ruoyi.system.mapper.MsdsCompatRuleMapper;

/**
 * 危化品落位合规引擎
 *
 * <p>把配伍禁忌的「储存方式等级」映射为物理落位约束——这是真实台账落位与
 * 抽象配伍判定的桥接层。复用 {@link MsdsCompatibilityRuleEngine} 的 decide()
 * 得到两个化学品的判定，再按 GB 15603-2022 §3.3/3.4/3.5 的隔离/隔开/分离定义
 * 判断目标库位是否满足：</p>
 *
 * <ul>
 *   <li>ISOLATED（隔离/可混存）→ 同房间即可，无约束；</li>
 *   <li>CUT_OFF（隔开）→ 不得同柜（不同柜视为已用隔板/墙隔开）；</li>
 *   <li>DETACHED（分离）→ 不得同房间（必须不同房间/建筑物）。</li>
 * </ul>
 *
 * <p>禁忌 TABOO 本身必带隔开或分离方式（见规则库），故按 storageMode 判定即可；
 * 无 storageMode 时保守按「分离」处理。所有判定不写死结论，均带 basis 可追溯。</p>
 *
 * @author ruoyi
 * @date 2026-12-14
 */
@Component
public class MsdsStoragePlacementEngine
{
    @Autowired private MsdsCompatibilityRuleEngine compatEngine;
    @Autowired private MsdsCompatRuleMapper ruleMapper;

    /** 物理约束等级：数字越大要求越严 */
    private static final int ISOLATED = 1;
    private static final int CUT_OFF = 2;
    private static final int DETACHED = 3;

    /**
     * 候选化学品放入目标库位前的合规校验。
     *
     * @param targetSlot   目标库位（空位或待覆盖的位）
     * @param candTags     候选品场景标签
     * @param candName     候选品名
     * @param candIncompat 候选品禁配物文本
     * @return 校验结果（allowed / violations / requiredMode / checked）
     */
    public CheckResult check(MsdsStorageSlot targetSlot, Set<String> candTags, String candName, String candIncompat)
    {
        CheckResult r = new CheckResult();
        r.allowed = true;
        r.violations = new ArrayList<Map<String, Object>>();
        r.checked = 0;

        if (targetSlot == null || candTags == null || candTags.contains("UNKNOWN"))
        {
            r.allowed = false;
            r.skipReason = "候选品危险类别为无资料/未识别，不能自动判定落位合规，须人工复核";
            return r;
        }

        List<MsdsCompatRule> rules = ruleMapper.selectAll();

        // 取同房间 + 同柜已占用位合并去重（同柜一定是同房间子集，用 id 去重）
        List<MsdsStorageSlot> sameRoom = compatMapperHackRoom(targetSlot);
        for (MsdsStorageSlot other : sameRoom)
        {
            if (other.getMsdsId() == null || other.getId().equals(targetSlot.getId()))
            {
                continue;
            }
            Set<String> otherTags = compatEngine.toSceneTags(other.getHazardCategory(), other.getProductName());
            MsdsCompatibilityRuleEngine.Decision d = compatEngine.decide(candTags, otherTags, candIncompat, null, rules);
            r.checked++;

            int required = requiredConstraint(d.storageMode, d.level);
            if (required <= ISOLATED)
            {
                continue;
            }
            boolean sameCab = targetSlot.getCabinetId() != null && targetSlot.getCabinetId().equals(other.getCabinetId());
            boolean sameRoomFlag = targetSlot.getRoomId() != null && targetSlot.getRoomId().equals(other.getRoomId());

            boolean violation = false;
            String reason = "";
            if (required >= DETACHED && sameRoomFlag)
            {
                violation = true;
                reason = "需分离储存（不同房间），目标位与【" + other.getProductName() + "】同房间";
            }
            else if (required >= CUT_OFF && sameCab)
            {
                violation = true;
                reason = "需隔开储存（不同柜/隔板），目标位与【" + other.getProductName() + "】同柜";
            }
            if (violation)
            {
                r.allowed = false;
                Map<String, Object> v = new LinkedHashMap<String, Object>();
                v.put("otherSlotId", other.getId());
                v.put("otherSlotCode", other.getSlotCode());
                v.put("otherProduct", other.getProductName());
                v.put("otherLocation", locOf(other));
                v.put("level", d.level);
                v.put("storageMode", d.storageMode);
                v.put("requiredConstraint", required == DETACHED ? "分离(不同房间)" : "隔开(不同柜)");
                v.put("reason", reason);
                v.put("basis", d.basis);
                v.put("confidence", d.confidence);
                r.violations.add(v);
            }
        }
        // 取最严约束作为整体要求
        r.requiredMode = r.violations.isEmpty() ? "ISOLATED" : "VIOLATION";
        return r;
    }

    /**
     * 通过 Mapper 取同房间已占用位。这里不直接注入 Mapper 是为了让本引擎保持
     * 只依赖「规则判定」，库位查询由 Service 层注入（见 setOccupiedProvider）。
     */
    private List<MsdsStorageSlot> compatMapperHackRoom(MsdsStorageSlot targetSlot)
    {
        return occupiedProvider == null ? new ArrayList<MsdsStorageSlot>()
                : occupiedProvider.sameRoomOccupied(targetSlot.getRoomId(), targetSlot.getId());
    }

    /** 库位查询提供者（由 Service 注入，避免引擎直接依赖 Mapper） */
    public interface OccupiedProvider
    {
        List<MsdsStorageSlot> sameRoomOccupied(Long roomId, Long excludeSlotId);
    }
    private OccupiedProvider occupiedProvider;
    public void setOccupiedProvider(OccupiedProvider p) { this.occupiedProvider = p; }

    /** 储存方式 → 物理约束等级 */
    private int requiredConstraint(String storageMode, String level)
    {
        if ("DETACHED".equals(storageMode)) return DETACHED;
        if ("CUT_OFF".equals(storageMode)) return CUT_OFF;
        if ("ISOLATED".equals(storageMode)) return ISOLATED;
        // 无 storageMode：按等级保守推断
        if ("TABOO".equals(level) || "SEPARATE".equals(level)) return DETACHED;
        return ISOLATED;
    }

    private String locOf(MsdsStorageSlot s)
    {
        StringBuilder b = new StringBuilder();
        if (s.getRoomName() != null) b.append(s.getRoomName());
        if (s.getCabinetName() != null) b.append(" / ").append(s.getCabinetName());
        if (s.getLayerName() != null) b.append(" / ").append(s.getLayerName());
        if (s.getSlotCode() != null) b.append(" / ").append(s.getSlotCode());
        return b.toString();
    }

    /** 校验结果 */
    public static class CheckResult
    {
        public boolean allowed;
        public int checked;
        public String requiredMode;
        public String skipReason;
        public List<Map<String, Object>> violations;
    }
}
