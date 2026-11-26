package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * MSDS 支付订单对象 msds_payment_order
 *
 * <p>out_trade_no 为商户订单号，唯一索引，是支付回调幂等的锚点。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
public class MsdsPaymentOrder extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 订单主键 */
    private Long orderId;

    /** 商户订单号 */
    private String outTradeNo;

    /** 微信支付订单号 */
    private String transactionId;

    /** 下单用户 */
    private Long userId;

    /** 用户名 */
    private String userName;

    /** 套餐代码快照 */
    private String planCode;

    /** 套餐名称快照 */
    private String planName;

    /** 订单金额（元） */
    private BigDecimal amount;

    /** 购买天数快照 */
    private Integer days;

    /** 支付渠道：WECHAT / MOCK / ADMIN */
    private String channel;

    /** 订单状态：PENDING / PROCESSING / SUCCESS / CLOSED / REFUNDED / FAILED */
    private String status;

    /** JSAPI 预支付会话标识 */
    private String prepayId;

    /** 下单用户 openid */
    private String openid;

    /** 订单过期时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date expireTime;

    /** 支付完成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date paidTime;

    /** 订单关闭时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date closeTime;

    /** 支付回调原始报文 */
    private String notifyBody;

    /** 微信虚拟支付平台单号（发货幂等去重锚点） */
    private String wxOrderId;

    /** 支付场景：WECHAT_PAY 微信支付 / APPLE_IAP iOS 的 Apple 支付 */
    private String payScene;

    /** 道具 ID 快照（虚拟支付商品） */
    private String productId;

    /** 透传数据（发货推送时原样返回） */
    private String attach;

    public Long getOrderId()
    {
        return orderId;
    }

    public void setOrderId(Long orderId)
    {
        this.orderId = orderId;
    }

    public String getOutTradeNo()
    {
        return outTradeNo;
    }

    public void setOutTradeNo(String outTradeNo)
    {
        this.outTradeNo = outTradeNo;
    }

    public String getTransactionId()
    {
        return transactionId;
    }

    public void setTransactionId(String transactionId)
    {
        this.transactionId = transactionId;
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

    public BigDecimal getAmount()
    {
        return amount;
    }

    public void setAmount(BigDecimal amount)
    {
        this.amount = amount;
    }

    public Integer getDays()
    {
        return days;
    }

    public void setDays(Integer days)
    {
        this.days = days;
    }

    public String getChannel()
    {
        return channel;
    }

    public void setChannel(String channel)
    {
        this.channel = channel;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getPrepayId()
    {
        return prepayId;
    }

    public void setPrepayId(String prepayId)
    {
        this.prepayId = prepayId;
    }

    public String getOpenid()
    {
        return openid;
    }

    public void setOpenid(String openid)
    {
        this.openid = openid;
    }

    public Date getExpireTime()
    {
        return expireTime;
    }

    public void setExpireTime(Date expireTime)
    {
        this.expireTime = expireTime;
    }

    public Date getPaidTime()
    {
        return paidTime;
    }

    public void setPaidTime(Date paidTime)
    {
        this.paidTime = paidTime;
    }

    public Date getCloseTime()
    {
        return closeTime;
    }

    public void setCloseTime(Date closeTime)
    {
        this.closeTime = closeTime;
    }

    public String getNotifyBody()
    {
        return notifyBody;
    }

    public void setNotifyBody(String notifyBody)
    {
        this.notifyBody = notifyBody;
    }

    public String getWxOrderId()
    {
        return wxOrderId;
    }

    public void setWxOrderId(String wxOrderId)
    {
        this.wxOrderId = wxOrderId;
    }

    public String getPayScene()
    {
        return payScene;
    }

    public void setPayScene(String payScene)
    {
        this.payScene = payScene;
    }

    public String getProductId()
    {
        return productId;
    }

    public void setProductId(String productId)
    {
        this.productId = productId;
    }

    public String getAttach()
    {
        return attach;
    }

    public void setAttach(String attach)
    {
        this.attach = attach;
    }
}
