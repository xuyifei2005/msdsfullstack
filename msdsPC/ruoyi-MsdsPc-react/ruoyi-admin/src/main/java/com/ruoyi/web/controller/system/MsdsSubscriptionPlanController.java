package com.ruoyi.web.controller.system;

import java.util.List;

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
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.MsdsSubscriptionPlan;
import com.ruoyi.system.service.IMsdsSubscriptionPlanService;

/**
 * MSDS 会员套餐 Controller（后台维护套餐与价格）
 *
 * <p>支付金额一律以本表 price 为准，前端只传 planCode。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@RestController
@RequestMapping("/system/msds/plan")
public class MsdsSubscriptionPlanController extends BaseController
{
    @Autowired
    private IMsdsSubscriptionPlanService planService;

    /** 套餐列表 */
    @PreAuthorize("@ss.hasPermi('system:msds:plan:list')")
    @GetMapping("/list")
    public TableDataInfo list(MsdsSubscriptionPlan query)
    {
        startPage();
        List<MsdsSubscriptionPlan> list = planService.selectMsdsSubscriptionPlanList(query);
        return getDataTable(list);
    }

    /** 套餐详情 */
    @PreAuthorize("@ss.hasPermi('system:msds:plan:list')")
    @GetMapping("/{planId}")
    public AjaxResult getInfo(@PathVariable("planId") Long planId)
    {
        return success(planService.selectMsdsSubscriptionPlanById(planId));
    }

    /** 新增套餐 */
    @PreAuthorize("@ss.hasPermi('system:msds:plan:add')")
    @Log(title = "会员套餐", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody MsdsSubscriptionPlan plan)
    {
        if (StringUtils.isEmpty(plan.getPlanCode()))
        {
            return error("套餐代码不能为空");
        }
        if (planService.selectMsdsSubscriptionPlanByCode(plan.getPlanCode()) != null)
        {
            return error("套餐代码已存在");
        }
        if (plan.getPrice() == null || plan.getPrice().doubleValue() <= 0)
        {
            return error("套餐价格必须大于 0");
        }
        if (plan.getDays() == null || plan.getDays() <= 0)
        {
            return error("订阅天数必须大于 0");
        }
        return toAjax(planService.insertMsdsSubscriptionPlan(plan));
    }

    /** 修改套餐 */
    @PreAuthorize("@ss.hasPermi('system:msds:plan:edit')")
    @Log(title = "会员套餐", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody MsdsSubscriptionPlan plan)
    {
        if (plan.getPlanId() == null)
        {
            return error("缺少套餐主键");
        }
        if (plan.getPrice() != null && plan.getPrice().doubleValue() <= 0)
        {
            return error("套餐价格必须大于 0");
        }
        if (plan.getDays() != null && plan.getDays() <= 0)
        {
            return error("订阅天数必须大于 0");
        }
        return toAjax(planService.updateMsdsSubscriptionPlan(plan));
    }

    /** 删除套餐 */
    @PreAuthorize("@ss.hasPermi('system:msds:plan:remove')")
    @Log(title = "会员套餐", businessType = BusinessType.DELETE)
    @DeleteMapping("/{planIds}")
    public AjaxResult remove(@PathVariable Long[] planIds)
    {
        return toAjax(planService.deleteMsdsSubscriptionPlanByIds(planIds));
    }
}
