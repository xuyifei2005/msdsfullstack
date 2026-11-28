package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Map;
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
import com.ruoyi.system.domain.MsdsLabelSupplier;
import com.ruoyi.system.service.IMsdsLabelSupplierService;

/**
 * 标签企业档案
 *
 * <p>GB 15258-2009 4.2.8 生产企业名称/地址/邮编/电话、4.2.9 应急咨询电话。
 * 库内 msds_main 企业字段 2801 条为「无资料」占位值，本模块提供集中维护 + 批量回填 + 单条补录，
 * 只补真实登记值，绝不在标签上编造企业信息。</p>
 *
 * @author ruoyi
 * @date 2026-11-28
 */
@RestController
@RequestMapping("/system/msds/label/supplier")
public class MsdsLabelSupplierController extends BaseController
{
    @Autowired
    private IMsdsLabelSupplierService supplierService;

    /** 企业档案列表 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:supplier:list')")
    @GetMapping("/list")
    public TableDataInfo list(MsdsLabelSupplier query)
    {
        List<MsdsLabelSupplier> list = supplierService.selectMsdsLabelSupplierList(query);
        return getDataTable(list);
    }

    /** 企业档案详情 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:supplier:list')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(supplierService.selectMsdsLabelSupplierById(id));
    }

    /** 新增企业档案 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:supplier:add')")
    @Log(title = "标签企业档案", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody MsdsLabelSupplier supplier)
    {
        return toAjax(supplierService.insertMsdsLabelSupplier(supplier));
    }

    /** 修改企业档案 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:supplier:edit')")
    @Log(title = "标签企业档案", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody MsdsLabelSupplier supplier)
    {
        return toAjax(supplierService.updateMsdsLabelSupplier(supplier));
    }

    /** 删除企业档案 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:supplier:remove')")
    @Log(title = "标签企业档案", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable("id") Long id)
    {
        return toAjax(supplierService.deleteMsdsLabelSupplierById(id));
    }

    /** 批量回填：把企业档案写回 msds_main（只填占位值，不覆盖已有真实值） */
    @PreAuthorize("@ss.hasPermi('system:msds:label:supplier:edit')")
    @Log(title = "标签企业档案批量回填", businessType = BusinessType.UPDATE)
    @PostMapping("/backfill")
    public AjaxResult backfill()
    {
        Map<String, Object> stats = supplierService.backfillToMsds();
        return success(stats);
    }

    /** 单条补录：写入某个化学品的企业信息 */
    @PreAuthorize("@ss.hasPermi('system:msds:label:supplier:edit')")
    @Log(title = "标签企业信息补录", businessType = BusinessType.UPDATE)
    @PutMapping("/msds/{msdsId}")
    public AjaxResult updateMsdsSupplier(@PathVariable("msdsId") Long msdsId, @RequestBody MsdsLabelSupplier info)
    {
        return toAjax(supplierService.updateMsdsSupplierInfo(msdsId, info));
    }
}
