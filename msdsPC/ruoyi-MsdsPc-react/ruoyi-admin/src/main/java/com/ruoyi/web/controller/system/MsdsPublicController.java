package com.ruoyi.web.controller.system;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.MsdsMain;
import com.ruoyi.system.domain.MsdsRegulatoryCategory;
import com.ruoyi.system.service.IMsdsComponentService;
import com.ruoyi.system.service.IMsdsDisposalService;
import com.ruoyi.system.service.IMsdsExposureControlService;
import com.ruoyi.system.service.IMsdsFirstAidService;
import com.ruoyi.system.service.IMsdsHandlingStorageService;
import com.ruoyi.system.service.IMsdsHazardService;
import com.ruoyi.system.service.IMsdsLeakResponseService;
import com.ruoyi.system.service.IMsdsMainService;
import com.ruoyi.system.service.IMsdsPhysicalChemicalService;
import com.ruoyi.system.service.IMsdsRegulatoryCategoryService;
import com.ruoyi.system.service.IMsdsUserSubscriptionService;

/**
 * MSDS 公共只读接口（游客可访问）
 *
 * <p>用于手机端「先看内容、再决定注册」的查阅场景：
 * 列表 / 详情 / 分类 / 统计全部允许匿名访问；
 * 非续费用户（含游客）单次检索最多返回 3 条，超出部分由 quota.needRenew 提示续费。</p>
 *
 * <p>注意：配额解析涉及查库，必须在 startPage 之前完成，否则会吃掉 PageHelper 的分页。</p>
 *
 * @author ruoyi
 * @date 2026-11-22
 */
@RestController
@RequestMapping("/system/msds/public")
@Anonymous
public class MsdsPublicController extends BaseController
{
    @Autowired
    private IMsdsMainService msdsMainService;

    @Autowired
    private IMsdsRegulatoryCategoryService categoryService;

    @Autowired
    private IMsdsUserSubscriptionService subscriptionService;

    @Autowired
    private IMsdsComponentService msdsComponentService;

    @Autowired
    private IMsdsFirstAidService msdsFirstAidService;

    @Autowired
    private IMsdsLeakResponseService msdsLeakResponseService;

    @Autowired
    private IMsdsPhysicalChemicalService msdsPhysicalChemicalService;

    @Autowired
    private IMsdsHazardService msdsHazardService;

    @Autowired
    private IMsdsExposureControlService msdsExposureControlService;

    @Autowired
    private IMsdsHandlingStorageService msdsHandlingStorageService;

    @Autowired
    private IMsdsDisposalService msdsDisposalService;

    /**
     * 公共检索列表
     *
     * @param productName 化学品名称关键字
     * @param casNumber CAS 号
     * @param regulatoryCategory 监管分类：ALL/PRECURSOR/EXPLOSIVE/TOXIC/UNCLASSIFIED
     * @param regulatorySubCategory 监管分类子项
     */
    @GetMapping("/list")
    public AjaxResult list(MsdsMain query,
                           @RequestParam(required = false) Integer pageNum,
                           @RequestParam(required = false) Integer pageSize,
                           @RequestParam(required = false) Integer current)
    {
        // ① 先解析配额（查库），② 再开启分页，顺序不能颠倒
        Long userId = resolveUserId();
        Map<String, Object> quota = subscriptionService.buildQuota(userId);

        int pageIndex = pageNum != null && pageNum > 0 ? pageNum : (current != null && current > 0 ? current : 1);
        int pageSizeValue = pageSize != null && pageSize > 0 ? pageSize : 20;

        Object limitObj = quota.get("limit");
        if (limitObj instanceof Integer)
        {
            int limit = (Integer) limitObj;
            if (limit > 0 && pageSizeValue > limit)
            {
                pageSizeValue = limit;
            }
        }

        PageHelper.startPage(pageIndex, pageSizeValue).setReasonable(true);
        List<MsdsMain> list = msdsMainService.selectMsdsMainList(query);
        long total = new PageInfo<MsdsMain>(list).getTotal();

        quota.put("shown", list.size());

        AjaxResult ajax = AjaxResult.success();
        ajax.put("rows", list);
        ajax.put("total", total);
        ajax.put("quota", quota);
        return ajax;
    }

    /** 公共详情（游客可读） */
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(msdsMainService.selectMsdsMainById(id));
    }

    /** 监管分类标签与真实数量（全部/易制毒/易制爆/剧毒/一般） */
    @GetMapping("/categories")
    public AjaxResult categories(MsdsMain query)
    {
        List<MsdsRegulatoryCategory> categories = categoryService.selectCategoryStats(query);
        return success(categories);
    }

    /** 文档总量 / 已打标 / 未分类统计 */
    @GetMapping("/statistics")
    public AjaxResult statistics()
    {
        MsdsMain base = new MsdsMain();
        int total = categoryService.countMsdsByQuery(base);
        int unclassified = categoryService.countUnclassifiedByQuery(base);

        List<MsdsRegulatoryCategory> categories = categoryService.selectCategoryStats(base);
        int realCategoryCount = 0;
        for (MsdsRegulatoryCategory category : categories)
        {
            if (!"ALL".equals(category.getCategoryCode()) && !"UNCLASSIFIED".equals(category.getCategoryCode()))
            {
                realCategoryCount++;
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", total);
        data.put("tagged", total - unclassified);
        data.put("unclassified", unclassified);
        data.put("categoryCount", realCategoryCount);
        data.put("categories", categories);
        return success(data);
    }

    /** 成分信息（游客可读） */
    @GetMapping("/component/msds/{msdsId}")
    public AjaxResult component(@PathVariable("msdsId") Long msdsId)
    {
        return success(msdsComponentService.selectMsdsComponentByMsdsId(msdsId));
    }

    /** 急救措施（游客可读） */
    @GetMapping("/firstaid/msds/{msdsId}")
    public AjaxResult firstAid(@PathVariable("msdsId") Long msdsId)
    {
        return success(msdsFirstAidService.selectMsdsFirstAidByMsdsId(msdsId));
    }

    /** 泄漏应急处理（游客可读） */
    @GetMapping("/leakResponse/msds/{msdsId}")
    public AjaxResult leakResponse(@PathVariable("msdsId") Long msdsId)
    {
        return success(msdsLeakResponseService.selectMsdsLeakResponseByMsdsId(msdsId));
    }

    /** 理化特性（游客可读） */
    @GetMapping("/physicalchemical/msds/{msdsId}")
    public AjaxResult physicalChemical(@PathVariable("msdsId") Long msdsId)
    {
        return success(msdsPhysicalChemicalService.selectMsdsPhysicalChemicalByMsdsId(msdsId));
    }

    /** 危险性概述（游客可读） */
    @GetMapping("/hazard/msds/{msdsId}")
    public AjaxResult hazard(@PathVariable("msdsId") Long msdsId)
    {
        return success(msdsHazardService.selectMsdsHazardByMsdsId(msdsId));
    }

    /** 个体防护（游客可读） */
    @GetMapping("/exposure/msds/{msdsId}")
    public AjaxResult exposure(@PathVariable("msdsId") Long msdsId)
    {
        return success(msdsExposureControlService.selectMsdsExposureControlByMsdsId(msdsId));
    }

    /** 操作处置与储存（游客可读） */
    @GetMapping("/handling/msds/{msdsId}")
    public AjaxResult handling(@PathVariable("msdsId") Long msdsId)
    {
        return success(msdsHandlingStorageService.selectMsdsHandlingStorageByMsdsId(msdsId));
    }

    /** 销毁处置（游客可读） */
    @GetMapping("/disposal/msds/{msdsId}")
    public AjaxResult disposal(@PathVariable("msdsId") Long msdsId)
    {
        return success(msdsDisposalService.selectMsdsDisposalByMsdsId(msdsId));
    }

    /** 解析当前访问者身份：带 token 且有效则为登录用户，否则为游客 */
    private Long resolveUserId()
    {
        try
        {
            Authentication authentication = SecurityUtils.getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof LoginUser)
            {
                return SecurityUtils.getUserId();
            }
        }
        catch (Exception e)
        {
            // 匿名访问忽略异常，按游客处理
        }
        return null;
    }
}
