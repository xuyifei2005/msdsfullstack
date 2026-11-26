package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * MSDS 支付退款对象 msds_payment_refund
 *
 * @author ruoyi
 * @date 2026-11-23
 */
public class MsdsPaymentRefund extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 退款主键 */
    private Long refundId;

    /** 商户退款单号 */
    private String refundNo;

    /** 原商户订单号 */
    private String outTradeNo;

    /** 微信支付订单号 */
    private String transactionId;

    /** 用户ID */
    private Long userId;

    /** 用户名 */
    private String userName;

    /** 退款金额 */
    private BigDecimal refundAmount;

    /** 退款原因 */
    private String refundReason;

    /** 状态：PENDING / SUCCESS / FAILED */
    private String status;

    /** 微信退款单号 */
    private String channelRefundNo;

    /** 退款回调原始报文 */
    private String notifyBody;

    /** 操作人 */
    private String operator;

    /** 退款完成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date refundTime;

    public Long getRefundId()
    {
        return refundId;
    }

    public void setRefundId(Long refundId)
    {
        this.refundId = refundId;
    }

    public String getRefundNo()
    {
        return refundNo;
    }

    public void setRefundNo(String refundNo)
    {
        this.refundNo = refundNo;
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

    public BigDecimal getRefundAmount()
    {
        return refundAmount;
    }

    public void setRefundAmount(BigDecimal refundAmount)
    {
        this.refundAmount = refundAmount;
    }

    public String getRefundReason()
    {
        return refundReason;
    }

    public void setRefundReason(String refundReason)
    {
        this.refundReason = refundReason;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getChannelRefundNo()
    {
        return channelRefundNo;
    }

    public void setChannelRefundNo(String channelRefundNo)
    {
        this.channelRefundNo = channelRefundNo;
    }

    public String getNotifyBody()
    {
        return notifyBody;
    }

    public void setNotifyBody(String notifyBody)
    {
        this.notifyBody = notifyBody;
    }

    public String getOperator()
    {
        return operator;
    }

    public void setOperator(String operator)
    {
        this.operator = operator;
    }

    public Date getRefundTime()
    {
        return refundTime;
    }

    public void setRefundTime(Date refundTime)
    {
        this.refundTime = refundTime;
    }
}
