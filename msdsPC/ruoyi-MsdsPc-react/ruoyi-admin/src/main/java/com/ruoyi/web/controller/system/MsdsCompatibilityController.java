package com.ruoyi.web.controller.system;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.MsdsCompatAnalysis;
import com.ruoyi.system.domain.MsdsCompatRule;
import com.ruoyi.system.service.IMsdsCompatibilityService;

/**
 * 配伍禁忌与储存建议（PC 管理端）
 *
 * <p>判定依据 GB 15603-2022 附录A + §5.9/5.10 + 实验室通行规则，
 * 全部基于库内真实 SDS 数据；全部接口带 @PreAuthorize 权限。</p>
 *
 * @author ruoyi
 * @date 2026-12-11
 */
@RestController
@RequestMapping("/system/msds/compat")
public class MsdsCompatibilityController extends BaseController
{
    @Autowired
    private IMsdsCompatibilityService compatService;

    /** 分析清单（不落库，实时预览） */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:analyze')")
    @PostMapping("/analyze")
    public AjaxResult analyze(@RequestBody Map<String, Object> body)
    {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        if (items == null || items.isEmpty())
        {
            return error("清单不能为空");
        }
        String sourceType = body.get("sourceType") == null ? "MANUAL" : String.valueOf(body.get("sourceType"));
        return success(compatService.analyze(items, sourceType));
    }

    /** 保存分析单 */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:analyze')")
    @Log(title = "配伍禁忌分析", businessType = BusinessType.INSERT)
    @PostMapping("/save")
    public AjaxResult save(@RequestBody Map<String, Object> body)
    {
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) body.get("result");
        if (result == null)
        {
            return error("分析结果不能为空");
        }
        MsdsCompatAnalysis analysis = new MsdsCompatAnalysis();
        analysis.setAnalysisNo(body.get("analysisNo") == null ? null : String.valueOf(body.get("analysisNo")));
        analysis.setSourceType(body.get("sourceType") == null ? "MANUAL" : String.valueOf(body.get("sourceType")));
        analysis.setUserName(getUsername());
        try { analysis.setUserId(getUserId()); } catch (Exception e) { /* 匿名场景忽略 */ }
        Long id = compatService.save(analysis, result);
        return success(id);
    }

    /** 分析记录列表 */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:list')")
    @GetMapping("/list")
    public TableDataInfo list(MsdsCompatAnalysis query)
    {
        startPage();
        List<MsdsCompatAnalysis> list = compatService.selectList(query);
        return getDataTable(list);
    }

    /** 分析单详情 */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:list')")
    @GetMapping("/{id}")
    public AjaxResult detail(@PathVariable("id") Long id)
    {
        return success(compatService.detail(id));
    }

    /** 单品配伍反查 */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:list')")
    @GetMapping("/forMsds/{msdsId}")
    public AjaxResult forMsds(@PathVariable("msdsId") Long msdsId)
    {
        return success(compatService.forMsds(msdsId));
    }

    /** 导出分析单 PDF */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:export')")
    @Log(title = "配伍分析单导出", businessType = BusinessType.EXPORT)
    @GetMapping("/exportPdf/{id}")
    public void exportPdf(@PathVariable("id") Long id, HttpServletResponse response)
    {
        try
        {
            byte[] pdf = compatService.buildPdf(id);
            String fileName = URLEncoder.encode("配伍分析单-" + id + ".pdf", StandardCharsets.UTF_8.name());
            response.setContentType("application/pdf");
            response.setCharacterEncoding("utf-8");
            response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
            response.setContentLength(pdf.length);
            response.getOutputStream().write(pdf);
            response.getOutputStream().flush();
        }
        catch (Exception e)
        {
            throw new com.ruoyi.common.exception.ServiceException("导出分析单失败：" + e.getMessage());
        }
    }

    // ---- 规则库维护 ----

    /** 规则库列表 */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:rule:list')")
    @GetMapping("/rule/list")
    public TableDataInfo ruleList(MsdsCompatRule query)
    {
        startPage();
        List<MsdsCompatRule> list = compatService.selectRuleList(query);
        return getDataTable(list);
    }

    /** 规则详情 */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:rule:list')")
    @GetMapping("/rule/{id}")
    public AjaxResult ruleInfo(@PathVariable("id") Long id)
    {
        return success(compatService.selectRuleById(id));
    }

    /** 新增规则 */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:rule:add')")
    @Log(title = "配存规则", businessType = BusinessType.INSERT)
    @PostMapping("/rule")
    public AjaxResult ruleAdd(@RequestBody MsdsCompatRule rule)
    {
        return toAjax(compatService.insertRule(rule));
    }

    /** 修改规则 */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:rule:edit')")
    @Log(title = "配存规则", businessType = BusinessType.UPDATE)
    @PutMapping("/rule")
    public AjaxResult ruleEdit(@RequestBody MsdsCompatRule rule)
    {
        return toAjax(compatService.updateRule(rule));
    }

    /** 删除规则 */
    @PreAuthorize("@ss.hasPermi('system:msds:compat:rule:remove')")
    @Log(title = "配存规则", businessType = BusinessType.DELETE)
    @DeleteMapping("/rule/{ids}")
    public AjaxResult ruleRemove(@PathVariable("ids") Long[] ids)
    {
        return toAjax(compatService.deleteRuleByIds(ids));
    }
}
