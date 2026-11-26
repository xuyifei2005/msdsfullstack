package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.MsdsPaymentRefund;
import com.ruoyi.system.mapper.MsdsPaymentRefundMapper;
import com.ruoyi.system.service.IMsdsPaymentRefundService;

/**
 * MSDS 支付退款 Service 实现
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@Service
public class MsdsPaymentRefundServiceImpl implements IMsdsPaymentRefundService
{
    @Autowired
    private MsdsPaymentRefundMapper refundMapper;

    @Override
    public List<MsdsPaymentRefund> selectMsdsPaymentRefundList(MsdsPaymentRefund query)
    {
        return refundMapper.selectMsdsPaymentRefundList(query);
    }

    @Override
    public MsdsPaymentRefund selectMsdsPaymentRefundById(Long refundId)
    {
        return refundMapper.selectMsdsPaymentRefundById(refundId);
    }

    @Override
    public MsdsPaymentRefund selectByRefundNo(String refundNo)
    {
        if (refundNo == null || refundNo.trim().isEmpty())
        {
            return null;
        }
        return refundMapper.selectMsdsPaymentRefundByRefundNo(refundNo.trim());
    }

    @Override
    public int insertMsdsPaymentRefund(MsdsPaymentRefund refund)
    {
        return refundMapper.insertMsdsPaymentRefund(refund);
    }

    @Override
    public int updateMsdsPaymentRefund(MsdsPaymentRefund refund)
    {
        return refundMapper.updateMsdsPaymentRefund(refund);
    }

    @Override
    public int deleteMsdsPaymentRefundByIds(Long[] ids)
    {
        return refundMapper.deleteMsdsPaymentRefundByIds(ids);
    }
}
