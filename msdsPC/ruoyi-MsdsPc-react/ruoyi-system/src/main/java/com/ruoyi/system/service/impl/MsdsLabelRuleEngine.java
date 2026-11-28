package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.system.domain.MsdsLabelElement;
import com.ruoyi.system.domain.MsdsLabelPhrase;

/**
 * 标签法规要素规则引擎
 *
 * <p>依据 GB 15258-2009《化学品安全标签编写规定》从 MSDS 源数据推导：</p>
 * <ul>
 *   <li>警示词：GB 15258-2009 表1「警示词与化学品危险性类别对应关系」；</li>
 *   <li>象形图：危险性类别 → GHS 象形图映射，最多 2 个，
 *       并执行「骷髅与感叹号互斥」「腐蚀与刺激感叹号互斥」「物理危险优先」三条规则；</li>
 *   <li>危险性说明(H)：由类别映射出标准危害词，命中附录A 完全同义短语时改用标准措辞；</li>
 *   <li>防范措施(P)：预防 / 事故响应 / 安全储存 / 废弃处置四段，
 *       由附录B 短语库 + MSDS 对应章节原文首句组装。</li>
 * </ul>
 *
 * <p>本类为纯函数式推导，不访问数据库，便于批量跑全库与单元评测。</p>
 *
 * @author ruoyi
 * @date 2026-11-26
 */
@Component
public class MsdsLabelRuleEngine
{
    /** 规则引擎版本（规则变更即升版，落库要素与当前版本不一致时自动重算） */
    public static final String RULE_VERSION = "GB15258-2009.v9";

    /** 要素序列化用 JSON 序列化器（线程安全） */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /** 象形图排布优先序：物理危险在前，其次健康危险，最后环境危害（GHS 推荐顺序） */
    private static final Map<String, Integer> PICTOGRAM_PRIORITY = new LinkedHashMap<>();

    static
    {
        PICTOGRAM_PRIORITY.put("GHS01", 1);
        PICTOGRAM_PRIORITY.put("GHS02", 2);
        PICTOGRAM_PRIORITY.put("GHS03", 3);
        PICTOGRAM_PRIORITY.put("GHS04", 4);
        PICTOGRAM_PRIORITY.put("GHS05", 5);
        PICTOGRAM_PRIORITY.put("GHS06", 6);
        PICTOGRAM_PRIORITY.put("GHS08", 7);
        PICTOGRAM_PRIORITY.put("GHS07", 8);
        PICTOGRAM_PRIORITY.put("GHS09", 9);
    }

    /** 象形图中文名 */
    private static final Map<String, String> PICTOGRAM_NAMES = new LinkedHashMap<>();

    static
    {
        PICTOGRAM_NAMES.put("GHS01", "爆炸物");
        PICTOGRAM_NAMES.put("GHS02", "易燃");
        PICTOGRAM_NAMES.put("GHS03", "氧化性");
        PICTOGRAM_NAMES.put("GHS04", "压缩气体");
        PICTOGRAM_NAMES.put("GHS05", "腐蚀");
        PICTOGRAM_NAMES.put("GHS06", "急性毒性");
        PICTOGRAM_NAMES.put("GHS07", "感叹号");
        PICTOGRAM_NAMES.put("GHS08", "健康危害");
        PICTOGRAM_NAMES.put("GHS09", "环境危害");
    }

    /** 危险性类别 → 象形图/警示词/场景标签 的映射规则（按顺序首次命中） */
    private static final List<ClassRule> CLASS_RULES = Arrays.asList(
        new ClassRule("爆炸品",        new String[]{"GHS01"},            "danger",  "EXPLOSIVE",   "易爆"),
        new ClassRule("易燃气体",      new String[]{"GHS04"},            "danger",  "FLAMMABLE",   "易燃气体"),
        new ClassRule("不燃气体",      new String[]{"GHS04"},            "warning", "GAS",         "不燃气体"),
        new ClassRule("有毒气体",      new String[]{"GHS04", "GHS06"},   "danger",  "TOXIC,GAS",   "有毒气体"),
        // 易燃液体（第3类）的警示词与危险性说明一律按实测闪点分级，
        // 规则表里的 signalWord 留空表示「需按闪点精修」，缺闪点时回退到类别标签隐含级别
        new ClassRule("低闪点易燃液体", new String[]{"GHS02"},           "",        "FLAMMABLE",   "易燃"),
        new ClassRule("中闪点易燃液体", new String[]{"GHS02"},           "",        "FLAMMABLE",   "易燃"),
        new ClassRule("高闪点易燃液体", new String[]{"GHS02"},           "",        "FLAMMABLE",   "可燃"),
        new ClassRule("高闪点液体",    new String[]{"GHS02"},           "",        "FLAMMABLE",   "可燃"),
        new ClassRule("易燃液体",      new String[]{"GHS02"},           "",        "FLAMMABLE",   "易燃"),
        new ClassRule("易燃固体",      new String[]{"GHS02"},           "warning", "FLAMMABLE",   "易燃"),
        new ClassRule("自燃物品",      new String[]{"GHS02"},           "warning", "PYROPHORIC",  "自燃"),
        new ClassRule("遇湿易燃物品",  new String[]{"GHS02"},           "warning", "WATER_REACTIVE", "遇湿易燃"),
        new ClassRule("有机过氧化物",  new String[]{"GHS03"},           "danger",  "OXIDIZER",    "强氧化性"),
        new ClassRule("氧化剂",        new String[]{"GHS03"},           "danger",  "OXIDIZER",    "强氧化性"),
        new ClassRule("毒害品",        new String[]{"GHS06"},           "",        "TOXIC",       "有毒"),
        new ClassRule("酸性腐蚀品",    new String[]{"GHS05"},           "",        "CORROSIVE",   "强腐蚀性"),
        new ClassRule("碱性腐蚀品",    new String[]{"GHS05"},           "warning", "CORROSIVE",   "具腐蚀性"),
        // GB 15258-2009 表1：注意 ← 其它腐蚀品
        new ClassRule("其它腐蚀品",    new String[]{"GHS05"},           "notice",  "CORROSIVE",   "具腐蚀性"),
        new ClassRule("腐蚀性物质",    new String[]{"GHS05"},           "",        "CORROSIVE",   "强腐蚀性"),
        new ClassRule("腐蚀品",        new String[]{"GHS05"},           "",        "CORROSIVE",   "强腐蚀性"),
        // GB 12268 第8类在库中的另一种写法（实测有「第8类腐蚀性物品」「第8类腐蚀性品」）
        new ClassRule("腐蚀性物品",    new String[]{"GHS05"},           "warning", "CORROSIVE",   "具腐蚀性"),
        new ClassRule("第8类腐蚀性品", new String[]{"GHS05"},          "warning", "CORROSIVE",   "具腐蚀性"),
        // 爆炸物 / 自反应物质（库里有「第1.1类爆炸物」「爆炸物,类别1.1项」「第4.1类自反应物质和混合物」）
        new ClassRule("爆炸物",        new String[]{"GHS01"},           "danger",  "EXPLOSIVE",   "易爆"),
        new ClassRule("自反应物质",    new String[]{"GHS01"},           "danger",  "EXPLOSIVE",   "易爆"),
        new ClassRule("剧毒化学品",    new String[]{"GHS06"},           "danger",  "TOXIC",       "高毒"),
        // GB 30000-2013 水生急性毒性（规则 v7 补齐 GHS09）
        // ⚠ 本组必须排在「急性毒性,类别N」之前：否则 token「水生急性毒性,类别1」
        //   会先命中「急性毒性,类别1」被误判为毒害品（字符串包含关系）
        // ⚠ 规则 v9 修正（法规核实）：GB 30000.28-2013《化学品分类和标签规范 第18部分... 第28部分：对水生环境的危害》
        //   不设信号词（环境危害仅配象形图 GHS09 + 危险性说明 H400~H412）；
        //   GB 15258-2009 表1 亦无任何水生毒性行。
        //   → 水生毒性只贡献象形图，绝不改变警示词（v8 曾误把急性水生毒性类别1 升为「危险」）
        new ClassRule("水生急性毒性,类别1", new String[]{"GHS09"},      "none",    "AQUATIC",     "对水生环境危害极大"),
        new ClassRule("水生急性毒性,类别2", new String[]{"GHS09"},      "none",    "AQUATIC",     "对水生环境有害"),
        // GB 30000-2013 分类表述：急性毒性（按类别号）
        new ClassRule("急性毒性,类别1", new String[]{"GHS06"},          "danger",  "TOXIC",       "高毒"),
        new ClassRule("急性毒性,类别2", new String[]{"GHS06"},          "danger",  "TOXIC",       "高毒"),
        // GB 30000.18-2013 §6.3 信号词：急性毒性类别 1、2、3 → 「危险」；类别 4、5 → 「警告」
        new ClassRule("急性毒性,类别3", new String[]{"GHS06"},          "danger",  "TOXIC",       "有毒"),
        new ClassRule("急性毒性,类别4", new String[]{"GHS07"},          "warning", "IRRITANT",    "有害"),
        new ClassRule("急性毒性类别1",  new String[]{"GHS06"},          "danger",  "TOXIC",       "高毒"),
        new ClassRule("急性毒性类别2",  new String[]{"GHS06"},          "danger",  "TOXIC",       "高毒"),
        new ClassRule("急性毒性类别3",  new String[]{"GHS06"},          "danger",  "TOXIC",       "有毒"),
        new ClassRule("急性毒性类别4",  new String[]{"GHS07"},          "warning", "IRRITANT",    "有害"),
        new ClassRule("急毒性,类别1",   new String[]{"GHS06"},          "danger",  "TOXIC",       "高毒"),
        new ClassRule("急毒性,类别2",   new String[]{"GHS06"},          "danger",  "TOXIC",       "高毒"),
        new ClassRule("急毒性,类别3",   new String[]{"GHS06"},          "danger",  "TOXIC",       "有毒"),
        new ClassRule("急毒性,类别4",   new String[]{"GHS07"},          "warning", "IRRITANT",    "有害"),
        new ClassRule("急性经口毒性",   new String[]{"GHS07"},          "warning", "IRRITANT",    "有害"),
        new ClassRule("吞咽有害",       new String[]{"GHS07"},          "warning", "IRRITANT",    "有害"),
        // GB 30000-2013 分类表述：皮肤腐蚀 / 眼损伤
        new ClassRule("严重眼损伤/眼刺激,类别1", new String[]{"GHS05"}, "danger", "CORROSIVE", "强腐蚀性"),
        new ClassRule("严重眼损伤/眼刺激类别1",  new String[]{"GHS05"}, "danger", "CORROSIVE", "强腐蚀性"),
        new ClassRule("严重眼损伤",     new String[]{"GHS05"},          "danger",  "CORROSIVE",   "强腐蚀性"),
        new ClassRule("皮肤腐蚀/刺激,类别1",    new String[]{"GHS05"}, "danger", "CORROSIVE",   "强腐蚀性"),
        new ClassRule("皮肤腐蚀/刺激类别1",     new String[]{"GHS05"}, "danger", "CORROSIVE",   "强腐蚀性"),
        new ClassRule("皮肤腐蚀/刺激,类别2",    new String[]{"GHS07"}, "warning", "IRRITANT",  "具刺激性"),
        new ClassRule("皮肤腐蚀/刺激类别2",     new String[]{"GHS07"}, "warning", "IRRITANT",  "具刺激性"),
        // GB 30000.19-2013 皮肤腐蚀/刺激 类别3 不设信号词；
        // GB 15258-2009 表1：注意 ← 其它腐蚀品 → 取「注意」
        new ClassRule("皮肤腐蚀/刺激,类别3",    new String[]{"GHS07"}, "notice",  "IRRITANT",  "具刺激性"),
        new ClassRule("皮肤腐蚀/刺激类别3",     new String[]{"GHS07"}, "notice",  "IRRITANT",  "具刺激性"),
        new ClassRule("眼损伤/眼刺激,类别2",     new String[]{"GHS07"}, "warning", "IRRITANT", "具刺激性"),
        new ClassRule("眼损伤/眼刺激类别2",      new String[]{"GHS07"}, "warning", "IRRITANT", "具刺激性"),
        new ClassRule("皮肤刺激性第2类",         new String[]{"GHS07"}, "warning", "IRRITANT", "具刺激性"),
        new ClassRule("眼刺激性第2类",           new String[]{"GHS07"}, "warning", "IRRITANT", "具刺激性"),
        // ---- GB 30000-2013 慢性健康危害（规则 v7 补齐 GHS08）----
        // 致癌性 1A/1B → GHS08 + 危险；类别2 仅警示词，无象形图
        new ClassRule("致癌性,类别1",           new String[]{"GHS08"}, "danger",  "CHRONIC", "致癌"),
        new ClassRule("致癌性,类别2",           new String[]{},        "warning", "CHRONIC", "疑似致癌"),
        new ClassRule("生殖毒性,类别1",         new String[]{"GHS08"}, "danger",  "CHRONIC", "生殖毒性"),
        new ClassRule("生殖毒性,类别2",         new String[]{},        "warning", "CHRONIC", "生殖毒性"),
        new ClassRule("特定靶器官毒性,类别1",   new String[]{"GHS08"}, "danger",  "CHRONIC", "靶器官毒性"),
        new ClassRule("特定靶器官毒性,类别2",   new String[]{},        "warning", "CHRONIC", "靶器官毒性")
    );

    /**
     * 噪音值（整体等于）：这些不是危险性类别，整条判为「未登记危险性类别」
     *
     * <p>注意：不能用「包含」判定。库里的合法写法如「第6.1类 毒害品（急性毒性-口服，类别2）」
     * 含连字符，用包含判定会把整条误杀（实测 82 条）。</p>
     */
    private static final Set<String> CATEGORY_NOISE_EXACT = new LinkedHashSet<>(Arrays.asList(
        "无资料", "无", "未分类", "待定", "未知", "不详", "-", "—", "/", "／", "无危险", "不适用"));

    /** 噪音片段（包含即命中）：污染值与占位语 */
    private static final List<String> CATEGORY_NOISE_FRAGMENT = Arrays.asList(
        "侵入途径", "根据GB", "根据gb", "详见", "见第", "见下", "参见");

    /** LD50 / LC50 数值抽取（含单位约束，避免把「方法参考OECD TG 403」误判为数值） */
    private static final Pattern LD50_PATTERN = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)\\s*(mg|μg|g|ug)\\s*[／/]?\\s*(kg|L|m3|㎥|升)", Pattern.CASE_INSENSITIVE);

    /** 闪点数值抽取 */
    private static final Pattern FLASH_POINT_PATTERN = Pattern.compile("(-?[0-9]+(?:\\.[0-9]+)?)");

    /** 不可用数值的关键词 */
    private static final List<String> VALUE_ABSENT = Arrays.asList("无资料", "未查到", "不适用", "暂无", "未见报道", "未见", "未报");

    /**
     * 危险性类别映射规则
     */
    public static class ClassRule
    {
        /** 类别关键词（在规范化后的类别串中做包含匹配） */
        private final String keyword;
        /** 象形图 */
        private final String[] pictograms;
        /** 警示词，空串表示需要用实测数据精修 */
        private final String signalWord;
        /** 场景标签 */
        private final String sceneTags;
        /** 标准危害词（H 语句用词） */
        private final String hazardTerm;

        ClassRule(String keyword, String[] pictograms, String signalWord, String sceneTags, String hazardTerm)
        {
            this.keyword = keyword;
            this.pictograms = pictograms;
            this.signalWord = signalWord;
            this.sceneTags = sceneTags;
            this.hazardTerm = hazardTerm;
        }

        public String getKeyword() { return keyword; }
        public String[] getPictograms() { return pictograms; }
        public String getSignalWord() { return signalWord; }
        public String getSceneTags() { return sceneTags; }
        public String getHazardTerm() { return hazardTerm; }
    }

    /**
     * 推导上下文（由 Service 从各章节表取数后填充）
     */
    public static class Context
    {
        /** 危险性类别原始串 */
        public String hazardCategory;
        /** 健康危害 */
        public String healthHazards;
        /** 环境危害 */
        public String environmentalHazards;
        /** 燃爆危险 */
        public String fireExplosionHazards;
        /** 操作处置注意事项 */
        public String handlingPrecautions;
        /** 储存注意事项 */
        public String storagePrecautions;
        /** 泄漏应急程序 */
        public String emergencyProcedures;
        /** 适用灭火介质 */
        public String suitableExtinguishingMedia;
        /** 废弃处置方法 */
        public String disposalMethod;
        /** 闪点 */
        public String flashPoint;
        /** 闪点（消防章节，理化为空时的补充来源） */
        public String fireFlashPoint;
        /** 经口 LD50 */
        public String ld50Oral;
        /** 吸入 LC50 */
        public String lc50Inhalation;
        /** 急性毒性原文（装的是 LD50 / LC50 原文与毒级描述） */
        public String acuteToxicity;
        /** 皮肤刺激 / 腐蚀 */
        public String skinIrritation;
        /** 眼损伤 / 眼刺激 */
        public String eyeIrritation;
        /** 致癌性 */
        public String carcinogenicity;
        /** 生殖毒性 */
        public String reproductiveToxicity;
        /** 特定靶器官毒性 */
        public String specificTargetOrgan;
        /** 是否命中《危险化学品目录》剧毒条目 */
        public boolean toxicCatalogHit;
        /** 标准短语库 */
        public List<MsdsLabelPhrase> phrases = new ArrayList<>();
    }

    /**
     * 推导法规要素
     *
     * @param ctx 上下文
     * @return 法规要素（未落库）
     */
    public MsdsLabelElement infer(Context ctx)
    {
        MsdsLabelElement element = new MsdsLabelElement();
        element.setElementSource("AUTO_RULE");
        element.setRuleVersion(RULE_VERSION);
        element.setConfirmed(0);

        List<String> tokens = splitClasses(ctx.hazardCategory);
        // 规则 v7：危险性类别不可用（空 / 无资料 / 被「侵入途径：」污染）时，
        // 按 GB 30000-2013 的法定判定依据，从同一条记录的其他章节反推 GHS 类别
        boolean derivedFromSources = false;
        boolean derivedQuantitative = false;
        String derivedReason = null;
        if (tokens.isEmpty())
        {
            DerivedCategories derived = deriveCategoriesFromSources(ctx);
            tokens = derived.tokens;
            derivedFromSources = !tokens.isEmpty();
            derivedQuantitative = derived.quantitative;
            derivedReason = derived.reason();
        }
        Set<String> sceneTags = new LinkedHashSet<>();
        Set<String> hazardTerms = new LinkedHashSet<>();
        Set<String> pictogramSet = new LinkedHashSet<>();
        String signalWord = "";
        boolean levelKnown = true;
        boolean levelConflict = false;

        for (String token : tokens)
        {
            ClassRule rule = matchRule(token);
            if (rule == null)
            {
                continue;
            }
            Collections_addAll(sceneTags, rule.getSceneTags().split(","));
            Collections_addAll(pictogramSet, rule.getPictograms());

            String word;
            if (isFlammableLiquid(rule))
            {
                // 易燃液体：警示词与危险性说明统一按实测闪点分级
                // GB 15258-2009 表1：闪点<23 危险 / 23~60 警告 / >60 不设警示词；
                // 附录A：H225 高度易燃 / H226 易燃 / H224 可燃。
                // 源数据里「类别标签」与「实测闪点」时有冲突（实测从不比类别宽松），以实测为准，
                // 冲突项降为中置信度交人工复核。
                Double fp = parseFlashPoint(ctx.flashPoint);
                if (fp != null)
                {
                    word = signalWordByFlashPoint(fp);
                    hazardTerms.add(hazardTermByFlashPoint(fp));
                    if (!word.equals(categorySignalWord(rule)))
                    {
                        levelConflict = true;
                    }
                    if (fp > 93)
                    {
                        // GB 30000.7-2013：闪点 > 93℃ 不构成易燃液体类别（类别4 无象形图、无信号词）
                        // → 撤掉易燃象形图 GHS02，级别判为未知交人工复核
                        pictogramSet.remove("GHS02");
                        levelKnown = false;
                    }
                }
                else
                {
                    // 无实测闪点：回退到类别标签隐含的级别
                    word = categorySignalWord(rule);
                    hazardTerms.add(rule.getHazardTerm());
                }
            }
            else
            {
                hazardTerms.add(rule.getHazardTerm());
                word = rule.getSignalWord();
                if ("none".equals(word))
                {
                    // 规则显式声明「该危险性不贡献警示词」
                    // （如 GB 30000.28 对水生环境的危害不设信号词，GB 15258-2009 表1 亦无水生毒性行）
                    word = null;
                }
                else if (isEmpty(word))
                {
                    // 该类别的级别需实测数据精修（毒害品用剧毒名录/LD50，腐蚀品按类别）
                    word = refineSignalWord(rule, ctx);
                    if (isEmpty(word))
                    {
                        word = "warning";
                        levelKnown = false;
                    }
                }
            }
            if (word != null)
            {
                signalWord = stronger(signalWord, word);
            }
        }

        // 毒害品命中剧毒名录时，危害词用「高毒」，否则「有毒」
        if (sceneTags.contains("TOXIC"))
        {
            hazardTerms.remove("有毒");
            hazardTerms.add(ctx.toxicCatalogHit ? "高毒" : "有毒");
            if (ctx.toxicCatalogHit)
            {
                signalWord = stronger(signalWord, "danger");
            }
        }

        // 象形图：互斥 + 优先序 + 最多 2 个
        List<String> pictograms = selectPictograms(pictogramSet);

        // 环境危害：文本明确表述水生毒性时补 GHS09
        // 规则 v7 修正：原实现只加了 sceneTags 而没把 GHS09 放进 pictogramSet，象形图永远出不来
        if (!isEmpty(ctx.environmentalHazards) && !pictograms.contains("GHS09")
                && isAquaticToxic(ctx.environmentalHazards))
        {
            sceneTags.add("AQUATIC");
            pictogramSet.add("GHS09");
            pictograms = selectPictograms(pictogramSet);
            // 规则 v9 修正：撤销 v8 的「急性水生毒性类别1 → 危险」升级。
            // 依据 GB 30000.28-2013《对水生环境的危害》不设信号词（仅配象形图 GHS09 与危险性说明 H400~H412），
            // 且 GB 15258-2009 表1 无任何水生毒性行 → 水生毒性只贡献象形图，不得改变警示词。
        }

        // GB 30000 配套要求：象形图与信号词成对出现。
        // 唯一例外是纯环境危害（仅 GHS09，GB 30000.28 对水生环境的危害不设信号词）。
        if (("none".equals(signalWord) || isEmpty(signalWord)) && hasNonEnvironmentalPictogram(pictograms))
        {
            signalWord = "warning";
            levelKnown = false;
        }

        element.setSignalWord(isEmpty(signalWord) ? "none" : signalWord);
        element.setPictogramCodes(pictograms.isEmpty() ? null : String.join(",", pictograms));

        // 置信度：类别未登记 = low；级别靠推断或源数据自相矛盾 = mid；否则 high
        // 规则 v7：类别由其它章节反推而来的一律降级（定量 mid / 文本 low），必须人工确认
        String confidence;
        if (tokens.isEmpty() || pictograms.isEmpty())
        {
            confidence = "low";
        }
        else if (derivedFromSources && !derivedQuantitative)
        {
            confidence = "low";
        }
        else if (derivedFromSources || !levelKnown || levelConflict)
        {
            confidence = "mid";
        }
        else
        {
            confidence = "high";
        }
        element.setConfidence(confidence);

        // 危险性说明 H
        List<String> hStatements = new ArrayList<>(hazardTerms);
        String standardH = findStandardPhrase(ctx.phrases, "A", sceneTags);
        if (!isEmpty(standardH))
        {
            hStatements = new ArrayList<>();
            hStatements.add(standardH);
        }
        if (hStatements.isEmpty() && !isEmpty(ctx.healthHazards))
        {
            String summary = firstSentence(ctx.healthHazards, 60);
            if (!isEmpty(summary))
            {
                hStatements.add(summary);
            }
        }
        // H 语句与 P 语句均以 JSON 存储：标准短语本身含顿号，不能用分隔符切分
        element.setHazardStatements(toJson(hStatements));

        // 防范措施 P（预防 / 事故响应 / 安全储存 / 废弃处置 四段）
        element.setPrecautionaryStatements(toJson(assemblePrecautionary(ctx, sceneTags)));

        // 灭火说明
        String fire = isEmpty(ctx.suitableExtinguishingMedia)
            ? null
            : "适用灭火介质：" + firstSentence(ctx.suitableExtinguishingMedia, 60);
        element.setFireFightingNote(fire);

        StringBuilder remark = new StringBuilder();
        if (tokens.isEmpty())
        {
            remark.append("未登记有效的危险性类别");
        }
        else if (derivedFromSources)
        {
            remark.append("危险性类别由源数据其它章节按 GB 30000-2013 反推（")
                .append(derivedReason).append("），需人工确认");
        }
        else if (!levelKnown)
        {
            remark.append("危险性级别未在源数据中给出，警示词按同类默认取值，需人工确认");
        }
        else if (levelConflict)
        {
            remark.append("源数据的危险性类别与实测闪点矛盾，警示词按实测闪点取值，需人工确认");
        }
        element.setRemark(remark.length() == 0 ? null : remark.toString());

        return element;
    }

    /**
     * 规范化危险性类别串：去空白、去全角空格、去尾部标点
     */
    public String normalizeCategory(String raw)
    {
        if (isEmpty(raw))
        {
            return "";
        }
        String s = raw.replaceAll("[\\s\u3000]+", "");
        s = s.replace("，", ",").replace("；", ";").replace("（", "(").replace("）", ")");
        s = s.replaceAll("[。.;；]+$", "");
        return s.trim();
    }

    /**
     * 拆分多危险性类别（库中存在「第3类易燃液体;第6.1类毒害品;第8类腐蚀性物品」这类并列写法）
     */
    public List<String> splitClasses(String raw)
    {
        List<String> result = new ArrayList<>();
        String normalized = normalizeCategory(raw);
        if (isEmpty(normalized))
        {
            return result;
        }
        for (String part : normalized.split("[;,、]"))
        {
            String token = part.trim();
            if (isEmpty(token))
            {
                continue;
            }
            boolean noise = CATEGORY_NOISE_EXACT.contains(token);
            if (!noise)
            {
                for (String n : CATEGORY_NOISE_FRAGMENT)
                {
                    if (token.contains(n))
                    {
                        noise = true;
                        break;
                    }
                }
            }
            if (!noise)
            {
                result.add(token);
            }
        }
        return result;
    }

    /**
     * 匹配类别规则（顺序命中）
     */
    private ClassRule matchRule(String token)
    {
        for (ClassRule rule : CLASS_RULES)
        {
            if (token.contains(rule.getKeyword()))
            {
                return rule;
            }
        }
        return null;
    }


    /**
     * 是否易燃液体类规则（第3类易燃液体及其高/中/低闪点子类）
     */
    private boolean isFlammableLiquid(ClassRule rule)
    {
        String keyword = rule.getKeyword();
        return keyword != null && (keyword.contains("易燃液体") || keyword.contains("高闪点液体"));
    }

    /**
     * 类别标签隐含的警示词（无实测闪点时的回退值）
     */
    private String categorySignalWord(ClassRule rule)
    {
        String keyword = rule.getKeyword();
        if (keyword != null)
        {
            if (keyword.contains("低闪点"))
            {
                return "danger";
            }
            if (keyword.contains("中闪点"))
            {
                return "warning";
            }
            if (keyword.contains("高闪点"))
            {
                // GB 15258-2009 表1：注意 ← 高闪点液体
                return "notice";
            }
        }
        return "warning";
    }

    /**
     * 闪点分级 → 警示词（GB 15258-2009 表1）
     *
     * <p>表1：危险 ← 低闪点液体 / 警告 ← 中闪点液体 / 注意 ← 高闪点液体。
     * 闪点 &gt; 93℃ 不构成 GB 30000.7 的易燃液体类别，故不设警示词。
     * 规则 v9 修正：原实现 &gt;60℃ 直接返回 none，漏掉了「高闪点液体 → 注意」这一档。</p>
     */
    private String signalWordByFlashPoint(double fp)
    {
        if (fp < 23)
        {
            return "danger";
        }
        if (fp <= 60)
        {
            return "warning";
        }
        if (fp <= 93)
        {
            return "notice";
        }
        return "none";
    }

    /**
     * 闪点分级 → 危险性说明用词（GB 15258-2009 附录A H225/H226/H224）
     */
    private String hazardTermByFlashPoint(double fp)
    {
        if (fp < 23)
        {
            return "高度易燃";
        }
        if (fp <= 60)
        {
            return "易燃";
        }
        return "可燃";
    }
    /**
     * 用实测数据精修警示词
     *
     * <p>规则 v9（法规核实）：
     * <ul>
     *   <li>毒害品按两套法定分档取严 ——
     *       GB 15258-2009 §3.1/3.2/3.3：剧毒品（经口 LD50 ≤5 mg/kg）/ 有毒品（5~50）/ 有害品（50~2000），
     *       分别对应警示词 危险 / 警告 / 注意；
     *       GB 30000.18-2013 §6.3：急性毒性类别 1、2、3 → 危险，类别 4、5 → 警告。
     *       同一 LD50 同时落入两套分档时取「危险性最大」者。</li>
     *   <li>腐蚀品（GB 12268 第8类）在库中未区分一级/二级，无法定级 → 交人工复核
     *       （返回空串使调用方置 levelKnown=false），不臆造级别。</li>
     * </ul></p>
     */
    private String refineSignalWord(ClassRule rule, Context ctx)
    {
        if ("毒害品".equals(rule.getKeyword()))
        {
            if (ctx.toxicCatalogHit)
            {
                return "danger";
            }
            Double ld50 = parseDose(ctx.ld50Oral, "mg/kg");
            if (ld50 != null)
            {
                return acuteToxicitySignalWord(ld50, "mg/kg", 4);
            }
            Double lc50 = parseDose(ctx.lc50Inhalation, "mg/L");
            if (lc50 != null)
            {
                return acuteToxicitySignalWord(lc50, "mg/L", exposureHours(ctx.lc50Inhalation));
            }
            return "warning";
        }
        // 腐蚀品等未分级的类别：级别未知，交人工复核（由调用方置 levelKnown=false）
        // 易燃液体不走这里：已在 infer() 中按实测闪点分级（见 isFlammableLiquid）
        return "";
    }

    /**
     * 急性毒性 → 警示词
     *
     * <p>依据（取严）：
     * <ul>
     *   <li>经口 LD50（mg/kg）—— GB 30000.18-2013 表1：类别1 ≤5 / 类别2 ≤50 / 类别3 ≤300 / 类别4 ≤2000；
     *       §6.3：类别1、2、3 → 危险，类别4、5 → 警告。
     *       GB 15258-2009 §3.1~3.3：剧毒 ≤5 → 危险 / 有毒 ≤50 → 警告 / 有害 ≤2000 → 注意。</li>
     *   <li>吸入 LC50（mg/L，蒸气/气体）—— GB 30000.18-2013 表1（4h 基准）：
     *       类别1 ≤0.5 / 类别2 ≤2.0 / 类别3 ≤10 / 类别4 ≤20；
     *       GB 15258-2009 §3.1~3.3（1h 基准）：剧毒 ≤0.5 / 有毒 ≤2 / 有害 ≤10。</li>
     * </ul></p>
     *
     * @param hours 吸入暴露时长（小时）；1 = 1h 基准（GB 15258），其余按 4h 基准（GB 30000.18 表1）
     */
    private String acuteToxicitySignalWord(double value, String unit, int hours)
    {
        if ("mg/kg".equals(unit))
        {
            if (value <= 5)
            {
                return "danger";
            }
            if (value <= 50)
            {
                // GB 30000 类别2 → 危险；GB 15258 有毒品 → 警告 → 取严
                return "danger";
            }
            if (value <= 300)
            {
                // GB 30000 类别3 → 危险；GB 15258 有害品 → 注意 → 取严
                return "danger";
            }
            if (value <= 2000)
            {
                // GB 30000 类别4 → 警告；GB 15258 有害品 → 注意 → 取严
                return "warning";
            }
            // 超出类别4（类别5：无象形图、无信号词）与「毒害品」类别自相矛盾 → 级别未知，交人工复核
            return "";
        }
        double c4 = (hours == 1) ? 10.0 : 20.0;
        if (value <= 0.5)
        {
            return "danger";
        }
        if (value <= 2.0)
        {
            return "danger";
        }
        if (value <= 10.0)
        {
            return "danger";
        }
        if (value <= c4)
        {
            return "warning";
        }
        // 同上：超出法定阈值与「毒害品」类别自相矛盾 → 交人工复核
        return "";
    }

    /**
     * 是否存在非环境危害象形图
     *
     * <p>环境危害 GHS09 按 GB 30000.28-2013 不设信号词，故纯环境危害是「象形图无信号词」的唯一合法情形。</p>
     */
    private boolean hasNonEnvironmentalPictogram(List<String> pictograms)
    {
        if (pictograms == null)
        {
            return false;
        }
        for (String code : pictograms)
        {
            if (!"GHS09".equals(code))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * 吸入暴露时长识别（小时）：1h / 4h / 24h；无法识别返回 0
     *
     * <p>用于区分 GB 15258-2009 §3.1~3.3 的 1h 阈值口径与 GB 30000.18-2013 表1 的 4h 阈值口径。
     * 注意先判 24h，否则「24h」会被「4h」子串误命中。</p>
     */
    private int exposureHours(String text)
    {
        if (isEmpty(text))
        {
            return 0;
        }
        String t = text.toLowerCase(Locale.ROOT);
        if (t.contains("24h") || t.contains("24 h") || t.contains("24小时") || t.contains("24 小时"))
        {
            return 24;
        }
        if (t.contains("4h") || t.contains("4 h") || t.contains("4小时") || t.contains("4 小时"))
        {
            return 4;
        }
        if (t.contains("1h") || t.contains("1 h") || t.contains("1小时") || t.contains("1 小时") || t.contains("一小时"))
        {
            return 1;
        }
        return 0;
    }

    /**
     * 象形图选择：互斥 → 优先序 → 最多 2 个
     */
    private List<String> selectPictograms(Set<String> candidates)
    {
        Set<String> set = new LinkedHashSet<>(candidates);
        // 骷髅与感叹号互斥
        if (set.contains("GHS06"))
        {
            set.remove("GHS07");
        }
        // 腐蚀存在时，不以感叹号表示皮肤/眼刺激
        if (set.contains("GHS05"))
        {
            set.remove("GHS07");
        }
        List<String> ordered = new ArrayList<>(set);
        ordered.sort((a, b) -> {
            int pa = PICTOGRAM_PRIORITY.containsKey(a) ? PICTOGRAM_PRIORITY.get(a) : 99;
            int pb = PICTOGRAM_PRIORITY.containsKey(b) ? PICTOGRAM_PRIORITY.get(b) : 99;
            return Integer.compare(pa, pb);
        });
        if (ordered.size() > 2)
        {
            return new ArrayList<>(ordered.subList(0, 2));
        }
        return ordered;
    }

    /**
     * 组装防范措施 P（预防 / 事故响应 / 安全储存 / 废弃处置）
     */
    private Map<String, List<String>> assemblePrecautionary(Context ctx, Set<String> sceneTags)
    {
        Map<String, List<String>> result = new LinkedHashMap<>();

        List<String> prevention = new ArrayList<>();
        appendList(prevention, pickPhrases(ctx.phrases, "B", "PREVENTION", sceneTags, 2));
        String handling = firstSentence(ctx.handlingPrecautions, 50);
        if (!isEmpty(handling))
        {
            prevention.add(handling);
        }
        result.put("prevention", prevention);

        List<String> response = new ArrayList<>();
        appendList(response, pickPhrases(ctx.phrases, "B", "RESPONSE", sceneTags, 2));
        String emergency = firstSentence(ctx.emergencyProcedures, 50);
        if (!isEmpty(emergency))
        {
            response.add(emergency);
        }
        result.put("response", response);

        List<String> storage = new ArrayList<>();
        appendList(storage, pickPhrases(ctx.phrases, "B", "STORAGE", sceneTags, 2));
        String storageText = firstSentence(ctx.storagePrecautions, 50);
        if (!isEmpty(storageText))
        {
            storage.add(storageText);
        }
        result.put("storage", storage);

        List<String> disposal = new ArrayList<>();
        String disposalText = firstSentence(ctx.disposalMethod, 60);
        if (!isEmpty(disposalText))
        {
            disposal.add(disposalText);
        }
        result.put("disposal", disposal);

        return result;
    }

    /**
     * 从短语库取指定段落、且与本化学品场景兼容的短语
     */
    private List<String> pickPhrases(List<MsdsLabelPhrase> phrases, String type, String section, Set<String> sceneTags, int limit)
    {
        List<String> result = new ArrayList<>();
        if (phrases == null)
        {
            return result;
        }
        // 同一段落内按「主题前缀」去重：附录B 里存在同一措施的多种措辞
        // （如「远离热源、火种，避免撞击、摩擦」与「远离热源、火种，严禁撞击、摩擦」、
        //  「误食，饮温水，催吐，就医」与「误食，饮温水，催吐，洗胃，就医」），
        // 同时印在标签上属于重复陈述，只保留最先命中的那条。
        Set<String> usedTopics = new LinkedHashSet<>();
        for (MsdsLabelPhrase p : phrases)
        {
            if (result.size() >= limit)
            {
                break;
            }
            if (!type.equals(p.getPhraseType()) || isEmpty(p.getSceneTags()))
            {
                continue;
            }
            String[] tags = p.getSceneTags().split(",");
            boolean hitSection = false;
            boolean compatible = true;
            for (String tag : tags)
            {
                if (section.equals(tag.trim()))
                {
                    hitSection = true;
                }
                else if (!sceneTags.contains(tag.trim()))
                {
                    // 短语带有本化学品不具备的场景标签时不采用
                    compatible = false;
                    break;
                }
            }
            if (hitSection && compatible && !result.contains(p.getContent()))
            {
                String[] topic = topicOf(p.getContent());
                // 主题词（首逗号前）或落脚点（末逗号后）重复，视为同一条措施的另一种措辞
                if (usedTopics.contains(topic[0]) || usedTopics.contains(topic[1]))
                {
                    continue;
                }
                usedTopics.add(topic[0]);
                usedTopics.add(topic[1]);
                result.add(p.getContent());
            }
        }
        return result;
    }

    /**
     * 取措施主题词与落脚点：
     * 「远离热源、火种，避免撞击、摩擦」→「远离热源、火种」 + 「避免撞击、摩擦」
     * 「贮于低温通风处，远离火种、热源」→「贮于低温通风处」 + 「远离火种、热源」
     */
    private String[] topicOf(String content)
    {
        if (isEmpty(content))
        {
            return new String[] { "", "" };
        }
        int first = content.indexOf('，');
        int last = content.lastIndexOf('，');
        String head = first > 0 ? content.substring(0, first) : content;
        String tail = last >= 0 && last < content.length() - 1 ? content.substring(last + 1) : content;
        return new String[] { head, tail };
    }

    /**
     * 查找与场景标签完全一致的标准短语（附录A 完全同义时改用标准措辞）
     */
    private String findStandardPhrase(List<MsdsLabelPhrase> phrases, String type, Set<String> sceneTags)
    {
        if (phrases == null || sceneTags.isEmpty())
        {
            return null;
        }
        for (MsdsLabelPhrase p : phrases)
        {
            if (!type.equals(p.getPhraseType()) || isEmpty(p.getSceneTags()))
            {
                continue;
            }
            Set<String> tags = new LinkedHashSet<>();
            for (String t : p.getSceneTags().split(","))
            {
                tags.add(t.trim());
            }
            if (tags.equals(sceneTags))
            {
                return p.getContent();
            }
        }
        return null;
    }

    /**
     * 取首句并截断
     */
    private String firstSentence(String text, int maxLen)
    {
        if (isEmpty(text))
        {
            return null;
        }
        String s = text.replaceAll("\\s+", " ").trim();
        int end = -1;
        for (int i = 0; i < s.length(); i++)
        {
            char c = s.charAt(i);
            if (c == '。' || c == '；' || c == ';' || c == '\n')
            {
                end = i;
                break;
            }
        }
        String sentence = end > 0 ? s.substring(0, end) : s;
        if (sentence.length() > maxLen)
        {
            sentence = sentence.substring(0, maxLen) + "…";
        }
        return sentence;
    }

    /**
     * 抽取剂量数值（mg/kg 或 mg/L），无法解析时返回 null
     */
    private Double parseDose(String text, String expectUnit)
    {
        if (isEmpty(text))
        {
            return null;
        }
        for (String absent : VALUE_ABSENT)
        {
            if (text.contains(absent))
            {
                return null;
            }
        }
        Matcher m = LD50_PATTERN.matcher(text);
        if (!m.find())
        {
            return null;
        }
        String unit = m.group(2).toLowerCase(Locale.ROOT) + "/" + m.group(3).toLowerCase(Locale.ROOT);
        if (expectUnit.equals("mg/kg") && !unit.startsWith("mg/kg"))
        {
            return null;
        }
        if (expectUnit.equals("mg/L") && !unit.startsWith("mg/l"))
        {
            return null;
        }
        try
        {
            return Double.valueOf(m.group(1));
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    /**
     * 抽取闪点（摄氏度），无法解析时返回 null
     */
    private Double parseFlashPoint(String text)
    {
        if (isEmpty(text))
        {
            return null;
        }
        for (String absent : VALUE_ABSENT)
        {
            if (text.contains(absent))
            {
                return null;
            }
        }
        // 形如 ">60" 的下界不能用于分级
        String t = text.trim();
        if (t.startsWith(">") || t.startsWith("≥") || t.startsWith("大于"))
        {
            return null;
        }
        Matcher m = FLASH_POINT_PATTERN.matcher(t);
        if (!m.find())
        {
            return null;
        }
        try
        {
            return Double.valueOf(m.group(1));
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    /**
     * 取两个警示词中较强的一个（危险 > 警告 > 注意 > 无）
     *
     * <p>规则 v9：GB 15258-2009 §4.2.2 规定用「危险」「警告」「注意」三个词警示，
     * 故在 danger / warning / none 之外补入 notice（注意）。
     * GB 15258 §4.2.2 同时规定：存在两种及以上危险性时，用危险性最大的警示词。</p>
     */
    private String stronger(String a, String b)
    {
        return weight(b) > weight(a) ? b : a;
    }

    private int weight(String word)
    {
        if ("danger".equals(word))
        {
            return 4;
        }
        if ("warning".equals(word))
        {
            return 3;
        }
        if ("notice".equals(word))
        {
            return 2;
        }
        if ("none".equals(word))
        {
            return 1;
        }
        return 0;
    }

    private void appendList(List<String> target, List<String> items)
    {
        for (String item : items)
        {
            if (!isEmpty(item) && !target.contains(item))
            {
                target.add(item);
            }
        }
    }

    /**
     * 序列化为 JSON 字符串（失败返回 null，不抛异常阻断标签生成）
     */
    private String toJson(Object value)
    {
        try
        {
            return OBJECT_MAPPER.writeValueAsString(value);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private void Collections_addAll(Set<String> target, String[] values)
    {
        for (String v : values)
        {
            if (!isEmpty(v))
            {
                target.add(v.trim());
            }
        }
    }

    private boolean isEmpty(String s)
    {
        return s == null || s.trim().isEmpty();
    }


    /** 易燃性否定表述：出现这些词时不得判定为易燃（规则 v7） */
    private static final List<String> NEGATED_FLAMMABLE = Arrays.asList(
        "不易燃", "不可燃", "不燃", "难燃", "不助燃", "非易燃", "无燃爆危险", "不易燃固体");

    /**
     * 多源判定结果（规则 v7）
     */
    public static class DerivedCategories
    {
        /** 反推出的危险性类别名，可直接回喂 CLASS_RULES 匹配 */
        public final List<String> tokens = new ArrayList<>();
        /** 是否含定量判定（LD50 / 闪点数值） */
        public boolean quantitative;
        /** 判定依据说明 */
        public final List<String> reasons = new ArrayList<>();

        public String reason()
        {
            return reasons.isEmpty() ? "源数据其它章节" : String.join("、", reasons);
        }
    }

    /**
     * 多源危险性判定（规则 v7）
     *
     * <p>当 {@code msds_hazard.hazard_category} 不可用（空 / 「无资料」 / 被「侵入途径：」污染）时，
     * 按 GB 30000-2013 的法定判定依据，从同一条记录的其他章节反推 GHS 危险性类别：</p>
     * <ul>
     *   <li>急性毒性：经口 LD50（mg/kg）与吸入 LC50（mg/L）的法定阈值；</li>
     *   <li>易燃液体：实测闪点（&lt;23℃ 类别1 / ≤60℃ 类别2 / &gt;60℃ 不设警示词）；</li>
     *   <li>皮肤腐蚀/刺激、眼损伤/刺激、致癌性、生殖毒性、靶器官毒性、水生急性毒性：源文本线索。</li>
     * </ul>
     * <p>反推出的类别名回喂 {@link #CLASS_RULES}，象形图 / 警示词 / H / P 的下游逻辑完全复用，
     * 不另写一套映射。定量判定置信度 mid，文本线索置信度 low，一律进人工复核队列。</p>
     */
    private DerivedCategories deriveCategoriesFromSources(Context ctx)
    {
        DerivedCategories d = new DerivedCategories();

        // 1) 急性毒性（定量）
        String acute = acuteToxicityCategory(ctx);
        if (!isEmpty(acute))
        {
            d.tokens.add(acute);
            d.quantitative = true;
            d.reasons.add("急性毒性阈值");
        }

        // 2) 易燃液体（定量，闪点分级）
        Double fp = parseFlashPoint(ctx.flashPoint);
        if (fp == null)
        {
            fp = parseFlashPoint(ctx.fireFlashPoint);
        }
        if (fp != null && fp <= 93)
        {
            // GB 30000-2013 易燃液体类别4 的闪点上限为 93℃（60℃ < FP ≤ 93℃）；
            // 闪点超过 93℃ 不属于易燃液体，不得判 GHS02（规则 v8 修正，实测误判 53 条）
            if (fp < 23)
            {
                d.tokens.add("低闪点易燃液体");
            }
            else if (fp <= 60)
            {
                d.tokens.add("中闪点易燃液体");
            }
            else
            {
                d.tokens.add("高闪点液体");
            }
            d.quantitative = true;
            d.reasons.add("闪点分级");
        }
        else if (isFlammableText(ctx.fireExplosionHazards))
        {
            // 无数值时的兜底：燃爆危险文本明确写易燃/可燃
            d.tokens.add("易燃液体");
            d.reasons.add("燃爆危险文本");
        }

        // 3) 皮肤腐蚀 / 刺激（文本）
        String skinText = joinText(ctx.skinIrritation, ctx.healthHazards);
        if (containsAny(skinText, "皮肤腐蚀", "腐蚀性", "严重皮肤灼伤", "皮肤灼伤"))
        {
            d.tokens.add("皮肤腐蚀/刺激,类别1");
            d.reasons.add("皮肤腐蚀线索");
        }
        else if (containsAny(skinText, "皮肤刺激", "刺激皮肤"))
        {
            d.tokens.add("皮肤腐蚀/刺激,类别2");
            d.reasons.add("皮肤刺激线索");
        }

        // 4) 眼损伤 / 眼刺激（文本）
        String eyeText = joinText(ctx.eyeIrritation, ctx.healthHazards);
        if (containsAny(eyeText, "严重眼损伤", "眼腐蚀", "致盲"))
        {
            d.tokens.add("严重眼损伤/眼刺激,类别1");
            d.reasons.add("眼损伤线索");
        }
        else if (containsAny(eyeText, "眼刺激", "刺激眼睛", "结膜刺激"))
        {
            d.tokens.add("眼损伤/眼刺激,类别2");
            d.reasons.add("眼刺激线索");
        }

        // 5) 慢性健康危害（文本）
        String chronic = joinText(ctx.carcinogenicity, ctx.reproductiveToxicity,
                ctx.specificTargetOrgan, ctx.healthHazards);
        if (containsAny(chronic, "致癌", "癌变", "致突变"))
        {
            d.tokens.add("致癌性,类别1");
            d.reasons.add("致癌性线索");
        }
        if (containsAny(chronic, "生殖毒性", "致畸", "生殖发育"))
        {
            d.tokens.add("生殖毒性,类别1");
            d.reasons.add("生殖毒性线索");
        }
        if (containsAny(chronic, "靶器官", "器官毒性", "蓄积毒性"))
        {
            d.tokens.add("特定靶器官毒性,类别1");
            d.reasons.add("靶器官毒性线索");
        }

        // 6) 水生急性毒性（文本）
        String eco = ctx.environmentalHazards;
        if (isAquaticCategory1(eco))
        {
            d.tokens.add("水生急性毒性,类别1");
            d.reasons.add("水生急性毒性线索");
        }
        else if (isAquaticToxic(eco))
        {
            d.tokens.add("水生急性毒性,类别2");
            d.reasons.add("水生环境危害线索");
        }

        // 7) 爆炸性 / 氧化性（文本）
        String fire = ctx.fireExplosionHazards;
        // 「能形成爆炸性混合物」不等于爆炸物：仅在明确写爆炸品/爆炸物/爆炸危险时才判 GHS01
        // 规则 v8 修正：旧版「含爆炸二字即判爆炸物」实测误判 34 条
        boolean onlyMixture = containsAny(fire, "爆炸性混合物")
                && !containsAny(fire, "爆炸品", "爆炸物", "爆炸危险", "具有爆炸性");
        if (containsAny(fire, "爆炸") && !onlyMixture)
        {
            d.tokens.add("爆炸物");
            d.reasons.add("爆炸性线索");
        }
        else if (containsAny(fire, "氧化"))
        {
            d.tokens.add("氧化剂");
            d.reasons.add("氧化性线索");
        }

        return d;
    }

    /**
     * 急性毒性类别（GB 30000-2013）
     *
     * <p>经口 LD50（mg/kg）：≤5 类别1 / ≤50 类别2 / ≤300 类别3 / ≤2000 类别4
     * （GB 30000.18-2013 表1）。
     * 吸入 LC50（mg/L，气体/蒸气，4h 基准）：≤0.5 类别1 / ≤2.0 类别2 / ≤10 类别3 / ≤20 类别4
     * （GB 30000.18-2013 表1）；原文标注 1h 暴露时改用 GB 15258-2009 §3.1~3.3 的 1h 阈值口径。
     * 超出类别4（类别5）表示无急性毒性，不产生象形图。</p>
     */
    private String acuteToxicityCategory(Context ctx)
    {
        Double oral = findDose(ctx.ld50Oral, "mg/kg");
        if (oral == null)
        {
            oral = findDose(ctx.acuteToxicity, "mg/kg");
        }
        if (oral != null)
        {
            if (oral <= 5) { return "急性毒性,类别1"; }
            if (oral <= 50) { return "急性毒性,类别2"; }
            if (oral <= 300) { return "急性毒性,类别3"; }
            if (oral <= 2000) { return "急性毒性,类别4"; }
            return null;
        }
        Double inhaled = findDose(ctx.lc50Inhalation, "mg/L");
        String inhaledSource = ctx.lc50Inhalation;
        if (inhaled == null)
        {
            inhaled = findDose(ctx.acuteToxicity, "mg/L");
            inhaledSource = ctx.acuteToxicity;
        }
        if (inhaled != null)
        {
            // GB 30000.18-2013 表1（吸入，4h 基准，蒸气/气体 mg/L）：
            //   类别1 ≤0.5 / 类别2 ≤2.0 / 类别3 ≤10 / 类别4 ≤20
            // GB 15258-2009 §3.1~3.3（1h 基准）：剧毒 ≤0.5 / 有毒 ≤2 / 有害 ≤10，超此不再属急性毒性类别
            // 规则 v9 修正：原实现 ≤1 / ≤5 / ≤25 与任何法定阈值都不对应
            int hours = exposureHours(inhaledSource);
            if (inhaled <= 0.5) { return "急性毒性,类别1"; }
            if (inhaled <= 2.0) { return "急性毒性,类别2"; }
            if (inhaled <= 10.0) { return "急性毒性,类别3"; }
            if (hours == 1) { return null; }
            if (inhaled <= 20.0) { return "急性毒性,类别4"; }
            return null;
        }
        return null;
    }

    /**
     * 抽取指定单位的剂量数值（遍历全部匹配，避免首个匹配单位不符就整体放弃）
     */
    private Double findDose(String text, String expectUnit)
    {
        if (isEmpty(text))
        {
            return null;
        }
        for (String absent : VALUE_ABSENT)
        {
            if (text.contains(absent))
            {
                return null;
            }
        }
        Matcher m = LD50_PATTERN.matcher(text);
        while (m.find())
        {
            String unit = (m.group(2) + "/" + m.group(3)).toLowerCase(Locale.ROOT);
            if (!unit.startsWith(expectUnit.toLowerCase(Locale.ROOT)))
            {
                continue;
            }
            try
            {
                return Double.valueOf(m.group(1));
            }
            catch (NumberFormatException e)
            {
                // 继续尝试下一个匹配
            }
        }
        return null;
    }

    /** 是否包含任一关键词 */
    private boolean containsAny(String text, String... keywords)
    {
        if (isEmpty(text))
        {
            return false;
        }
        for (String keyword : keywords)
        {
            if (keyword != null && text.contains(keyword))
            {
                return true;
            }
        }
        return false;
    }

    /** 拼接多个文本源（换行分隔，避免跨源误命中关键词） */
    private String joinText(String... parts)
    {
        StringBuilder sb = new StringBuilder();
        for (String part : parts)
        {
            if (!isEmpty(part))
            {
                sb.append(part).append("\n");
            }
        }
        return sb.toString();
    }

    /** 燃爆危险文本是否明确表述易燃/可燃（排除「不易燃」「不可燃」「难燃」等否定表述） */
    private boolean isFlammableText(String text)
    {
        if (isEmpty(text))
        {
            return false;
        }
        String t = text;
        for (String negated : NEGATED_FLAMMABLE)
        {
            t = t.replace(negated, "");
        }
        return containsAny(t, "易燃", "可燃");
    }

    /** 环境危害文本是否明确表述水生毒性（GHS09 触发条件） */
    private boolean isAquaticToxic(String text)
    {
        return containsAny(text, "对水生生物", "对水生环境", "水生生物", "水生急性", "水生毒性");
    }

    /**
     * 是否为急性水生毒性类别1（GB 30000-2013 9.1.1：极高毒性）
     *
     * <p>GB 15258-2009 表1：急性水生毒性 类别1 → 危险；类别2 → 警告。
     * 单独的「剧毒」不足以判定水生类别1（剧毒多指人类急性毒性），故只认明确的水生表述。</p>
     */
    private boolean isAquaticCategory1(String text)
    {
        return containsAny(text, "毒性极大", "毒性极高", "极高毒性",
                "对水生生物剧毒", "水生生物剧毒", "对水生环境剧毒");
    }

    /**
     * 象形图中文名（供 Service 组装 DTO）
     */
    public String pictogramName(String code)
    {
        return PICTOGRAM_NAMES.get(code);
    }
}
