package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.service.IMsdsCompatibilityService;
import com.ruoyi.system.service.ISysConfigService;

/**
 * 配伍禁忌 · 手机端公开只读 Controller
 *
 * <p>小程序注册用户没有 BS 菜单权限，PC 端 /system/msds/compat/** 全部带
 * @PreAuthorize，直接调会 403，因此手机端另开匿名只读入口。</p>
 *
 * <p>约束：
 * <ul>
 *   <li>analyze 只计算、不落库（与标签 buildLabelReadOnly 同一口径）；</li>
 *   <li>单次清单条数按 sys_config.msds.compat.free.quota 裁剪，超出提示；</li>
 *   <li>不提供任何写操作（保存/导出/规则维护均在 PC 端走权限与配额）。</li>
 * </ul>
 *
 * @author ruoyi
 * @date 2026-12-11
 */
@RestController
@RequestMapping("/system/msds/compat/public")
@Anonymous
public class MsdsCompatibilityPublicController extends BaseController
{
    @Autowired private IMsdsCompatibilityService compatService;
    @Autowired private ISysConfigService configService;

    /** 匿名分析清单（只读，不落库，按免费配额裁剪） */
    @PostMapping("/analyze")
    public AjaxResult analyze(@RequestBody Map<String, Object> body)
    {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        if (items == null || items.isEmpty())
        {
            return error("清单不能为空");
        }
        int quota = readQuota();
        boolean truncated = items.size() > quota;
        List<Map<String, Object>> limited = truncated ? items.subList(0, quota) : items;

        Map<String, Object> result = compatService.analyze(limited, "MANUAL");
        AjaxResult ajax = success(result);
        ajax.put("quota", quota);
        ajax.put("submitted", items.size());
        ajax.put("truncated", truncated);
        if (truncated)
        {
            ajax.put("quotaTip", "免费版单次最多分析 " + quota + " 条，已分析前 " + quota + " 条。");
        }
        return ajax;
    }

    /** 单品配伍反查（详情页入口，只读） */
    @GetMapping("/forMsds/{msdsId}")
    public AjaxResult forMsds(@PathVariable("msdsId") Long msdsId)
    {
        return success(compatService.forMsds(msdsId));
    }

    private int readQuota()
    {
        String v = configService.selectConfigByKey("msds.compat.free.quota");
        if (StringUtils.isEmpty(v))
        {
            return 10;
        }
        try { return Integer.parseInt(v.trim()); }
        catch (Exception e) { return 10; }
    }
}
