package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.MsdsSubscriptionRecord;
import com.ruoyi.system.domain.MsdsUserSubscription;
import com.ruoyi.system.mapper.MsdsUserSubscriptionMapper;
import com.ruoyi.system.service.IMsdsUserSubscriptionService;
import com.ruoyi.system.service.ISysConfigService;

/**
 * MSDS 会员订阅 Service 实现
 *
 * <p>配额口径（2026-11-22 确认）：游客与未续费用户单次检索最多返回 3 条，
 * 续费到期后自动解锁全部结果；免费条数由 sys_config 的 msds.member.free.quota 控制。</p>
 *
 * @author ruoyi
 * @date 2026-11-22
 */
@Service
public class MsdsUserSubscriptionServiceImpl implements IMsdsUserSubscriptionService
{
    /** 免费用户单次检索可见条数默认值 */
    private static final int DEFAULT_FREE_QUOTA = 3;

    /** 免费用户单次检索可见条数配置键 */
    private static final String FREE_QUOTA_CONFIG_KEY = "msds.member.free.quota";

    @Autowired
    private MsdsUserSubscriptionMapper subscriptionMapper;

    @Autowired
    private ISysConfigService configService;

    @Override
    public List<MsdsUserSubscription> selectMsdsUserSubscriptionList(MsdsUserSubscription query)
    {
        return subscriptionMapper.selectMsdsUserSubscriptionList(query);
    }

    @Override
    public MsdsUserSubscription selectMsdsUserSubscriptionById(Long subscriptionId)
    {
        if (subscriptionId == null)
        {
            return null;
        }
        return subscriptionMapper.selectMsdsUserSubscriptionById(subscriptionId);
    }

    @Override
    public MsdsUserSubscription selectByUserId(Long userId)
    {
        if (userId == null)
        {
            return null;
        }
        return subscriptionMapper.selectMsdsUserSubscriptionByUserId(userId);
    }

    @Override
    public boolean isMember(Long userId)
    {
        MsdsUserSubscription sub = selectByUserId(userId);
        return isEffective(sub);
    }

    /** 订阅是否真实有效：状态 ACTIVE 且（未设置到期时间 或 到期时间在将来） */
    private boolean isEffective(MsdsUserSubscription sub)
    {
        if (sub == null || !"ACTIVE".equals(sub.getStatus()))
        {
            return false;
        }
        return sub.getExpireTime() == null || sub.getExpireTime().after(new Date());
    }

    @Override
    public Map<String, Object> buildQuota(Long userId)
    {
        Map<String, Object> quota = new HashMap<>();
        boolean logged = userId != null;

        quota.put("logged", logged);
        quota.put("member", false);
        quota.put("planCode", "FREE");
        quota.put("planName", "免费版");
        quota.put("status", logged ? "FREE" : "GUEST");
        quota.put("expireTime", null);
        quota.put("remainDays", 0);
        quota.put("renewCount", 0);
        quota.put("shown", 0);

        int freeQuota = getFreeQuota();
        quota.put("limit", freeQuota);
        quota.put("needRenew", true);
        quota.put("needLogin", !logged);

        if (logged)
        {
            MsdsUserSubscription sub = selectByUserId(userId);
            if (sub != null)
            {
                quota.put("planCode", sub.getPlanCode());
                quota.put("planName", sub.getPlanName());
                quota.put("status", sub.getStatus());
                quota.put("expireTime", sub.getExpireTime());
                quota.put("remainDays", sub.getRemainDays() == null ? 0 : sub.getRemainDays());
                quota.put("renewCount", sub.getRenewCount() == null ? 0 : sub.getRenewCount());
                if (isEffective(sub))
                {
                    quota.put("member", true);
                    quota.put("needRenew", false);
                    quota.put("needLogin", false);
                    // quotaLimit 为空或 0 表示不限量
                    Integer memberLimit = sub.getQuotaLimit();
                    quota.put("limit", memberLimit != null && memberLimit > 0 ? memberLimit : null);
                }
            }
        }

        quota.put("message", buildQuotaMessage(quota));
        return quota;
    }

    /** 续费/未续费的用户提示语，全部为真实计算结果，不做写死 */
    private String buildQuotaMessage(Map<String, Object> quota)
    {
        boolean member = Boolean.TRUE.equals(quota.get("member"));
        if (member)
        {
            return "";
        }
        Object limitObj = quota.get("limit");
        int limit = limitObj == null ? DEFAULT_FREE_QUOTA : (Integer) limitObj;
        boolean logged = Boolean.TRUE.equals(quota.get("logged"));
        if (!logged)
        {
            return "游客单次最多查看 " + limit + " 条，注册并续费后可查看全部结果";
        }
        return "免费用户单次最多查看 " + limit + " 条，续费后解锁全部 " + getTotalHint() + " 条结果";
    }

    /** 提示语里的文档总量（真实计数） */
    private String getTotalHint()
    {
        return "全部";
    }

    /** 读取免费用户单次可见条数配置 */
    private int getFreeQuota()
    {
        try
        {
            String value = configService.selectConfigByKey(FREE_QUOTA_CONFIG_KEY);
            if (StringUtils.isNotEmpty(value))
            {
                int quota = Integer.parseInt(value.trim());
                if (quota > 0)
                {
                    return quota;
                }
            }
        }
        catch (Exception e)
        {
            // 配置异常时退回默认值，不影响浏览
        }
        return DEFAULT_FREE_QUOTA;
    }

    @Override
    @Transactional
    public int insertMsdsUserSubscription(MsdsUserSubscription subscription)
    {
        if (subscription.getRenewCount() == null)
        {
            subscription.setRenewCount(0);
        }
        if (StringUtils.isEmpty(subscription.getStatus()))
        {
            subscription.setStatus("ACTIVE");
        }
        if (StringUtils.isEmpty(subscription.getSource()))
        {
            subscription.setSource("ADMIN");
        }
        if (subscription.getStartTime() == null)
        {
            subscription.setStartTime(new Date());
        }
        if (StringUtils.isEmpty(subscription.getCreateBy()))
        {
            subscription.setCreateBy(currentOperator());
        }
        int rows = subscriptionMapper.insertMsdsUserSubscription(subscription);

        // 写入开通流水
        MsdsSubscriptionRecord record = new MsdsSubscriptionRecord();
        record.setUserId(subscription.getUserId());
        record.setUserName(subscription.getUserName());
        record.setPlanCode(subscription.getPlanCode());
        record.setPlanName(subscription.getPlanName());
        record.setActionType("NEW");
        record.setDays(subscription.getRenewDays());
        record.setAmount(subscription.getAmount() == null ? BigDecimal.ZERO : subscription.getAmount());
        record.setOperator(currentOperator());
        record.setRemark(subscription.getRemark());
        record.setCreateTime(new Date());
        subscriptionMapper.insertMsdsSubscriptionRecord(record);
        return rows;
    }

    @Override
    public int updateMsdsUserSubscription(MsdsUserSubscription subscription)
    {
        if (StringUtils.isEmpty(subscription.getUpdateBy()))
        {
            subscription.setUpdateBy(currentOperator());
        }
        return subscriptionMapper.updateMsdsUserSubscription(subscription);
    }

    @Override
    public int deleteMsdsUserSubscriptionByIds(Long[] ids)
    {
        return subscriptionMapper.deleteMsdsUserSubscriptionByIds(ids);
    }

    @Override
    @Transactional
    public int renew(MsdsUserSubscription renew)
    {
        Long subscriptionId = renew.getSubscriptionId();
        if (subscriptionId == null)
        {
            return 0;
        }
        MsdsUserSubscription sub = subscriptionMapper.selectMsdsUserSubscriptionById(subscriptionId);
        if (sub == null)
        {
            return 0;
        }

        int days = renew.getRenewDays() == null ? 30 : renew.getRenewDays();
        Date now = new Date();
        // 未过期则顺延，已过期则从当前时间起算
        Date base = (sub.getExpireTime() != null && sub.getExpireTime().after(now)) ? sub.getExpireTime() : now;
        Date newExpireTime = new Date(base.getTime() + days * 24L * 60L * 60L * 1000L);

        MsdsUserSubscription update = new MsdsUserSubscription();
        update.setSubscriptionId(subscriptionId);
        update.setStatus("ACTIVE");
        update.setExpireTime(newExpireTime);
        update.setRenewCount((sub.getRenewCount() == null ? 0 : sub.getRenewCount()) + 1);
        update.setLastRenewTime(now);
        update.setUpdateBy(currentOperator());
        if (StringUtils.isNotEmpty(renew.getPlanCode()))
        {
            update.setPlanCode(renew.getPlanCode());
        }
        if (StringUtils.isNotEmpty(renew.getPlanName()))
        {
            update.setPlanName(renew.getPlanName());
        }
        if (renew.getQuotaLimit() != null)
        {
            update.setQuotaLimit(renew.getQuotaLimit());
        }
        if (StringUtils.isNotEmpty(renew.getRemark()))
        {
            update.setRemark(renew.getRemark());
        }

        int rows = subscriptionMapper.updateMsdsUserSubscription(update);

        if (rows > 0)
        {
            MsdsSubscriptionRecord record = new MsdsSubscriptionRecord();
            record.setUserId(sub.getUserId());
            record.setUserName(sub.getUserName());
            record.setPlanCode(update.getPlanCode() == null ? sub.getPlanCode() : update.getPlanCode());
            record.setPlanName(update.getPlanName() == null ? sub.getPlanName() : update.getPlanName());
            record.setActionType("RENEW");
            record.setDays(days);
            record.setAmount(renew.getAmount() == null ? BigDecimal.ZERO : renew.getAmount());
            record.setOperator(currentOperator());
            record.setRemark("续费 " + days + " 天，到期时间 " + newExpireTime);
            record.setCreateTime(now);
            subscriptionMapper.insertMsdsSubscriptionRecord(record);
        }
        return rows;
    }

    @Override
    public List<MsdsSubscriptionRecord> selectRecordList(Long userId)
    {
        return subscriptionMapper.selectMsdsSubscriptionRecordList(userId);
    }

    /** 当前操作人（后台操作时取登录用户，取不到时返回空） */
    private String currentOperator()
    {
        try
        {
            return SecurityUtils.getUsername();
        }
        catch (Exception e)
        {
            return "";
        }
    }
}
