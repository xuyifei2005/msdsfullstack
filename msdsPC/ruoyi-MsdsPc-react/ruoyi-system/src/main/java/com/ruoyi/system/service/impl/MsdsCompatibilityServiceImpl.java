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
import com.ruoyi.system.domain.MsdsCompatAnalysis;
import com.ruoyi.system.domain.MsdsCompatItem;
import com.ruoyi.system.domain.MsdsCompatPair;
import com.ruoyi.system.domain.MsdsCompatRule;
import com.ruoyi.system.mapper.MsdsCompatAnalysisMapper;
import com.ruoyi.system.mapper.MsdsCompatItemMapper;
import com.ruoyi.system.mapper.MsdsCompatPairMapper;
import com.ruoyi.system.mapper.MsdsCompatRuleMapper;
import com.ruoyi.system.service.IMsdsCompatibilityService;

/**
 * 配伍禁忌 Service 实现
 *
 * @author ruoyi
 * @date 2026-12-11
 */
@Service
public class MsdsCompatibilityServiceImpl implements IMsdsCompatibilityService
{
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired private MsdsCompatAnalysisMapper analysisMapper;
    @Autowired private MsdsCompatItemMapper itemMapper;
    @Autowired private MsdsCompatPairMapper pairMapper;
    @Autowired private MsdsCompatRuleMapper ruleMapper;
    @Autowired private MsdsCompatibilityRuleEngine engine;
    @Autowired private MsdsCompatPdfService compatPdfService;

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> analyze(List<Map<String, Object>> inputItems, String sourceType)
    {
        List<MsdsCompatRule> rules = ruleMapper.selectAll();

        // 1) 清单匹配 + 场景标签
        List<Map<String, Object>> outItems = new ArrayList<Map<String, Object>>();
        List<Map<String, Object>> layoutSource = new ArrayList<Map<String, Object>>();
        int matched = 0;
        int line = 0;
        for (Map<String, Object> row : inputItems)
        {
            line++;
            String name = str(row.get("name"));
            String cas = str(row.get("cas"));
            String qty = str(row.get("quantity"));

            Map<String, Object> hit = null;
            if (!name.isEmpty() || !cas.isEmpty())
            {
                hit = itemMapper.matchChemical(name, cas);
            }
            Map<String, Object> o = new LinkedHashMap<String, Object>();
            o.put("lineNo", line);
            o.put("inputName", name);
            o.put("inputCas", cas);
            o.put("quantity", qty);

            if (hit != null && hit.get("msds_id") != null)
            {
                matched++;
                String hazard = str(hit.get("hazard_category"));
                Set<String> tags = engine.toSceneTags(hazard, str(hit.get("product_name")));
                o.put("msdsId", hit.get("msds_id"));
                o.put("productName", str(hit.get("product_name")));
                o.put("matched", 1);
                o.put("matchType", str(hit.get("match_type")));
                o.put("hazardCategory", hazard);
                o.put("sceneTags", join(tags));
                Map<String, Object> extra = itemMapper.selectChemicalByMsdsId(Long.valueOf(String.valueOf(hit.get("msds_id"))));
                String incompat = extra == null ? "" : str(extra.get("incompatible_materials"));
                o.put("incompatibleMaterials", incompat);
                String warn = buildWarning(hazard, str(hit.get("product_name")));
                o.put("warning", warn);
                Map<String, Object> ls = new LinkedHashMap<String, Object>();
                ls.put("name", str(hit.get("product_name")));
                ls.put("tags", tags);
                layoutSource.add(ls);
            }
            else
            {
                o.put("msdsId", null);
                o.put("matched", 0);
                o.put("matchType", null);
                o.put("hazardCategory", "");
                o.put("sceneTags", "UNKNOWN");
                o.put("incompatibleMaterials", "");
                o.put("warning", "未匹配到库内 SDS，无法自动判定，请人工核对");
            }
            outItems.add(o);
        }

        // 2) 逐对判定
        List<Map<String, Object>> pairs = new ArrayList<Map<String, Object>>();
        int taboo = 0;
        for (int i = 0; i < outItems.size(); i++)
        {
            Map<String, Object> ai = outItems.get(i);
            if (!Integer.valueOf(1).equals(ai.get("matched"))) continue;
            Set<String> tagsA = engine.toSceneTags(str(ai.get("hazardCategory")), str(ai.get("productName")));
            String incompatA = str(ai.get("incompatibleMaterials"));
            for (int j = i + 1; j < outItems.size(); j++)
            {
                Map<String, Object> bi = outItems.get(j);
                if (!Integer.valueOf(1).equals(bi.get("matched"))) continue;
                Set<String> tagsB = engine.toSceneTags(str(bi.get("hazardCategory")), str(bi.get("productName")));
                String incompatB = str(bi.get("incompatibleMaterials"));
                MsdsCompatibilityRuleEngine.Decision d = engine.decide(tagsA, tagsB, incompatA, incompatB, rules);
                Map<String, Object> p = new LinkedHashMap<String, Object>();
                p.put("itemA", ai.get("lineNo"));
                p.put("itemB", bi.get("lineNo"));
                p.put("nameA", ai.get("inputName"));
                p.put("nameB", bi.get("inputName"));
                p.put("level", d.level);
                p.put("storageMode", d.storageMode);
                p.put("basis", d.basis);
                p.put("confidence", d.confidence);
                p.put("remark", d.remark);
                pairs.add(p);
                if ("TABOO".equals(d.level) || "SEPARATE".equals(d.level)) taboo++;
            }
        }

        // 3) 推荐分区布局
        List<Map<String, Object>> layout = engine.buildLayout(layoutSource);

        // 4) 汇总
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("items", outItems);
        result.put("pairs", pairs);
        result.put("layout", layout);
        Map<String, Object> summary = new LinkedHashMap<String, Object>();
        summary.put("itemCount", outItems.size());
        summary.put("matchedCount", matched);
        summary.put("unmatchedCount", outItems.size() - matched);
        summary.put("tabooCount", taboo);
        result.put("summary", summary);
        result.put("ruleVersion", MsdsCompatibilityRuleEngine.RULE_VERSION);
        result.put("disclaimer", "本结果为依据 GB 15603-2022 与各物质 SDS 的辅助建议，最终以现场实际和 SDS 原文为准，须经人工复核。");
        return result;
    }

    @Override
    @Transactional
    @SuppressWarnings("unchecked")
    public Long save(MsdsCompatAnalysis analysis, Map<String, Object> result)
    {
        if (analysis.getAnalysisNo() == null || analysis.getAnalysisNo().isEmpty())
        {
            analysis.setAnalysisNo("PW" + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date())
                + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
        }
        analysis.setCreateBy(currentUser());

        // 统计列 NOT NULL，必须在 insert 前赋值
        Map<String, Object> summary = (Map<String, Object>) result.get("summary");
        if (summary != null)
        {
            analysis.setItemCount(asInt(summary.get("itemCount")));
            analysis.setMatchedCount(asInt(summary.get("matchedCount")));
            analysis.setTabooCount(asInt(summary.get("tabooCount")));
        }
        else
        {
            analysis.setItemCount(0);
            analysis.setMatchedCount(0);
            analysis.setTabooCount(0);
        }
        analysis.setRuleVersion(str(result.get("ruleVersion")));
        try
        {
            analysis.setLayoutJson(MAPPER.writeValueAsString(result.get("layout")));
            analysis.setResultJson(MAPPER.writeValueAsString(result));
        }
        catch (Exception e)
        {
            analysis.setLayoutJson("[]");
            analysis.setResultJson("{}");
        }

        analysisMapper.insert(analysis);
        Long analysisId = analysis.getId();

        List<Map<String, Object>> items = (List<Map<String, Object>>) result.get("items");
        if (items != null)
        {
            for (Map<String, Object> o : items)
            {
                MsdsCompatItem item = new MsdsCompatItem();
                item.setAnalysisId(analysisId);
                item.setLineNo(asInt(o.get("lineNo")));
                item.setInputName(str(o.get("inputName")));
                item.setInputCas(str(o.get("inputCas")));
                item.setQuantity(str(o.get("quantity")));
                Object mid = o.get("msdsId");
                item.setMsdsId(mid == null || str(mid).isEmpty() ? null : Long.valueOf(str(mid)));
                item.setMatched(asInt(o.get("matched")));
                item.setMatchType(str(o.get("matchType")));
                item.setHazardCategory(str(o.get("hazardCategory")));
                item.setSceneTags(str(o.get("sceneTags")));
                item.setWarning(str(o.get("warning")));
                itemMapper.insert(item);
            }
        }

        List<Map<String, Object>> pairs = (List<Map<String, Object>>) result.get("pairs");
        if (pairs != null)
        {
            for (Map<String, Object> p : pairs)
            {
                MsdsCompatPair pair = new MsdsCompatPair();
                pair.setAnalysisId(analysisId);
                pair.setItemA(longOf(p.get("itemA")));
                pair.setItemB(longOf(p.get("itemB")));
                pair.setNameA(str(p.get("nameA")));
                pair.setNameB(str(p.get("nameB")));
                pair.setLevel(str(p.get("level")));
                pair.setStorageMode(str(p.get("storageMode")));
                pair.setBasis(str(p.get("basis")));
                pair.setConfidence(str(p.get("confidence")));
                pair.setRemark(str(p.get("remark")));
                pairMapper.insert(pair);
            }
        }
        return analysisId;
    }

    @Override
    public List<MsdsCompatAnalysis> selectList(MsdsCompatAnalysis query)
    {
        return analysisMapper.selectList(query);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> detail(Long id)
    {
        MsdsCompatAnalysis a = analysisMapper.selectById(id);
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        r.put("analysis", a);
        r.put("items", itemMapper.selectByAnalysisId(id));
        r.put("pairs", pairMapper.selectByAnalysisId(id));
        if (a != null && a.getLayoutJson() != null)
        {
            try { r.put("layout", MAPPER.readValue(a.getLayoutJson(), List.class)); }
            catch (Exception e) { r.put("layout", new ArrayList<Object>()); }
        }
        else
        {
            r.put("layout", new ArrayList<Object>());
        }
        return r;
    }

    @Override
    public byte[] buildPdf(Long id) throws Exception
    {
        MsdsCompatAnalysis a = analysisMapper.selectById(id);
        if (a == null) throw new IllegalStateException("分析单不存在");
        List<MsdsCompatItem> items = itemMapper.selectByAnalysisId(id);
        List<MsdsCompatPair> pairs = pairMapper.selectByAnalysisId(id);
        return compatPdfService.buildPdf(a, items, pairs);
    }

    @Override
    public Map<String, Object> forMsds(Long msdsId)
    {
        Map<String, Object> chem = itemMapper.selectChemicalByMsdsId(msdsId);
        Map<String, Object> r = new LinkedHashMap<String, Object>();
        if (chem == null)
        {
            r.put("found", 0);
            return r;
        }
        String hazard = str(chem.get("hazard_category"));
        Set<String> tags = engine.toSceneTags(hazard, str(chem.get("product_name")));
        List<MsdsCompatRule> rules = ruleMapper.selectAll();
        List<Map<String, Object>> conflicts = new ArrayList<Map<String, Object>>();
        // 单品反查：本品的任一标签命中规则的 A 或 B 场景，即列出该规则
        // （对方场景作为“禁忌/需注意对象”展示；本品单独无法触发双场景规则，故不能要求两个标签都命中）
        for (MsdsCompatRule rule : rules)
        {
            if (rule.getEnabled() == null || rule.getEnabled() != 1) continue;
            boolean hitA = "*".equals(rule.getSceneA()) || tags.contains(rule.getSceneA());
            boolean hitB = "*".equals(rule.getSceneB()) || tags.contains(rule.getSceneB());
            if (!(hitA || hitB)) continue;
            if ("SEGREGATED".equals(rule.getLevel())) continue;
            // 对方场景：命中A时对方是B，命中B时对方是A，全通配时标“所有物品”
            String other = "*".equals(rule.getSceneA()) && "*".equals(rule.getSceneB()) ? "所有物品"
                         : hitA && !hitB ? rule.getSceneB()
                         : hitB && !hitA ? rule.getSceneA() : "同类物品";
            Map<String, Object> c = new LinkedHashMap<String, Object>();
            c.put("level", rule.getLevel());
            c.put("storageMode", rule.getStorageMode());
            c.put("basis", rule.getBasisText());
            c.put("source", rule.getSource());
            c.put("against", other);
            conflicts.add(c);
        }
        r.put("found", 1);
        r.put("msdsId", msdsId);
        r.put("productName", str(chem.get("product_name")));
        r.put("casNumber", str(chem.get("cas_number")));
        r.put("hazardCategory", hazard);
        r.put("sceneTags", join(tags));
        r.put("incompatibleMaterials", str(chem.get("incompatible_materials")));
        r.put("conflicts", conflicts);
        r.put("disclaimer", "依据 GB 15603-2022 辅助判定，最终以 SDS 原文为准，须人工复核。");
        return r;
    }

    @Override public List<MsdsCompatRule> selectRuleList(MsdsCompatRule q) { return ruleMapper.selectList(q); }
    @Override public MsdsCompatRule selectRuleById(Long id) { return ruleMapper.selectById(id); }
    @Override public int insertRule(MsdsCompatRule rule) { rule.setCreateBy(currentUser()); return ruleMapper.insert(rule); }
    @Override public int updateRule(MsdsCompatRule rule) { rule.setUpdateBy(currentUser()); return ruleMapper.update(rule); }
    @Override public int deleteRuleByIds(Long[] ids) { return ruleMapper.deleteByIds(ids); }

    // ---- helpers ----
    private String buildWarning(String hazard, String name)
    {
        String h = hazard.trim();
        if (h.isEmpty() || "无资料".equals(h) || h.startsWith("侵入途径"))
        {
            return "危险类别为无资料/异常值，判定降级为需人工复核";
        }
        return "";
    }

    private String currentUser()
    {
        try { return SecurityUtils.getUsername(); }
        catch (Exception e) { return ""; }
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private static int asInt(Object o)
    {
        if (o == null) return 0;
        try { return Integer.parseInt(String.valueOf(o)); } catch (Exception e) { return 0; }
    }
    private static Long longOf(Object o)
    {
        if (o == null) return 0L;
        try { return Long.valueOf(String.valueOf(o)); } catch (Exception e) { return 0L; }
    }
    private static String join(Set<String> s)
    {
        StringBuilder b = new StringBuilder();
        for (String x : s) { if (b.length() > 0) b.append(","); b.append(x); }
        return b.toString();
    }
}
