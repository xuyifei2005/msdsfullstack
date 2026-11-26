package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * MSDS 会员订阅对象 msds_user_subscription
 *
 * <p>用于「非续费用户单次检索只返回 3 条」的配额体系：订阅有效即解锁全部结果。</p>
 *
 * @author ruoyi
 * @date 2026-11-22
 */
public class MsdsUserSubscription extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 订阅主键 */
    private Long subscriptionId;

    /** 关联 sys_user.user_id */
    private Long userId;

    /** 用户名（冗余字段，便于后台按用户名检索） */
    private String userName;

    /** 套餐代码：FREE/PRO/ENTERPRISE */
    private String planCode;

    /** 套餐名称 */
    private String planName;

    /** 状态：ACTIVE/EXPIRED/CANCELLED（查询时按到期时间实时校正） */
    private String status;

    /** 生效时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    /** 到期时间（为空表示长期有效） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date expireTime;

    /** 单次检索可见条数，0 或空表示不限 */
    private Integer quotaLimit;

    /** 累计续费次数 */
    private Integer renewCount;

    /** 最近续费时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastRenewTime;

    /** 来源：ADMIN/ORDER */
    private String source;

    /** 剩余天数（查询时计算，过期为 0） */
    private Integer remainDays;

    /** 续费增加天数（非表字段，续费时传入） */
    private Integer renewDays;

    /** 续费金额（非表字段） */
    private BigDecimal amount;

    public Long getSubscriptionId()
    {
        return subscriptionId;
    }

    public void setSubscriptionId(Long subscriptionId)
    {
        this.subscriptionId = subscriptionId;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public String getUserName()
    {
        return userName;
    }

    public void setUserName(String userName)
    {
        this.userName = userName;
    }

    public String getPlanCode()
    {
        return planCode;
    }

    public void setPlanCode(String planCode)
    {
        this.planCode = planCode;
    }

    public String getPlanName()
    {
        return planName;
    }

    public void setPlanName(String planName)
    {
        this.planName = planName;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Date getStartTime()
    {
        return startTime;
    }

    public void setStartTime(Date startTime)
    {
        this.startTime = startTime;
    }

    public Date getExpireTime()
    {
        return expireTime;
    }

    public void setExpireTime(Date expireTime)
    {
        this.expireTime = expireTime;
    }

    public Integer getQuotaLimit()
    {
        return quotaLimit;
    }

    public void setQuotaLimit(Integer quotaLimit)
    {
        this.quotaLimit = quotaLimit;
    }

    public Integer getRenewCount()
    {
        return renewCount;
    }

    public void setRenewCount(Integer renewCount)
    {
        this.renewCount = renewCount;
    }

    public Date getLastRenewTime()
    {
        return lastRenewTime;
    }

    public void setLastRenewTime(Date lastRenewTime)
    {
        this.lastRenewTime = lastRenewTime;
    }

    public String getSource()
    {
        return source;
    }

    public void setSource(String source)
    {
        this.source = source;
    }

    public Integer getRemainDays()
    {
        return remainDays;
    }

    public void setRemainDays(Integer remainDays)
    {
        this.remainDays = remainDays;
    }

    public Integer getRenewDays()
    {
        return renewDays;
    }

    public void setRenewDays(Integer renewDays)
    {
        this.renewDays = renewDays;
    }

    public BigDecimal getAmount()
    {
        return amount;
    }

    public void setAmount(BigDecimal amount)
    {
        this.amount = amount;
    }
}
