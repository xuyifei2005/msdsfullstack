package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.MsdsSubscriptionRecord;
import com.ruoyi.system.domain.MsdsUserSubscription;

/**
 * MSDS 会员订阅 Service 接口
 *
 * @author ruoyi
 * @date 2026-11-22
 */
public interface IMsdsUserSubscriptionService
{
    /** 查询会员订阅列表 */
    public List<MsdsUserSubscription> selectMsdsUserSubscriptionList(MsdsUserSubscription query);

    /** 按主键查询订阅 */
    public MsdsUserSubscription selectMsdsUserSubscriptionById(Long subscriptionId);

    /** 按用户查询订阅 */
    public MsdsUserSubscription selectByUserId(Long userId);

    /** 是否为有效会员（订阅有效且未过期） */
    public boolean isMember(Long userId);

    /**
     * 构建当前访问者的检索配额
     *
     * @param userId 用户ID，为空表示游客
     * @return quota map：member/planCode/planName/status/expireTime/remainDays/limit/needRenew/needLogin/message
     */
    public Map<String, Object> buildQuota(Long userId);

    /** 新增订阅 */
    public int insertMsdsUserSubscription(MsdsUserSubscription subscription);

    /** 修改订阅 */
    public int updateMsdsUserSubscription(MsdsUserSubscription subscription);

    /** 删除订阅 */
    public int deleteMsdsUserSubscriptionByIds(Long[] ids);

    /** 续费（顺延到期时间并写流水） */
    public int renew(MsdsUserSubscription renew);

    /** 查询续费流水 */
    public List<MsdsSubscriptionRecord> selectRecordList(Long userId);
}
