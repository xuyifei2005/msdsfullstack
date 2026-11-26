package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.MsdsPaymentRefund;

/**
 * MSDS 支付退款 Mapper
 *
 * @author ruoyi
 * @date 2026-11-23
 */
public interface MsdsPaymentRefundMapper
{
    /** 查询退款列表 */
    public List<MsdsPaymentRefund> selectMsdsPaymentRefundList(MsdsPaymentRefund query);

    /** 按主键查询退款 */
    public MsdsPaymentRefund selectMsdsPaymentRefundById(Long refundId);

    /** 按商户退款单号查询 */
    public MsdsPaymentRefund selectMsdsPaymentRefundByRefundNo(String refundNo);

    /** 新增退款单 */
    public int insertMsdsPaymentRefund(MsdsPaymentRefund refund);

    /** 修改退款单 */
    public int updateMsdsPaymentRefund(MsdsPaymentRefund refund);

    /** 删除退款单 */
    public int deleteMsdsPaymentRefundByIds(Long[] ids);
}
