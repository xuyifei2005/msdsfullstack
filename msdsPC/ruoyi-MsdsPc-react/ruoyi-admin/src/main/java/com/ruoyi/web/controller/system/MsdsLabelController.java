package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.domain.MsdsLabelDesign;
import com.ruoyi.system.domain.MsdsLabelDTO;
import com.ruoyi.system.domain.MsdsLabelElement;
import com.ruoyi.system.domain.MsdsLabelPrintLog;
import com.ruoyi.system.domain.MsdsLabelTemplate;
import com.ruoyi.system.service.IMsdsLabelService;

/**
 * 危化品标签打印 Controller
 *
 * <p>用户侧（登录即可）：</p>
 * <ul>
 *   <li>GET  /system/msds/label/preview/{msdsId}   标签预览数据（锁定区 + 可编辑区 schema + 合规校验）</li>
 *   <li>GET  /system/msds/label/templates          标签模板列表</li>
 *   <li>GET  /system/msds/label/elements/{msdsId}  法规要素（含来源与置信度）</li>
 *   <li>GET  /system/msds/label/compliance/{msdsId} 合规校验结果</li>
 *   <li>GET  /system/msds/label/design/{msdsId}    我的标签方案</li>
 *   <li>POST /system/msds/label/design             保存标签方案（仅可编辑区）</li>
 *   <li>DELETE /system/msds/label/design/{id}      删除标签方案</li>
 *   <li>POST /system/msds/label/print-log          记录打印（校验配额）</li>
 * </ul>
 *
 * <p>管理侧：</p>
 * <ul>
 *   <li>POST /system/msds/label/elements           人工确认/修订法规要素</li>
 *   <li>POST /system/msds/label/elements/infer     单条规则推导</li>
 *   <li>POST /system/msds/label/elements/batch-infer 批量规则推导</li>
 *   <li>GET  /system/msds/label/elements/pending   待人工确认队列</li>
 * </ul>
 *
 * @author ruoyi
 * @date 2026-11-26
 */
@RestController
@RequestMapping("/system/msds/label")
public class MsdsLabelController extends BaseController
{
    @Autowired
    private IMsdsLabelService msdsLabelService;

    /** 标签预览数据 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:query')")
    @GetMapping("/preview/{msdsId}")
    public AjaxResult preview(@PathVariable("msdsId") Long msdsId,
            @RequestParam(required = false) Long templateId)
    {
        return AjaxResult.success(msdsLabelService.buildLabel(msdsId, templateId));
    }

    /** 化学品候选列表（标签工作台自带查询，权限与标签模块一致） */
    @PreAuthorize("@ss.hasPermi('system:msds:label:query')")
    @GetMapping("/chemicals")
    public TableDataInfo chemicals(@RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "30") int limit)
    {
        List<Map<String, Object>> list = msdsLabelService.selectChemicals(keyword, limit);
        return getDataTable(list);
    }

    /** 标签模板列表 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:query')")
    @GetMapping("/templates")
    public AjaxResult templates()
    {
        List<MsdsLabelTemplate> templates = msdsLabelService.selectTemplates();
        return AjaxResult.success(templates);
    }

    /** 法规要素 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:query')")
    @GetMapping("/elements/{msdsId}")
    public AjaxResult elements(@PathVariable("msdsId") Long msdsId)
    {
        return AjaxResult.success(msdsLabelService.selectElement(msdsId));
    }

    /** 合规校验 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:query')")
    @GetMapping("/compliance/{msdsId}")
    public AjaxResult compliance(@PathVariable("msdsId") Long msdsId)
    {
        return AjaxResult.success(msdsLabelService.checkCompliance(msdsId));
    }

    /** 我的标签方案 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:query')")
    @GetMapping("/design/{msdsId}")
    public AjaxResult designs(@PathVariable("msdsId") Long msdsId)
    {
        return AjaxResult.success(msdsLabelService.selectDesigns(getUserId(), msdsId));
    }

    /** 保存标签方案（只接受可编辑区字段） */
    @PreAuthorize("@ss.hasPermi('system:msds:label:add')")
    @PostMapping("/design")
    public AjaxResult saveDesign(@RequestBody MsdsLabelDesign design)
    {
        return AjaxResult.success(msdsLabelService.saveDesign(design, getUserId()));
    }

    /** 删除标签方案 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:remove')")
    @DeleteMapping("/design/{id}")
    public AjaxResult removeDesign(@PathVariable("id") Long id)
    {
        return AjaxResult.success(msdsLabelService.removeDesign(id, getUserId()));
    }

    /** 记录打印（校验配额 + 写审计留痕） */
    @PreAuthorize("@ss.hasPermi('system:msds:label:query')")
    @PostMapping("/print-log")
    public AjaxResult recordPrint(@RequestBody MsdsLabelPrintLog log)
    {
        return AjaxResult.success(msdsLabelService.recordPrint(log, getUserId(), getUsername()));
    }

    /** 人工确认 / 修订法规要素 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:element')")
    @PostMapping("/elements")
    public AjaxResult saveElement(@RequestBody MsdsLabelElement element)
    {
        if (element.getMsdsId() == null)
        {
            return error("MSDS 主键不能为空");
        }
        element.setConfirmed(1);
        element.setConfirmedBy(getUsername());
        element.setConfirmedTime(new java.util.Date());
        element.setUpdateBy(getUsername());
        return AjaxResult.success(msdsLabelService.updateElement(element));
    }

    /** 单条规则推导 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:element')")
    @PostMapping("/elements/infer")
    public AjaxResult inferElement(@RequestParam("msdsId") Long msdsId,
            @RequestParam(required = false, defaultValue = "false") boolean force)
    {
        return AjaxResult.success(msdsLabelService.inferElement(msdsId, force));
    }

    /** 批量规则推导（游标式，前端循环调用直到 done=true） */
    @PreAuthorize("@ss.hasPermi('system:msds:label:element')")
    @PostMapping("/elements/batch-infer")
    public AjaxResult batchInfer(@RequestParam(required = false, defaultValue = "200") int limit,
            @RequestParam(required = false) Long afterId)
    {
        Map<String, Object> result = msdsLabelService.batchInfer(limit, afterId);
        return AjaxResult.success(result);
    }

    /** 待人工确认队列（分页，参数 current / pageSize） */
    @PreAuthorize("@ss.hasPermi('system:msds:label:element')")
    @GetMapping("/elements/pending")
    public TableDataInfo pendingElements(@RequestParam(required = false) String confidence,
            @RequestParam(required = false) String keyword)
    {
        startPage();
        List<MsdsLabelElement> list = msdsLabelService.selectPendingElements(confidence, keyword);
        return getDataTable(list);
    }

    /** 待人工确认条数（与队列同条件，供前端分页总数） */
    @PreAuthorize("@ss.hasPermi('system:msds:label:element')")
    @GetMapping("/elements/pending-count")
    public AjaxResult pendingCount(@RequestParam(required = false) String confidence,
            @RequestParam(required = false) String keyword)
    {
        return AjaxResult.success(msdsLabelService.countPendingElements(confidence, keyword));
    }

    /** 补录工作台看板统计 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:element')")
    @GetMapping("/elements/statistics")
    public AjaxResult elementStatistics()
    {
        return AjaxResult.success(msdsLabelService.selectElementStatistics());
    }

    /** 打印记录列表 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:log')")
    @GetMapping("/log/list")
    public TableDataInfo printLogs(MsdsLabelPrintLog query)
    {
        startPage();
        List<MsdsLabelPrintLog> list = msdsLabelService.selectPrintLogs(query);
        return getDataTable(list);
    }
}
