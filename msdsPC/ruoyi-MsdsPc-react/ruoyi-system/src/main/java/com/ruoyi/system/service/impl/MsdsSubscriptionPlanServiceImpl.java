package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.MsdsSubscriptionPlan;
import com.ruoyi.system.mapper.MsdsSubscriptionPlanMapper;
import com.ruoyi.system.service.IMsdsSubscriptionPlanService;

/**
 * MSDS 会员套餐 Service 实现
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@Service
public class MsdsSubscriptionPlanServiceImpl implements IMsdsSubscriptionPlanService
{
    @Autowired
    private MsdsSubscriptionPlanMapper planMapper;

    @Override
    public List<MsdsSubscriptionPlan> selectMsdsSubscriptionPlanList(MsdsSubscriptionPlan query)
    {
        return planMapper.selectMsdsSubscriptionPlanList(query);
    }

    @Override
    public MsdsSubscriptionPlan selectMsdsSubscriptionPlanById(Long planId)
    {
        return planMapper.selectMsdsSubscriptionPlanById(planId);
    }

    @Override
    public MsdsSubscriptionPlan selectMsdsSubscriptionPlanByCode(String planCode)
    {
        if (StringUtils.isEmpty(planCode))
        {
            return null;
        }
        return planMapper.selectMsdsSubscriptionPlanByCode(planCode);
    }

    @Override
    public List<MsdsSubscriptionPlan> selectEnabledPlans()
    {
        return planMapper.selectEnabledPlans();
    }

    @Override
    public int insertMsdsSubscriptionPlan(MsdsSubscriptionPlan plan)
    {
        if (StringUtils.isEmpty(plan.getStatus()))
        {
            plan.setStatus("0");
        }
        if (plan.getSortOrder() == null)
        {
            plan.setSortOrder(0);
        }
        if (plan.getQuotaLimit() == null)
        {
            plan.setQuotaLimit(0);
        }
        plan.setCreateBy(currentOperator());
        plan.setUpdateBy(currentOperator());
        return planMapper.insertMsdsSubscriptionPlan(plan);
    }

    @Override
    public int updateMsdsSubscriptionPlan(MsdsSubscriptionPlan plan)
    {
        plan.setUpdateBy(currentOperator());
        return planMapper.updateMsdsSubscriptionPlan(plan);
    }

    @Override
    public int deleteMsdsSubscriptionPlanByIds(Long[] ids)
    {
        return planMapper.deleteMsdsSubscriptionPlanByIds(ids);
    }

    /** 当前操作人，未登录时回退为 system */
    private String currentOperator()
    {
        try
        {
            String name = SecurityUtils.getUsername();
            return StringUtils.isNotEmpty(name) ? name : "system";
        }
        catch (Exception e)
        {
            return "system";
        }
    }
}
