package com.ruoyi.system.service;

import java.util.Date;
import java.util.List;
import com.ruoyi.system.domain.MsdsPaymentOrder;

/**
 * MSDS 支付订单 Service 接口
 *
 * @author ruoyi
 * @date 2026-11-23
 */
public interface IMsdsPaymentOrderService
{
    /** 查询支付订单列表 */
    public List<MsdsPaymentOrder> selectMsdsPaymentOrderList(MsdsPaymentOrder query);

    /** 按主键查询订单 */
    public MsdsPaymentOrder selectMsdsPaymentOrderById(Long orderId);

    /** 按商户订单号查询订单 */
    public MsdsPaymentOrder selectByOutTradeNo(String outTradeNo);

    /** 按微信虚拟支付平台单号查询订单 */
    public MsdsPaymentOrder selectByWxOrderId(String wxOrderId);

    /** 新增订单 */
    public int insertMsdsPaymentOrder(MsdsPaymentOrder order);

    /** 修改订单 */
    public int updateMsdsPaymentOrder(MsdsPaymentOrder order);

    /** 写入预支付信息 */
    public int updatePrepayInfo(Long orderId, String prepayId, String openid, Date expireTime);

    /** 抢占订单处理权（PENDING → PROCESSING） */
    public int occupyForProcessing(String outTradeNo);

    /** 标记支付成功 */
    public int markSuccess(String outTradeNo, String transactionId, Date paidTime, String notifyBody);

    /** 标记订单状态 */
    public int markStatus(String outTradeNo, String status, String remark);

    /** 删除订单 */
    public int deleteMsdsPaymentOrderByIds(Long[] ids);
}
