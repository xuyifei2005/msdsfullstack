package com.ruoyi.system.service.impl;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.MsdsCompatRule;
import com.ruoyi.system.domain.MsdsStorageCabinet;
import com.ruoyi.system.domain.MsdsStorageLayer;
import com.ruoyi.system.domain.MsdsStorageLog;
import com.ruoyi.system.domain.MsdsStorageRoom;
import com.ruoyi.system.domain.MsdsStorageSlot;
import com.ruoyi.system.mapper.MsdsStorageMapper;
import com.ruoyi.system.service.IMsdsStorageService;

/**
 * 危化品仓储台账服务实现
 *
 * <p>落位核心链路：匹配 SDS → 取危险类别/场景标签 → 复用配伍引擎判定 →
 * 落位引擎把等级映射为物理约束 → 通过才写入库位并留日志。”
 *
 * @author ruoyi
 * @date 2026-12-14
 */
@Service
public class MsdsStorageServiceImpl implements IMsdsStorageService
{
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired private MsdsStorageMapper mapper;
    @Autowired private MsdsCompatibilityRuleEngine compatEngine;
    @Autowired private MsdsStoragePlacementEngine placementEngine;

    /** 注入库位查询提供者，供落位引擎取同房间已占用位 */
    @Autowired
    public void initPlacementEngine()
    {
        placementEngine.setOccupiedProvider(new MsdsStoragePlacementEngine.OccupiedProvider()
        {
            public List<MsdsStorageSlot> sameRoomOccupied(Long roomId, Long excludeSlotId)
            {
                return mapper.selectOccupiedByRoom(roomId, excludeSlotId);
            }
        });
    }

    // ==================== 四级 CRUD ====================

    @Override public List<MsdsStorageRoom> selectRoomList(MsdsStorageRoom q) { return mapper.selectRoomList(q); }
    @Override public int insertRoom(MsdsStorageRoom o) { o.setCreateBy(currentUser()); return mapper.insertRoom(o); }
    @Override public int updateRoom(MsdsStorageRoom o) { o.setUpdateBy(currentUser()); return mapper.updateRoom(o); }
    @Override public int deleteRoom(Long id) { return mapper.deleteRoomById(id); }

    @Override public List<MsdsStorageCabinet> selectCabinetList(MsdsStorageCabinet q) { return mapper.selectCabinetList(q); }
    @Override public int insertCabinet(MsdsStorageCabinet o) { o.setCreateBy(currentUser()); return mapper.insertCabinet(o); }
    @Override public int updateCabinet(MsdsStorageCabinet o) { o.setUpdateBy(currentUser()); return mapper.updateCabinet(o); }
    @Override public int deleteCabinet(Long id) { return mapper.deleteCabinetById(id); }

    @Override public List<MsdsStorageLayer> selectLayerList(MsdsStorageLayer q) { return mapper.selectLayerList(q); }
    @Override public int insertLayer(MsdsStorageLayer o) { o.setCreateBy(currentUser()); return mapper.insertLayer(o); }
    @Override public int updateLayer(MsdsStorageLayer o) { o.setUpdateBy(currentUser()); return mapper.updateLayer(o); }
    @Override public int deleteLayer(Long id) { return mapper.deleteLayerById(id); }

    @Override public List<MsdsStorageSlot> selectSlotList(MsdsStorageSlot q) { return mapper.selectSlotList(q); }
    @Override public int insertSlot(MsdsStorageSlot o) { o.setCreateBy(currentUser()); return mapper.insertSlot(o); }
    @Override public int updateSlot(MsdsStorageSlot o) { o.setUpdateBy(currentUser()); return mapper.updateSlot(o); }
    @Override public int deleteSlot(Long id) { return mapper.deleteSlotById(id); }

    @Override
    @Transactional
    public int generateSlots(Map<String, Object> body)
    {
        Long roomId = longOf(body.get("roomId"));
        Long cabinetId = longOf(body.get("cabinetId"));
        Long layerId = longOf(body.get("layerId"));
        int count = intOf(body.get("count"));
        String prefix = str(body.get("prefix"));
        if (roomId == null || cabinetId == null || layerId == null || count <= 0 || count > 200)
        {
            throw new IllegalStateException("参数不完整：需要 roomId/cabinetId/layerId 且 count 在 1~200");
        }
        if (prefix == null || prefix.isEmpty()) prefix = "W";
        List<MsdsStorageSlot> list = new ArrayList<MsdsStorageSlot>();
        for (int i = 1; i <= count; i++)
        {
            MsdsStorageSlot s = new MsdsStorageSlot();
            s.setSlotCode(prefix + "-L" + layerId + "-" + String.format("%02d", i));
            s.setSlotName(prefix + "位" + String.format("%02d", i));
            s.setRoomId(roomId);
            s.setCabinetId(cabinetId);
            s.setLayerId(layerId);
            s.setSlotNo(i);
            s.setStatus(0);
            s.setCreateBy(currentUser());
            list.add(s);
        }
        return mapper.insertSlotBatch(list);
    }

    // ==================== 落位核心 ====================

    /** 准备候选品信息（匹配 + 标签 + 禁配物），落位与推荐共用 */
    private Candidate resolveCandidate(Map<String, Object> body)
    {
        Candidate c = new Candidate();
        String name = str(body.get("productName"));
        String cas = str(body.get("casNumber"));
        Map<String, Object> chem = null;
        if (body.get("msdsId") != null)
        {
            chem = mapper.selectChemicalByMsdsId(longOf(body.get("msdsId")));
        }
        if (chem == null && (!name.isEmpty() || !cas.isEmpty()))
        {
            chem = mapper.matchChemical(name, cas);
        }
        if (chem == null || chem.get("msds_id") == null)
        {
            c.matched = false;
            c.name = name;
            c.hazard = "";
            c.incompat = "";
            return c;
        }
        c.matched = true;
        c.msdsId = longOf(chem.get("msds_id"));
        c.name = str(chem.get("product_name"));
        c.cas = str(chem.get("cas_number"));
        c.hazard = str(chem.get("hazard_category"));
        c.tags = compatEngine.toSceneTags(c.hazard, c.name);
        // 禁配物文本补充
        Map<String, Object> chemFull = mapper.selectChemicalByMsdsId(c.msdsId);
        c.incompat = chemFull == null ? "" : str(chemFull.get("incompatible_materials"));
        return c;
    }

    @Override
    public Map<String, Object> check(Map<String, Object> body)
    {
        Candidate c = resolveCandidate(body);
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        r.put("matched", c.matched ? 1 : 0);
        r.put("productName", c.name);
        r.put("msdsId", c.msdsId);
        r.put("hazardCategory", c.hazard);
        r.put("sceneTags", c.tags == null ? "" : join(c.tags));
        if (!c.matched)
        {
            r.put("allowed", false);
            r.put("skipReason", "未匹配到库内 SDS，无法自动判定落位合规，须人工核对");
            return r;
        }
        MsdsStorageSlot slot = resolveSlot(body);
        if (slot == null)
        {
            r.put("allowed", false);
            r.put("skipReason", "目标库位不存在");
            return r;
        }
        MsdsStoragePlacementEngine.CheckResult cr = placementEngine.check(slot, c.tags, c.name, c.incompat);
        r.put("allowed", cr.allowed);
        r.put("checked", cr.checked);
        r.put("violations", cr.violations);
        r.put("skipReason", cr.skipReason);
        r.put("targetSlot", locOf(slot));
        r.put("disclaimer", "合规校验依据 GB 15603-2022 §3.3/3.4/3.5 与配伍规则库，最终以 SDS 原文及现场复核为准。");
        return r;
    }

    @Override
    @Transactional
    public Map<String, Object> place(Map<String, Object> body)
    {
        Candidate c = resolveCandidate(body);
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        if (!c.matched)
        {
            r.put("success", false);
            r.put("message", "未匹配到库内 SDS，禁止自动落位，请先核对品名/CAS");
            return r;
        }
        MsdsStorageSlot slot = resolveSlot(body);
        if (slot == null)
        {
            r.put("success", false);
            r.put("message", "目标库位不存在");
            return r;
        }
        if (Integer.valueOf(2).equals(slot.getStatus()))
        {
            r.put("success", false);
            r.put("message", "目标库位已禁用");
            return r;
        }
        // 目标位已占用且不是同一品 → 禁止覆盖
        if (Integer.valueOf(1).equals(slot.getStatus()) && slot.getMsdsId() != null
            && !slot.getMsdsId().equals(c.msdsId))
        {
            r.put("success", false);
            r.put("message", "目标库位已存放【" + slot.getProductName() + "】，请先出库再落位");
            return r;
        }

        MsdsStoragePlacementEngine.CheckResult cr = placementEngine.check(slot, c.tags, c.name, c.incompat);
        boolean strict = "1".equals(configValue("msds.storage.check.strict", "1"));
        r.put("checkPassed", cr.allowed);
        r.put("violations", cr.violations);
        if (!cr.allowed && strict)
        {
            r.put("success", false);
            r.put("message", "落位被拒绝：存在 " + cr.violations.size() + " 项配伍禁忌冲突（" + topReason(cr) + "）");
            writeLog("IN", slot, c, "VIOLATION", cr, str(body.get("quantity")), str(body.get("remark")) + "【严格模式拒绝】");
            return r;
        }

        // 写入库位
        MsdsStorageSlot upd = new MsdsStorageSlot();
        upd.setId(slot.getId());
        upd.setMsdsId(c.msdsId);
        upd.setProductName(c.name);
        upd.setCasNumber(c.cas);
        upd.setHazardCategory(c.hazard);
        upd.setSceneTags(join(c.tags));
        upd.setQuantity(str(body.get("quantity")));
        upd.setUnit(str(body.get("unit")));
        upd.setBatchNo(str(body.get("batchNo")));
        upd.setExpireDate(parseDate(str(body.get("expireDate"))));
        upd.setInTime(new Date());
        upd.setStatus(1);
        upd.setRemark(str(body.get("remark")));
        upd.setUpdateBy(currentUser());
        mapper.updateSlot(upd);

        writeLog("IN", slot, c, cr.allowed ? "PASS" : "WARN", cr, str(body.get("quantity")), str(body.get("remark")));
        r.put("success", true);
        r.put("message", cr.allowed ? "落位成功" : "落位成功（有告警，已记录）");
        r.put("slot", mapper.selectSlotById(slot.getId()));
        return r;
    }

    @Override
    @Transactional
    public Map<String, Object> move(Map<String, Object> body)
    {
        Long fromId = longOf(body.get("fromSlotId"));
        MsdsStorageSlot to = resolveSlot(body);
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        MsdsStorageSlot from = fromId == null ? null : mapper.selectSlotById(fromId);
        if (from == null || to == null)
        {
            r.put("success", false);
            r.put("message", "源库位或目标库位不存在");
            return r;
        }
        if (!Integer.valueOf(1).equals(from.getStatus()) || from.getMsdsId() == null)
        {
            r.put("success", false);
            r.put("message", "源库位无在库物品");
            return r;
        }
        if (from.getId().equals(to.getId()))
        {
            r.put("success", false);
            r.put("message", "源库位与目标库位相同");
            return r;
        }
        if (Integer.valueOf(1).equals(to.getStatus()) && to.getMsdsId() != null)
        {
            r.put("success", false);
            r.put("message", "目标库位已占用，请先出库");
            return r;
        }
        Set<String> tags = compatEngine.toSceneTags(from.getHazardCategory(), from.getProductName());
        MsdsStoragePlacementEngine.CheckResult cr = placementEngine.check(to, tags, from.getProductName(), "");
        boolean strict = "1".equals(configValue("msds.storage.check.strict", "1"));
        r.put("checkPassed", cr.allowed);
        r.put("violations", cr.violations);
        if (!cr.allowed && strict)
        {
            r.put("success", false);
            r.put("message", "移库被拒绝：存在 " + cr.violations.size() + " 项配伍禁忌冲突");
            writeLogMove(from, to, "VIOLATION", cr);
            return r;
        }

        // 清空源（用 clearSlot 无条件置 NULL；updateSlot 动态列无法清空）
        mapper.clearSlot(from.getId(), currentUser());

        // 写入目标（沿用源物品信息）
        MsdsStorageSlot fill = new MsdsStorageSlot();
        fill.setId(to.getId());
        fill.setMsdsId(from.getMsdsId()); fill.setProductName(from.getProductName()); fill.setCasNumber(from.getCasNumber());
        fill.setHazardCategory(from.getHazardCategory()); fill.setSceneTags(from.getSceneTags());
        fill.setQuantity(from.getQuantity()); fill.setUnit(from.getUnit()); fill.setBatchNo(from.getBatchNo());
        fill.setExpireDate(from.getExpireDate()); fill.setInTime(new Date());
        fill.setStatus(1); fill.setRemark(from.getRemark()); fill.setUpdateBy(currentUser());
        mapper.updateSlot(fill);

        writeLogMove(from, to, cr.allowed ? "PASS" : "WARN", cr);
        r.put("success", true);
        r.put("message", cr.allowed ? "移库成功" : "移库成功（有告警，已记录）");
        r.put("toSlot", mapper.selectSlotById(to.getId()));
        return r;
    }

    @Override
    @Transactional
    public Map<String, Object> out(Map<String, Object> body)
    {
        MsdsStorageSlot slot = resolveSlot(body);
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        if (slot == null)
        {
            r.put("success", false);
            r.put("message", "库位不存在");
            return r;
        }
        if (!Integer.valueOf(1).equals(slot.getStatus()) || slot.getMsdsId() == null)
        {
            r.put("success", false);
            r.put("message", "该库位无在库物品");
            return r;
        }
        Candidate c = new Candidate();
        c.msdsId = slot.getMsdsId(); c.name = slot.getProductName(); c.hazard = slot.getHazardCategory();
        mapper.clearSlot(slot.getId(), currentUser());
        writeLog("OUT", slot, c, "PASS", null, slot.getQuantity(), str(body.get("remark")));
        r.put("success", true);
        r.put("message", "出库成功，库位已释放");
        return r;
    }

    // ==================== 查询 ====================

    @Override public List<MsdsStorageSlot> locateByMsds(Long msdsId) { return mapper.selectSlotsByMsds(msdsId); }

    @Override
    public Map<String, Object> slotDetail(String slotCode, Long slotId)
    {
        MsdsStorageSlot slot = null;
        if (slotId != null) slot = mapper.selectSlotById(slotId);
        else if (slotCode != null && !slotCode.isEmpty()) slot = mapper.selectSlotByCode(slotCode);
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        if (slot == null)
        {
            r.put("found", 0);
            return r;
        }
        r.put("found", 1);
        r.put("slot", slot);
        // 同柜物品 + 与本品的配伍关系
        List<Map<String, Object>> neighbors = new ArrayList<Map<String, Object>>();
        if (slot.getCabinetId() != null)
        {
            List<MsdsStorageSlot> sameCab = mapper.selectOccupiedByCabinet(slot.getCabinetId(), slot.getId());
            List<MsdsCompatRule> rules = allRules();
            Set<String> myTags = slot.getHazardCategory() == null ? null
                    : compatEngine.toSceneTags(slot.getHazardCategory(), slot.getProductName());
            for (MsdsStorageSlot o : sameCab)
            {
                Map<String, Object> n = new LinkedHashMap<String, Object>();
                n.put("slotCode", o.getSlotCode());
                n.put("productName", o.getProductName());
                n.put("hazardCategory", o.getHazardCategory());
                if (myTags != null && o.getHazardCategory() != null)
                {
                    Set<String> ot = compatEngine.toSceneTags(o.getHazardCategory(), o.getProductName());
                    MsdsCompatibilityRuleEngine.Decision d = compatEngine.decide(myTags, ot, "", "", rules);
                    n.put("level", d.level);
                    n.put("storageMode", d.storageMode);
                    n.put("basis", d.basis);
                }
                neighbors.add(n);
            }
        }
        r.put("neighbors", neighbors);
        return r;
    }

    @Override
    public Map<String, Object> audit()
    {
        List<MsdsStorageSlot> occupied = mapper.selectAllOccupied();
        List<MsdsCompatRule> rules = allRules();
        List<Map<String, Object>> violations = new ArrayList<Map<String, Object>>();
        int pairs = 0;
        // 同房间两两判定（跨柜也查，因为"分离"要求不同房间）
        for (int i = 0; i < occupied.size(); i++)
        {
            MsdsStorageSlot a = occupied.get(i);
            if (a.getHazardCategory() == null) continue;
            Set<String> ta = compatEngine.toSceneTags(a.getHazardCategory(), a.getProductName());
            for (int j = i + 1; j < occupied.size(); j++)
            {
                MsdsStorageSlot b = occupied.get(j);
                if (b.getHazardCategory() == null) continue;
                boolean sameRoom = a.getRoomId() != null && a.getRoomId().equals(b.getRoomId());
                boolean sameCab = a.getCabinetId() != null && a.getCabinetId().equals(b.getCabinetId());
                if (!sameRoom && !sameCab) continue; // 不同房间不同柜，跳过
                pairs++;
                Set<String> tb = compatEngine.toSceneTags(b.getHazardCategory(), b.getProductName());
                MsdsCompatibilityRuleEngine.Decision d = compatEngine.decide(ta, tb, "", "", rules);
                int req = constraint(d.storageMode, d.level);
                boolean violation = (req >= 3 && sameRoom) || (req >= 2 && sameCab);
                if (violation)
                {
                    Map<String, Object> v = new LinkedHashMap<String, Object>();
                    v.put("slotA", a.getSlotCode()); v.put("productA", a.getProductName());
                    v.put("slotB", b.getSlotCode()); v.put("productB", b.getProductName());
                    v.put("locationA", locOf(a)); v.put("locationB", locOf(b));
                    v.put("level", d.level); v.put("storageMode", d.storageMode);
                    v.put("basis", d.basis);
                    v.put("requirement", req >= 3 ? "分离(不同房间)" : "隔开(不同柜)");
                    violations.add(v);
                }
            }
        }
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        r.put("occupiedCount", occupied.size());
        r.put("checkedPairs", pairs);
        r.put("violationCount", violations.size());
        r.put("violations", violations);
        r.put("scanTime", new Date());
        r.put("disclaimer", "巡检依据 GB 15603-2022 与配伍规则库自动比对，结果须人工复核；不同物质的 SDS 第10节为准。");
        return r;
    }

    @Override
    public List<Map<String, Object>> recommend(Map<String, Object> body)
    {
        Candidate c = resolveCandidate(body);
        List<Map<String, Object>> r = new ArrayList<Map<String, Object>>();
        if (!c.matched)
        {
            return r;
        }
        // 遍历所有空位，逐个做落位校验，收集合规位
        MsdsStorageSlot q = new MsdsStorageSlot();
        q.setStatus(0);
        List<MsdsStorageSlot> empties = mapper.selectSlotList(q);
        List<MsdsCompatRule> rules = allRules();
        for (MsdsStorageSlot slot : empties)
        {
            if (Integer.valueOf(2).equals(slot.getStatus())) continue;
            MsdsStoragePlacementEngine.CheckResult cr = placementEngine.check(slot, c.tags, c.name, c.incompat);
            if (!cr.allowed) continue;
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("slotId", slot.getId());
            m.put("slotCode", slot.getSlotCode());
            m.put("location", locOf(slot));
            m.put("cabinetType", slot.getCabinetType());
            m.put("checked", cr.checked);
            m.put("matchScore", typeMatchScore(slot.getCabinetType(), c.tags));
            r.add(m);
        }
        // 柜类型匹配度高的排前
        java.util.Collections.sort(r, new java.util.Comparator<Map<String, Object>>()
        {
            public int compare(Map<String, Object> x, Map<String, Object> y)
            {
                int a = intOf(x.get("matchScore"));
                int b = intOf(y.get("matchScore"));
                return b - a;
            }
        });
        if (r.size() > 30) return new ArrayList<Map<String, Object>>(r.subList(0, 30));
        return r;
    }

    @Override public List<MsdsStorageLog> selectLogList(MsdsStorageLog q) { return mapper.selectLogList(q); }
    @Override public Map<String, Object> overview() { return mapper.overviewStats(); }

    @Override
    public List<Map<String, Object>> tree(Map<String, Object> query)
    {
        // 房间 → 柜 → 层 → 位
        MsdsStorageRoom rq = new MsdsStorageRoom();
        rq.setStatus(1);
        List<MsdsStorageRoom> rooms = mapper.selectRoomList(rq);
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (MsdsStorageRoom room : rooms)
        {
            Map<String, Object> rn = new LinkedHashMap<String, Object>();
            rn.put("id", room.getId()); rn.put("name", room.getRoomName()); rn.put("code", room.getRoomCode());
            rn.put("type", "room"); rn.put("building", room.getBuilding()); rn.put("floor", room.getFloor());
            rn.put("doubleLock", room.getDoubleLock());
            List<Map<String, Object>> cabinets = new ArrayList<Map<String, Object>>();
            MsdsStorageCabinet cq = new MsdsStorageCabinet();
            cq.setRoomId(room.getId()); cq.setStatus(1);
            for (MsdsStorageCabinet cab : mapper.selectCabinetList(cq))
            {
                Map<String, Object> cn = new LinkedHashMap<String, Object>();
                cn.put("id", cab.getId()); cn.put("name", cab.getCabinetName()); cn.put("code", cab.getCabinetCode());
                cn.put("type", "cabinet"); cn.put("cabinetType", cab.getCabinetType());
                cn.put("fireRated", cab.getFireRated()); cn.put("ventilated", cab.getVentilated()); cn.put("doubleLock", cab.getDoubleLock());
                List<Map<String, Object>> layers = new ArrayList<Map<String, Object>>();
                MsdsStorageLayer lq = new MsdsStorageLayer();
                lq.setCabinetId(cab.getId()); lq.setStatus(1);
                for (MsdsStorageLayer lay : mapper.selectLayerList(lq))
                {
                    Map<String, Object> ln = new LinkedHashMap<String, Object>();
                    ln.put("id", lay.getId()); ln.put("name", lay.getLayerName() == null ? ("第" + lay.getLayerNo() + "层") : lay.getLayerName());
                    ln.put("code", lay.getLayerCode()); ln.put("type", "layer"); ln.put("layerNo", lay.getLayerNo());
                    List<Map<String, Object>> slots = new ArrayList<Map<String, Object>>();
                    MsdsStorageSlot sq = new MsdsStorageSlot();
                    sq.setLayerId(lay.getId());
                    for (MsdsStorageSlot s : mapper.selectSlotList(sq))
                    {
                        Map<String, Object> sn = new LinkedHashMap<String, Object>();
                        sn.put("id", s.getId()); sn.put("name", s.getSlotName()); sn.put("code", s.getSlotCode());
                        sn.put("type", "slot"); sn.put("status", s.getStatus());
                        sn.put("productName", s.getProductName()); sn.put("hazardCategory", s.getHazardCategory());
                        slots.add(sn);
                    }
                    ln.put("children", slots);
                    layers.add(ln);
                }
                cn.put("children", layers);
                cabinets.add(cn);
            }
            rn.put("children", cabinets);
            out.add(rn);
        }
        return out;
    }

    @Override
    @Transactional
    public Map<String, Object> importLedger(List<Map<String, Object>> rows)
    {
        int ok = 0, fail = 0;
        List<Map<String, Object>> errors = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < rows.size(); i++)
        {
            Map<String, Object> row = rows.get(i);
            try
            {
                String level = str(row.get("level"));
                if ("room".equals(level))
                {
                    MsdsStorageRoom o = new MsdsStorageRoom();
                    o.setRoomCode(str(row.get("code"))); o.setRoomName(str(row.get("name")));
                    o.setBuilding(str(row.get("building"))); o.setFloor(str(row.get("floor")));
                    o.setRoomType(str(row.get("roomType"))); o.setKeeper(str(row.get("keeper")));
                    o.setStatus(1); o.setCreateBy(currentUser());
                    mapper.insertRoom(o);
                }
                else if ("cabinet".equals(level))
                {
                    MsdsStorageCabinet o = new MsdsStorageCabinet();
                    o.setCabinetCode(str(row.get("code"))); o.setCabinetName(str(row.get("name")));
                    o.setRoomId(longOf(row.get("parentId"))); o.setCabinetType(str(row.get("cabinetType")));
                    o.setPositionDesc(str(row.get("positionDesc"))); o.setDoubleLock(intOf(row.get("doubleLock")));
                    o.setStatus(1); o.setCreateBy(currentUser());
                    mapper.insertCabinet(o);
                }
                else if ("layer".equals(level))
                {
                    MsdsStorageLayer o = new MsdsStorageLayer();
                    o.setLayerCode(str(row.get("code"))); o.setLayerName(str(row.get("name")));
                    o.setCabinetId(longOf(row.get("parentId"))); o.setLayerNo(intOf(row.get("layerNo")));
                    o.setCapacitySlots(intOf(row.get("capacitySlots"))); o.setStatus(1); o.setCreateBy(currentUser());
                    mapper.insertLayer(o);
                }
                else if ("slot".equals(level))
                {
                    MsdsStorageSlot o = new MsdsStorageSlot();
                    o.setSlotCode(str(row.get("code"))); o.setSlotName(str(row.get("name")));
                    o.setLayerId(longOf(row.get("parentId"))); o.setSlotNo(intOf(row.get("slotNo")));
                    o.setStatus(0); o.setCreateBy(currentUser());
                    // 从层反查柜/房间
                    MsdsStorageLayer lay = mapper.selectLayerById(o.getLayerId());
                    if (lay == null) throw new IllegalStateException("父层不存在");
                    Map<String, Object> ids = cabinetRoomOfLayer(o.getLayerId());
                    o.setCabinetId(longOf(ids.get("cabinetId")));
                    o.setRoomId(longOf(ids.get("roomId")));
                    mapper.insertSlot(o);
                }
                else
                {
                    throw new IllegalStateException("未知层级:" + level);
                }
                ok++;
            }
            catch (Exception e)
            {
                fail++;
                Map<String, Object> err = new LinkedHashMap<String, Object>();
                err.put("row", i + 1); err.put("code", row.get("code")); err.put("error", e.getMessage());
                errors.add(err);
            }
        }
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        r.put("success", ok); r.put("failed", fail); r.put("errors", errors);
        return r;
    }

    // ==================== 工具 ====================

    private MsdsStorageSlot resolveSlot(Map<String, Object> body)
    {
        if (body.get("slotId") != null) return mapper.selectSlotById(longOf(body.get("slotId")));
        if (body.get("slotCode") != null) return mapper.selectSlotByCode(str(body.get("slotCode")));
        return null;
    }

    private void writeLog(String opType, MsdsStorageSlot slot, Candidate c, String checkResult,
                          MsdsStoragePlacementEngine.CheckResult cr, String qty, String remark)
    {
        MsdsStorageLog log = new MsdsStorageLog();
        log.setLogNo("WK" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date())
            + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        log.setSlotId(slot.getId()); log.setSlotCode(slot.getSlotCode());
        log.setMsdsId(c.msdsId); log.setProductName(c.name);
        log.setOpType(opType);
        log.setToLocation(opType.equals("OUT") ? null : locOf(slot));
        log.setQuantity(qty);
        log.setCheckResult(checkResult);
        log.setCheckDetail(toJson(cr));
        log.setOperator(currentUser());
        log.setRemark(remark);
        mapper.insertLog(log);
    }

    private void writeLogMove(MsdsStorageSlot from, MsdsStorageSlot to, String checkResult,
                              MsdsStoragePlacementEngine.CheckResult cr)
    {
        MsdsStorageLog log = new MsdsStorageLog();
        log.setLogNo("WK" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date())
            + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        log.setSlotId(to.getId()); log.setSlotCode(to.getSlotCode());
        log.setMsdsId(from.getMsdsId()); log.setProductName(from.getProductName());
        log.setOpType("MOVE");
        log.setFromLocation(locOf(from)); log.setToLocation(locOf(to));
        log.setQuantity(from.getQuantity());
        log.setCheckResult(checkResult);
        log.setCheckDetail(toJson(cr));
        log.setOperator(currentUser());
        mapper.insertLog(log);
    }

    private Map<String, Object> cabinetRoomOfLayer(Long layerId)
    {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        MsdsStorageLayer lay = mapper.selectLayerById(layerId);
        if (lay != null && lay.getCabinetId() != null)
        {
            m.put("cabinetId", lay.getCabinetId());
            MsdsStorageCabinet cab = null;
            // 通过 mapper 的 cabinetList 按 id 查不到单个，用列表过滤
            MsdsStorageCabinet q = new MsdsStorageCabinet();
            List<MsdsStorageCabinet> list = mapper.selectCabinetList(q);
            for (MsdsStorageCabinet c : list)
            {
                if (c.getId().equals(lay.getCabinetId())) { cab = c; break; }
            }
            if (cab != null) m.put("roomId", cab.getRoomId());
        }
        return m;
    }

    private java.util.Date parseDate(String s)
    {
        if (s == null || s.trim().isEmpty()) return null;
        try { return new SimpleDateFormat("yyyy-MM-dd").parse(s); }
        catch (Exception e) { return null; }
    }

    private String toJson(Object o)
    {
        if (o == null) return null;
        try { return MAPPER.writeValueAsString(o); } catch (Exception e) { return null; }
    }

    private String topReason(MsdsStoragePlacementEngine.CheckResult cr)
    {
        if (cr.violations == null || cr.violations.isEmpty()) return "";
        Object reason = cr.violations.get(0).get("reason");
        return reason == null ? "" : String.valueOf(reason);
    }

    private int constraint(String storageMode, String level)
    {
        if ("DETACHED".equals(storageMode)) return 3;
        if ("CUT_OFF".equals(storageMode)) return 2;
        if ("ISOLATED".equals(storageMode)) return 1;
        if ("TABOO".equals(level) || "SEPARATE".equals(level)) return 3;
        return 1;
    }

    /** 柜类型与场景标签的匹配度（用于推荐排序） */
    private int typeMatchScore(String cabinetType, Set<String> tags)
    {
        if (cabinetType == null || tags == null) return 0;
        int score = 0;
        String[][] map = {
            {"酸", "ACID"}, {"碱", "BASE"}, {"氧化剂", "OXIDIZER"}, {"易燃", "FLAMMABLE"},
            {"遇水", "WATER_REACTIVE"}, {"剧毒", "TOXIC"}, {"爆炸", "EXPLOSIVE"}, {"腐蚀", "CORROSIVE"}
        };
        for (String[] m : map)
        {
            if (cabinetType.contains(m[0]) && tags.contains(m[1])) score += 10;
            // 专用柜存了不该存的类别 → 降权
            if (cabinetType.contains(m[0]) && !tags.contains(m[1]) && !"一般试剂柜".equals(cabinetType)) score -= 1;
        }
        if ("一般试剂柜".equals(cabinetType)) score += 1;
        return score;
    }

    private List<MsdsCompatRule> allRules()
    {
        return compatRuleMapper().selectAll();
    }

    /** 延迟获取规则 Mapper（避免与构造函数注入顺序冲突） */
    @Autowired private com.ruoyi.system.mapper.MsdsCompatRuleMapper ruleMapper;
    private com.ruoyi.system.mapper.MsdsCompatRuleMapper compatRuleMapper() { return ruleMapper; }

    private String configValue(String key, String def)
    {
        try
        {
            String v = sysConfigService.selectConfigByKey(key);
            return v == null || v.isEmpty() ? def : v;
        }
        catch (Exception e) { return def; }
    }
    @Autowired private com.ruoyi.system.service.ISysConfigService sysConfigService;

    private String locOf(MsdsStorageSlot s)
    {
        StringBuilder b = new StringBuilder();
        if (s.getRoomName() != null) b.append(s.getRoomName());
        if (s.getCabinetName() != null) b.append(" / ").append(s.getCabinetName());
        if (s.getLayerName() != null) b.append(" / ").append(s.getLayerName());
        if (s.getSlotCode() != null) b.append(" / ").append(s.getSlotCode());
        if (b.length() == 0 && s.getSlotCode() != null) b.append(s.getSlotCode());
        return b.toString();
    }

    private String join(Set<String> s)
    {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (String x : s) { if (b.length() > 0) b.append(","); b.append(x); }
        return b.toString();
    }

    private String currentUser()
    {
        try { return SecurityUtils.getUsername(); } catch (Exception e) { return ""; }
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private static Long longOf(Object o)
    {
        if (o == null) return null;
        try { return Long.valueOf(String.valueOf(o)); } catch (Exception e) { return null; }
    }
    private static int intOf(Object o)
    {
        if (o == null) return 0;
        try { return Integer.parseInt(String.valueOf(o)); } catch (Exception e) { return 0; }
    }

    private static class Candidate
    {
        boolean matched;
        Long msdsId;
        String name = "";
        String cas = "";
        String hazard = "";
        String incompat = "";
        Set<String> tags;
    }
}
