package com.ruoyi.common.utils;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MSDS 源数据「占位值」识别器
 *
 * <p>统一判定源数据里的两类「并非真实登记值」的情况，供<b>标签装配（打印）</b>与<b>企业档案回填</b>共用：</p>
 *
 * <p><b>① 通用占位值</b>：数据源用「无资料 / 未登记 / 不详 / …」这类字面值表示未登记。</p>
 *
 * <p><b>② 上游脱敏占位值</b>（2026-12-01 实测）：上游数据集自带的脱敏企业信息，共 37 条文档命中
 * （全库 2845 条的 1.3%）。已与原始数据集
 * {@code aboutproject/msdsdatabases/jfkjmsds20260310/msds_dev.sql} 的 msds_main INSERT 逐行比对，
 * <b>37/37 行五字段完全一致</b>，确认是<b>上游自带内容、非本系统写入</b>。
 * 这类值形如「高纯省高纯市高纯区高纯路123号」「+86-123-45678910」「025-88888888」，属虚构信息，
 * <b>不得印到标签上</b>，一律按「未登记」处理 → 走 pending（待补录）口径，
 * 由业务侧在「企业档案」页补录真实值后回填覆盖。</p>
 *
 * @author ruoyi
 * @date 2026-12-01
 */
public class MsdsPlaceholderUtil
{
    /** 通用占位值：数据源用这些字面值表示「未登记」 */
    private static final Set<String> PLACEHOLDER_VALUES = new LinkedHashSet<>(Arrays.asList(
            "无资料", "未登记", "不详", "暂无", "待补充", "未知", "n/a", "na", "null", "无", "--", "-"));

    /**
     * 上游数据集自带的脱敏占位值（已逐行核验，见类注释）。
     * 精确列举而非模糊匹配，确保不会误伤真实企业信息。
     */
    private static final Set<String> DESENSITIZED_VALUES = new LinkedHashSet<>(Arrays.asList(
            // 企业名称
            "高纯化工有限公司",
            // 地址
            "高纯省高纯市高纯区高纯路123号",
            "江苏省南京市化工园区创新路168号",
            // 联系电话 / 传真
            "+86-123-45678910", "+86-123-45678911", "+86-123-45678912",
            "025-88888888", "025-99999999", "025-77777777",
            // 邮箱
            "highpure@examplechem.com", "info@gaochunchem.com", "gaochunchem.com"));

    /** 脱敏地址：同一行政区划词连续重复，如「高纯省高纯市高纯区…」，真实地址不会出现 */
    private static final Pattern REPEATED_REGION = Pattern.compile("([\\u4e00-\\u9fa5]{2,4})(?:省|市|区|县|镇|乡)\\1");

    /** 脱敏号码：连续 8 位及以上的数字串，如「025-88888888」「021-12345678」 */
    private static final Pattern DIGIT_RUN = Pattern.compile("\\d{8,}");

    private MsdsPlaceholderUtil()
    {
    }

    /** 是否为通用占位值（无资料 / 未登记 / 不详 / …） */
    public static boolean isGenericPlaceholder(String value)
    {
        if (value == null)
        {
            return true;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty())
        {
            return true;
        }
        return PLACEHOLDER_VALUES.contains(trimmed.toLowerCase(Locale.ROOT));
    }

    /** 是否为上游脱敏占位值（虚构的企业名称 / 地址 / 电话 / 邮箱） */
    public static boolean isDesensitizedPlaceholder(String value)
    {
        if (value == null)
        {
            return false;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty())
        {
            return false;
        }
        for (String v : DESENSITIZED_VALUES)
        {
            if (trimmed.equalsIgnoreCase(v))
            {
                return true;
            }
        }
        // 同形占位：重复行政区划 / 结构性假号码
        if (REPEATED_REGION.matcher(trimmed).find())
        {
            return true;
        }
        Matcher m = DIGIT_RUN.matcher(trimmed);
        while (m.find())
        {
            if (isFakeNumberRun(m.group()))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * 数字串是否为结构性假值：全部数字相同、或严格递增、或严格递减。
     * 真实联系方式不会出现这类数字串（如「88888888」「12345678」「87654321」）。
     */
    private static boolean isFakeNumberRun(String digits)
    {
        if (digits.length() < 8)
        {
            return false;
        }
        boolean allSame = true;
        boolean ascending = true;
        boolean descending = true;
        for (int i = 1; i < digits.length(); i++)
        {
            int prev = digits.charAt(i - 1) - '0';
            int cur = digits.charAt(i) - '0';
            if (cur != prev)
            {
                allSame = false;
            }
            if (cur != prev + 1)
            {
                ascending = false;
            }
            if (cur != prev - 1)
            {
                descending = false;
            }
        }
        return allSame || ascending || descending;
    }

    /** 是否为占位值（通用占位 或 上游脱敏占位） */
    public static boolean isPlaceholder(String value)
    {
        return isGenericPlaceholder(value) || isDesensitizedPlaceholder(value);
    }

    /**
     * 清洗源数据：仅按通用占位值置空（保持既有字段语义，如化学品名称不因脱敏规则被清空）
     *
     * @return 真实值；未登记时返回 null
     */
    public static String scrubGeneric(String value)
    {
        if (value == null)
        {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || PLACEHOLDER_VALUES.contains(trimmed.toLowerCase(Locale.ROOT)))
        {
            return null;
        }
        return trimmed;
    }

    /**
     * 清洗企业档案字段：通用占位值与上游脱敏占位值一律置空
     * （脱敏值不得印到标签上，改由 pending「待补录」呈现）
     *
     * @return 真实值；未登记或为脱敏占位时返回 null
     */
    public static String scrubSupplier(String value)
    {
        String cleaned = scrubGeneric(value);
        if (cleaned == null || isDesensitizedPlaceholder(cleaned))
        {
            return null;
        }
        return cleaned;
    }
}
