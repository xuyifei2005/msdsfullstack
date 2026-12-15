package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.MsdsCompatAnalysis;
import com.ruoyi.system.domain.MsdsCompatPair;
import com.ruoyi.system.domain.MsdsCompatRule;

/**
 * 配伍禁忌 Service
 *
 * @author ruoyi
 * @date 2026-12-11
 */
public interface IMsdsCompatibilityService
{
    /**
     * 分析清单（不落库）。入参 items: [{name, cas, quantity}]
     * 返回 {items:[...], pairs:[...], layout:[...], summary:{...}, ruleVersion}
     */
    public Map<String, Object> analyze(List<Map<String, Object>> items, String sourceType);

    /** 保存分析单（analyze 结果回传后落库），返回分析单ID */
    public Long save(MsdsCompatAnalysis analysis, Map<String, Object> result);

    /** 分析单列表 */
    public List<MsdsCompatAnalysis> selectList(MsdsCompatAnalysis query);

    /** 分析单详情（主表 + 清单项 + 逐对判定 + 布局） */
    public Map<String, Object> detail(Long id);

    /** PDF 导出字节流 */
    public byte[] buildPdf(Long id) throws Exception;

    /** 单品配伍反查 */
    public Map<String, Object> forMsds(Long msdsId);

    /** 规则库列表 */
    public List<MsdsCompatRule> selectRuleList(MsdsCompatRule query);

    public MsdsCompatRule selectRuleById(Long id);

    public int insertRule(MsdsCompatRule rule);

    public int updateRule(MsdsCompatRule rule);

    public int deleteRuleByIds(Long[] ids);
}
