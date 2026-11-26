package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.MsdsPaymentOrder;
import com.ruoyi.system.mapper.MsdsPaymentOrderMapper;
import com.ruoyi.system.service.IMsdsPaymentOrderService;

/**
 * MSDS 支付订单 Service 实现
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@Service
public class MsdsPaymentOrderServiceImpl implements IMsdsPaymentOrderService
{
    @Autowired
    private MsdsPaymentOrderMapper orderMapper;

    @Override
    public List<MsdsPaymentOrder> selectMsdsPaymentOrderList(MsdsPaymentOrder query)
    {
        return orderMapper.selectMsdsPaymentOrderList(query);
    }

    @Override
    public MsdsPaymentOrder selectMsdsPaymentOrderById(Long orderId)
    {
        return orderMapper.selectMsdsPaymentOrderById(orderId);
    }

    @Override
    public MsdsPaymentOrder selectByOutTradeNo(String outTradeNo)
    {
        if (outTradeNo == null || outTradeNo.trim().isEmpty())
        {
            return null;
        }
        return orderMapper.selectMsdsPaymentOrderByOutTradeNo(outTradeNo.trim());
    }

    @Override
    public MsdsPaymentOrder selectByWxOrderId(String wxOrderId)
    {
        if (wxOrderId == null || wxOrderId.trim().isEmpty())
        {
            return null;
        }
        return orderMapper.selectMsdsPaymentOrderByWxOrderId(wxOrderId.trim());
    }

    @Override
    public int insertMsdsPaymentOrder(MsdsPaymentOrder order)
    {
        return orderMapper.insertMsdsPaymentOrder(order);
    }

    @Override
    public int updateMsdsPaymentOrder(MsdsPaymentOrder order)
    {
        return orderMapper.updateMsdsPaymentOrder(order);
    }

    @Override
    public int updatePrepayInfo(Long orderId, String prepayId, String openid, Date expireTime)
    {
        return orderMapper.updatePrepayInfo(orderId, prepayId, openid, expireTime);
    }

    @Override
    public int occupyForProcessing(String outTradeNo)
    {
        return orderMapper.occupyForProcessing(outTradeNo);
    }

    @Override
    public int markSuccess(String outTradeNo, String transactionId, Date paidTime, String notifyBody)
    {
        return orderMapper.markSuccess(outTradeNo, transactionId, paidTime, notifyBody);
    }

    @Override
    public int markStatus(String outTradeNo, String status, String remark)
    {
        return orderMapper.markStatus(outTradeNo, status, remark);
    }

    @Override
    public int deleteMsdsPaymentOrderByIds(Long[] ids)
    {
        return orderMapper.deleteMsdsPaymentOrderByIds(ids);
    }
}
