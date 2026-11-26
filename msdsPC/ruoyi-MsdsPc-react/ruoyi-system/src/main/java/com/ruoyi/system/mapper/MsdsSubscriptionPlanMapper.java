package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.MsdsSubscriptionPlan;

/**
 * MSDS 会员套餐 Mapper
 *
 * @author ruoyi
 * @date 2026-11-23
 */
public interface MsdsSubscriptionPlanMapper
{
    /** 查询套餐列表 */
    public List<MsdsSubscriptionPlan> selectMsdsSubscriptionPlanList(MsdsSubscriptionPlan query);

    /** 按主键查询套餐 */
    public MsdsSubscriptionPlan selectMsdsSubscriptionPlanById(Long planId);

    /** 按套餐代码查询（唯一） */
    public MsdsSubscriptionPlan selectMsdsSubscriptionPlanByCode(String planCode);

    /** 查询所有上架套餐，按排序号升序 */
    public List<MsdsSubscriptionPlan> selectEnabledPlans();

    /** 新增套餐 */
    public int insertMsdsSubscriptionPlan(MsdsSubscriptionPlan plan);

    /** 修改套餐 */
    public int updateMsdsSubscriptionPlan(MsdsSubscriptionPlan plan);

    /** 删除套餐 */
    public int deleteMsdsSubscriptionPlanByIds(Long[] ids);
}
