package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * MSDS 会员套餐对象 msds_subscription_plan
 *
 * <p>支付前置：套餐必须有价格与时长，否则无法计算订单金额。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
public class MsdsSubscriptionPlan extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 套餐主键 */
    private Long planId;

    /** 套餐代码 */
    private String planCode;

    /** 套餐名称 */
    private String planName;

    /** 售价（元），下单以服务端此值为准 */
    private BigDecimal price;

    /** 订阅天数 */
    private Integer days;

    /** 单次检索可见条数，0 表示不限 */
    private Integer quotaLimit;

    /** 状态：0 上架 / 1 下架 */
    private String status;

    /** 排序 */
    private Integer sortOrder;

    /** 服务协议 / 退款政策链接 */
    private String agreementUrl;

    /** 微信虚拟支付道具 ID（虚拟支付的商品必须在 MP 道具管理创建并发布后回填） */
    private String productId;

    public Long getPlanId()
    {
        return planId;
    }

    public void setPlanId(Long planId)
    {
        this.planId = planId;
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

    public BigDecimal getPrice()
    {
        return price;
    }

    public void setPrice(BigDecimal price)
    {
        this.price = price;
    }

    public Integer getDays()
    {
        return days;
    }

    public void setDays(Integer days)
    {
        this.days = days;
    }

    public Integer getQuotaLimit()
    {
        return quotaLimit;
    }

    public void setQuotaLimit(Integer quotaLimit)
    {
        this.quotaLimit = quotaLimit;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public Integer getSortOrder()
    {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder)
    {
        this.sortOrder = sortOrder;
    }

    public String getAgreementUrl()
    {
        return agreementUrl;
    }

    public void setAgreementUrl(String agreementUrl)
    {
        this.agreementUrl = agreementUrl;
    }

    public String getProductId()
    {
        return productId;
    }

    public void setProductId(String productId)
    {
        this.productId = productId;
    }
}
