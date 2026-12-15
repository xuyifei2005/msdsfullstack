package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.ruoyi.system.domain.MsdsCompatRule;

/**
 * 配伍禁忌规则引擎（纯函数，不连库）
 *
 * <p>判定主干依据 GB 15603-2022《危险化学品仓库储存通则》附录 A 配存表，
 * 强制分离清单依据 §5.9，管制类依据 §5.10，实验室补充规则依据现行高校公开制度。</p>
 *
 * <p>流程：危险类别串 → 归一化 + 拆分 → 场景标签集合 → 逐对套规则（按严格度优先级）
 * → 等级(level) + 储存方式(storageMode) + 依据(basis) + 置信度(confidence)。</p>
 *
 * <p>数据实况（2026-12-11 实测）：hazard_category 覆盖 3115/3138，
 * 而 incompatible_materials 仅 191 条有值，故禁配物文本只作补充，不作主判据。</p>
 *
 * @author ruoyi
 * @date 2026-12-11
 */
@Component
public class MsdsCompatibilityRuleEngine
{
    public static final String RULE_VERSION = "GB15603-2022.v1";

    /** 等级严格度：数字越大越严格 */
    private static final Map<String, Integer> LEVEL_RANK = new LinkedHashMap<String, Integer>();
    static
    {
        LEVEL_RANK.put("SEGREGATED", 1);   // 隔离/可混存
        LEVEL_RANK.put("CUT_OFF", 2);      // 隔开
        LEVEL_RANK.put("SEPARATE", 3);     // 分离
        LEVEL_RANK.put("TABOO", 4);        // 禁忌(最高)
        LEVEL_RANK.put("UNKNOWN", 0);      // 需人工复核
    }

    /** 类别关键词 → 场景标签（顺序首次命中；一个类别可命中多个标签） */
    private static final List<CatMap> CAT_MAP = Arrays.asList(
        new CatMap("爆炸物",          new String[]{"EXPLOSIVE"}),
        new CatMap("爆炸品",          new String[]{"EXPLOSIVE"}),
        new CatMap("自反应物质",       new String[]{"SELF_REACTIVE"}),
        new CatMap("有机过氧化物",     new String[]{"OXIDIZER","ORGANIC"}),
        new CatMap("遇湿易燃",        new String[]{"WATER_REACTIVE"}),
        new CatMap("遇水放出易燃",     new String[]{"WATER_REACTIVE"}),
        new CatMap("自燃物品",        new String[]{"PYROPHORIC"}),
        new CatMap("自燃固体",        new String[]{"PYROPHORIC"}),
        new CatMap("自燃液体",        new String[]{"PYROPHORIC"}),
        new CatMap("氧化性气体",      new String[]{"OXIDIZING_GAS","OXIDIZER"}),
        new CatMap("氧化剂",          new String[]{"OXIDIZER"}),
        new CatMap("易燃气体",        new String[]{"FLAMMABLE_GAS","FLAMMABLE"}),
        new CatMap("有毒气体",        new String[]{"ACUTE_TOXIC_GAS","TOXIC"}),
        new CatMap("不燃气体",        new String[]{"INERT_GAS"}),
        new CatMap("低闪点易燃液体",   new String[]{"FLAMMABLE","ORGANIC"}),
        new CatMap("中闪点易燃液体",   new String[]{"FLAMMABLE","ORGANIC"}),
        new CatMap("高闪点易燃液体",   new String[]{"FLAMMABLE","ORGANIC"}),
        new CatMap("易燃液体",        new String[]{"FLAMMABLE","ORGANIC"}),
        new CatMap("易燃固体",        new String[]{"FLAMMABLE"}),
        new CatMap("酸性腐蚀品",      new String[]{"ACID","CORROSIVE"}),
        new CatMap("碱性腐蚀品",      new String[]{"BASE","CORROSIVE"}),
        new CatMap("其它腐蚀品",      new String[]{"CORROSIVE"}),
        new CatMap("腐蚀性物品",      new String[]{"CORROSIVE"}),
        new CatMap("腐蚀性品",        new String[]{"CORROSIVE"}),
        new CatMap("腐蚀品",          new String[]{"CORROSIVE"}),
        new CatMap("剧毒",            new String[]{"TOXIC"}),
        new CatMap("毒害品",          new String[]{"TOXIC"}),
        new CatMap("急性毒性",        new String[]{"TOXIC"}),
        // 具体物质名补充（针对清单里能匹配到品名但类别缺失的高风险物质）
        new CatMap("氰化",            new String[]{"CYANIDE","TOXIC"}),
        new CatMap("硫化钠",          new String[]{"SULFIDE"}),
        new CatMap("次氯酸",          new String[]{"HYPOCHLORITE","OXIDIZER"}),
        new CatMap("高锰酸钾",        new String[]{"OXIDIZER"}),
        new CatMap("高氯酸",          new String[]{"OXIDIZER","ACID"}),
        new CatMap("硝酸铵",          new String[]{"OXIDIZER"}),
        new CatMap("过氧化氢",        new String[]{"OXIDIZER"}),
        new CatMap("金属钠",          new String[]{"WATER_REACTIVE","METAL_FIRE"}),
        new CatMap("金属钾",          new String[]{"WATER_REACTIVE","METAL_FIRE"})
    );

    /** 分区桶：场景标签 → 柜位类型（推荐分区图） */
    private static final String[][] ZONE_DEF = {
        {"ACID", "酸类柜"},
        {"BASE", "碱类柜"},
        {"OXIDIZER", "氧化剂柜"},
        {"FLAMMABLE", "易燃有机柜"},
        {"WATER_REACTIVE", "遇水反应品柜"},
        {"TOXIC", "剧毒品柜"},
        {"EXPLOSIVE", "爆炸品专库"},
        {"CORROSIVE", "腐蚀品柜"},
        {"INERT_GAS", "不燃气体区"},
        {"GENERAL", "一般试剂柜"}
    };

    /**
     * 危险类别串 → 场景标签集合（归一化 + 拆分 + 过滤噪音）
     */
    public Set<String> toSceneTags(String hazardCategory, String productName)
    {
        Set<String> tags = new LinkedHashSet<String>();
        List<String> tokens = splitClasses(hazardCategory);
        for (String token : tokens)
        {
            for (CatMap m : CAT_MAP)
            {
                if (token.contains(m.keyword))
                {
                    Collections.addAll(tags, m.tags);
                }
            }
        }
        // 品名补充（类别缺失时按名称识别高风险物质）
        if (!isEmpty(productName))
        {
            for (CatMap m : CAT_MAP)
            {
                if (productName.contains(m.keyword) && isNameRule(m.keyword))
                {
                    Collections.addAll(tags, m.tags);
                }
            }
        }
        if (tags.isEmpty())
        {
            tags.add("UNKNOWN");
        }
        return tags;
    }

    /** 仅这些关键词允许按品名补充（避免"酸"这类泛词误伤） */
    private boolean isNameRule(String keyword)
    {
        return "氰化".equals(keyword) || "硫化钠".equals(keyword) || "次氯酸".equals(keyword)
            || "高锰酸钾".equals(keyword) || "高氯酸".equals(keyword) || "硝酸铵".equals(keyword)
            || "过氧化氢".equals(keyword) || "金属钠".equals(keyword) || "金属钾".equals(keyword)
            || "剧毒".equals(keyword);
    }

    /**
     * 逐对判定：按规则严格度取最严命中。
     */
    public Decision decide(Set<String> tagsA, Set<String> tagsB, String incompatA, String incompatB,
                           List<MsdsCompatRule> rules)
    {
        Set<String> a = tagsA == null ? Collections.<String>emptySet() : tagsA;
        Set<String> b = tagsB == null ? Collections.<String>emptySet() : tagsB;
        if (a.contains("UNKNOWN") || b.contains("UNKNOWN"))
        {
            Decision d = new Decision();
            d.level = "UNKNOWN";
            d.storageMode = null;
            d.basis = "危险类别为无资料/无法识别，需人工复核";
            d.confidence = "low";
            d.remark = "数据不足，不给出自动判定";
            return d;
        }

        Decision best = null;
        List<MsdsCompatRule> ordered = new ArrayList<MsdsCompatRule>(rules);
        Collections.sort(ordered, new java.util.Comparator<MsdsCompatRule>() {
            public int compare(MsdsCompatRule x, MsdsCompatRule y)
            {
                int rx = rank(x.getLevel());
                int ry = rank(y.getLevel());
                if (rx != ry) return ry - rx; // 严格度高的在前
                int sx = x.getSort() == null ? 0 : x.getSort();
                int sy = y.getSort() == null ? 0 : y.getSort();
                return sx - sy;
            }
        });

        for (MsdsCompatRule rule : ordered)
        {
            if (rule.getEnabled() == null || rule.getEnabled() != 1)
            {
                continue;
            }
            if (matchPair(rule, a, b))
            {
                // 等级与储存方式分别取各自最严：
                // 剧毒(SEPARATE→分离) 与 遇酸产毒(TABOO→隔开) 同时命中时，
                // 等级取 TABOO，但物理隔离应取更严格的「分离」(DETACHED > CUT_OFF > ISOLATED)。
                String lv = rule.getLevel();
                String mode = rule.getStorageMode();
                if (best == null)
                {
                    Decision d = new Decision();
                    d.level = lv;
                    d.storageMode = mode;
                    d.basis = rule.getBasisText();
                    d.confidence = "high";
                    d.remark = null;
                    best = d;
                }
                else
                {
                    if (rank(lv) > rank(best.level))
                    {
                        best.level = lv;
                        best.basis = rule.getBasisText();
                    }
                    if (modeRank(mode) > modeRank(best.storageMode))
                    {
                        best.storageMode = mode;
                    }
                }
            }
        }

        // 禁配物文本补充（仅当规则未命中且文本明确提到对方类别）
        if (best == null)
        {
            String hint = incompatHint(incompatA, tagsB);
            if (hint == null)
            {
                hint = incompatHint(incompatB, tagsA);
            }
            if (hint != null)
            {
                Decision d = new Decision();
                d.level = "TABOO";
                d.storageMode = "CUT_OFF";
                d.basis = "SDS 禁配物原文提示：" + hint;
                d.confidence = "mid";
                d.remark = "文本推断，建议人工复核";
                best = d;
            }
        }

        if (best == null)
        {
            Decision d = new Decision();
            d.level = "SEGREGATED";
            d.storageMode = "ISOLATED";
            d.basis = "GB 15603-2022 §5.1 非禁忌物品隔离储存";
            d.confidence = "mid";
            d.remark = "未见明确禁忌，仍须核对各物质 SDS 第10节";
            best = d;
        }
        return best;
    }

    private boolean matchPair(MsdsCompatRule rule, Set<String> a, Set<String> b)
    {
        String sa = rule.getSceneA();
        String sb = rule.getSceneB();
        if (isEmpty(sa) || isEmpty(sb))
        {
            return false;
        }
        boolean aHit = "*".equals(sa) || a.contains(sa);
        boolean bHit = "*".equals(sb) || b.contains(sb);
        // 对称匹配（A×B 与 B×A 等价）
        boolean aHit2 = "*".equals(sa) || b.contains(sa);
        boolean bHit2 = "*".equals(sb) || a.contains(sb);
        return (aHit && bHit) || (aHit2 && bHit2);
    }

    private String incompatHint(String incompatText, Set<String> otherTags)
    {
        if (isEmpty(incompatText))
        {
            return null;
        }
        Map<String, String> words = new LinkedHashMap<String, String>();
        words.put("氧化剂", "氧化剂");
        words.put("还原剂", "还原剂");
        words.put("强酸", "强酸");
        words.put("强碱", "强碱");
        words.put("酸类", "酸类");
        words.put("碱类", "碱类");
        words.put("易燃", "易燃物");
        for (Map.Entry<String, String> e : words.entrySet())
        {
            if (incompatText.contains(e.getKey()) && containsAny(otherTags, e.getKey()))
            {
                return e.getValue();
            }
        }
        return null;
    }

    private boolean containsAny(Set<String> tags, String word)
    {
        if ("氧化剂".equals(word)) return tags.contains("OXIDIZER");
        if ("还原剂".equals(word)) return tags.contains("REDUCTANT");
        if ("强酸".equals(word) || "酸类".equals(word)) return tags.contains("ACID");
        if ("强碱".equals(word) || "碱类".equals(word)) return tags.contains("BASE");
        if ("易燃物".equals(word)) return tags.contains("FLAMMABLE");
        return false;
    }

    private int rank(String level)
    {
        Integer v = LEVEL_RANK.get(level);
        return v == null ? 0 : v;
    }

    /** 物理隔离严格度：分离 > 隔开 > 隔离（GB 15603-2022 §3.3/3.4/3.5） */
    private int modeRank(String mode)
    {
        if (mode == null) return 0;
        if ("DETACHED".equals(mode)) return 3;
        if ("CUT_OFF".equals(mode)) return 2;
        if ("ISOLATED".equals(mode)) return 1;
        return 0;
    }

    /**
     * 生成推荐分区布局（按主场景标签分桶；取第一个非 UNKNOWN 标签）
     */
    public List<Map<String, Object>> buildLayout(List<Map<String, Object>> items)
    {
        Map<String, List<String>> buckets = new LinkedHashMap<String, List<String>>();
        for (String[] def : ZONE_DEF)
        {
            buckets.put(def[1], new ArrayList<String>());
        }
        for (Map<String, Object> item : items)
        {
            String name = String.valueOf(item.get("name"));
            @SuppressWarnings("unchecked")
            Set<String> tags = (Set<String>) item.get("tags");
            String zone = pickZone(tags);
            List<String> members = buckets.get(zone);
            if (members == null)
            {
                members = buckets.get("一般试剂柜");
            }
            members.add(name);
        }
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Map.Entry<String, List<String>> e : buckets.entrySet())
        {
            if (e.getValue().isEmpty())
            {
                continue;
            }
            Map<String, Object> zone = new LinkedHashMap<String, Object>();
            zone.put("zone", e.getKey());
            zone.put("members", e.getValue());
            result.add(zone);
        }
        return result;
    }

    private String pickZone(Set<String> tags)
    {
        if (tags == null || tags.isEmpty())
        {
            return "一般试剂柜";
        }
        for (String[] def : ZONE_DEF)
        {
            if (tags.contains(def[0]))
            {
                return def[1];
            }
        }
        return "一般试剂柜";
    }

    public List<String> splitClasses(String raw)
    {
        List<String> result = new ArrayList<String>();
        if (isEmpty(raw))
        {
            return result;
        }
        String s = raw.replaceAll("[\\s\u3000]+", "");
        s = s.replace("，", ",").replace("；", ";").replace("（", "(").replace("）", ")");
        s = s.replaceAll("[。.;；]+$", "");
        for (String part : s.split("[;,、]"))
        {
            String token = part.trim();
            if (isEmpty(token) || "无资料".equals(token) || token.startsWith("侵入途径")
                || "无".equals(token) || "-".equals(token))
            {
                continue;
            }
            result.add(token);
        }
        return result;
    }

    private boolean isEmpty(String s)
    {
        return s == null || s.trim().isEmpty();
    }

    /** 类别关键词映射 */
    private static class CatMap
    {
        final String keyword;
        final String[] tags;
        CatMap(String keyword, String[] tags) { this.keyword = keyword; this.tags = tags; }
    }

    /** 判定结果 */
    public static class Decision
    {
        public String level;
        public String storageMode;
        public String basis;
        public String confidence;
        public String remark;
    }
}
