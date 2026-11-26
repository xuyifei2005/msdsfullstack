package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.MsdsPaymentOrder;

/**
 * MSDS 支付订单 Mapper
 *
 * <p>out_trade_no 唯一，是支付回调幂等的锚点。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
public interface MsdsPaymentOrderMapper
{
    /** 查询支付订单列表 */
    public List<MsdsPaymentOrder> selectMsdsPaymentOrderList(MsdsPaymentOrder query);

    /** 按主键查询订单 */
    public MsdsPaymentOrder selectMsdsPaymentOrderById(Long orderId);

    /** 按商户订单号查询订单 */
    public MsdsPaymentOrder selectMsdsPaymentOrderByOutTradeNo(String outTradeNo);

    /** 按微信虚拟支付平台单号查询订单（发货幂等锚点） */
    public MsdsPaymentOrder selectMsdsPaymentOrderByWxOrderId(String wxOrderId);

    /** 新增订单 */
    public int insertMsdsPaymentOrder(MsdsPaymentOrder order);

    /** 修改订单 */
    public int updateMsdsPaymentOrder(MsdsPaymentOrder order);

    /** 写入预支付信息（prepay_id / openid / 过期时间） */
    public int updatePrepayInfo(@Param("orderId") Long orderId, @Param("prepayId") String prepayId,
            @Param("openid") String openid, @Param("expireTime") Date expireTime);

    /**
     * 抢占订单处理权：仅当状态为 PENDING 时改为 PROCESSING。
     *
     * @return 受影响行数，1 表示本次抢到处理权；0 表示已被其他线程或回调处理过
     */
    public int occupyForProcessing(@Param("outTradeNo") String outTradeNo);

    /** 标记订单支付成功 */
    public int markSuccess(@Param("outTradeNo") String outTradeNo, @Param("transactionId") String transactionId,
            @Param("paidTime") Date paidTime, @Param("notifyBody") String notifyBody);

    /** 标记订单为指定状态（FAILED / CLOSED / REFUNDED） */
    public int markStatus(@Param("outTradeNo") String outTradeNo, @Param("status") String status,
            @Param("remark") String remark);

    /** 删除订单 */
    public int deleteMsdsPaymentOrderByIds(Long[] ids);
}
