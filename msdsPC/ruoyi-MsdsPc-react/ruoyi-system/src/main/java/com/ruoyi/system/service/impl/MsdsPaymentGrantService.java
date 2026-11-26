package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.Date;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruoyi.system.domain.MsdsPaymentOrder;
import com.ruoyi.system.domain.MsdsSubscriptionPlan;
import com.ruoyi.system.domain.MsdsSubscriptionRecord;
import com.ruoyi.system.domain.MsdsUserSubscription;
import com.ruoyi.system.mapper.MsdsUserSubscriptionMapper;
import com.ruoyi.system.service.IMsdsSubscriptionPlanService;

/**
 * MSDS 会员权益发放 / 回收
 *
 * <p>独立成 Bean 的原因：支付回调、主动查单补偿、模拟支付三条路径都要在同一事务里
 * 完成「订单状态变更 + 权益变更 + 流水写入」。Spring 的事务是基于代理的，
 * 同一个类内部自调用不会开启事务，因此这里必须走跨 Bean 调用。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@Service
public class MsdsPaymentGrantService
{
    /** 一天的毫秒数 */
    private static final long DAY_MILLIS = 24L * 60L * 60L * 1000L;

    @Autowired
    private MsdsUserSubscriptionMapper subscriptionMapper;

    @Autowired
    private IMsdsSubscriptionPlanService planService;

    /**
     * 发放会员权益（开通或续费顺延），并写一条 action_type=PAY 的流水
     *
     * @param order 已支付订单
     * @param operator 操作人标识
     * @param remark 备注
     */
    @Transactional
    public void grant(MsdsPaymentOrder order, String operator, String remark)
    {
        if (order == null || order.getUserId() == null)
        {
            return;
        }
        int days = order.getDays() == null ? 0 : order.getDays();
        Date now = new Date();

        MsdsUserSubscription sub = subscriptionMapper.selectMsdsUserSubscriptionByUserId(order.getUserId());
        Date base = (sub != null && sub.getExpireTime() != null && sub.getExpireTime().after(now))
                ? sub.getExpireTime() : now;
        Date newExpireTime = new Date(base.getTime() + days * DAY_MILLIS);

        Integer quotaLimit = resolveQuotaLimit(order.getPlanCode());

        if (sub == null)
        {
            MsdsUserSubscription target = new MsdsUserSubscription();
            target.setUserId(order.getUserId());
            target.setUserName(order.getUserName());
            target.setPlanCode(order.getPlanCode());
            target.setPlanName(order.getPlanName());
            target.setStatus("ACTIVE");
            target.setStartTime(now);
            target.setExpireTime(newExpireTime);
            target.setQuotaLimit(quotaLimit);
            target.setRenewCount(0);
            target.setLastRenewTime(now);
            target.setSource("PAY");
            target.setRemark(remark);
            target.setCreateBy(operator);
            subscriptionMapper.insertMsdsUserSubscription(target);
        }
        else
        {
            MsdsUserSubscription update = new MsdsUserSubscription();
            update.setSubscriptionId(sub.getSubscriptionId());
            update.setPlanCode(order.getPlanCode());
            update.setPlanName(order.getPlanName());
            update.setStatus("ACTIVE");
            update.setExpireTime(newExpireTime);
            update.setQuotaLimit(quotaLimit);
            update.setRenewCount((sub.getRenewCount() == null ? 0 : sub.getRenewCount()) + 1);
            update.setLastRenewTime(now);
            update.setSource("PAY");
            update.setRemark(remark);
            update.setUpdateBy(operator);
            subscriptionMapper.updateMsdsUserSubscription(update);
        }

        MsdsSubscriptionRecord record = new MsdsSubscriptionRecord();
        record.setUserId(order.getUserId());
        record.setUserName(order.getUserName());
        record.setPlanCode(order.getPlanCode());
        record.setPlanName(order.getPlanName());
        record.setActionType("PAY");
        record.setDays(days);
        record.setAmount(order.getAmount() == null ? BigDecimal.ZERO : order.getAmount());
        record.setOperator(operator);
        record.setRemark(remark);
        record.setCreateTime(now);
        subscriptionMapper.insertMsdsSubscriptionRecord(record);
    }

    /**
     * 退款回收会员时长，并写一条 action_type=CANCEL 的流水
     *
     * @param order 被退款的订单
     * @param operator 操作人标识
     * @param reason 退款原因
     */
    @Transactional
    public void revoke(MsdsPaymentOrder order, String operator, String reason)
    {
        if (order == null || order.getUserId() == null)
        {
            return;
        }
        MsdsUserSubscription sub = subscriptionMapper.selectMsdsUserSubscriptionByUserId(order.getUserId());
        if (sub == null)
        {
            return;
        }
        int days = order.getDays() == null ? 0 : order.getDays();
        Date now = new Date();
        Date base = sub.getExpireTime() == null ? now : sub.getExpireTime();
        Date newExpireTime = new Date(base.getTime() - days * DAY_MILLIS);
        boolean expired = !newExpireTime.after(now);

        MsdsUserSubscription update = new MsdsUserSubscription();
        update.setSubscriptionId(sub.getSubscriptionId());
        update.setStatus(expired ? "EXPIRED" : "ACTIVE");
        update.setExpireTime(newExpireTime);
        update.setRemark("退款回收订阅时长" + (reason == null ? "" : "：" + reason));
        update.setUpdateBy(operator);
        subscriptionMapper.updateMsdsUserSubscription(update);

        MsdsSubscriptionRecord record = new MsdsSubscriptionRecord();
        record.setUserId(order.getUserId());
        record.setUserName(order.getUserName());
        record.setPlanCode(order.getPlanCode());
        record.setPlanName(order.getPlanName());
        record.setActionType("CANCEL");
        record.setDays(-days);
        record.setAmount(order.getAmount() == null ? BigDecimal.ZERO : order.getAmount().negate());
        record.setOperator(operator);
        record.setRemark("退款回收订阅时长");
        record.setCreateTime(now);
        subscriptionMapper.insertMsdsSubscriptionRecord(record);
    }

    /** 套餐检索配额：0 表示不限量；套餐已删除时沿用现有订阅值（传 null 表示不改） */
    private Integer resolveQuotaLimit(String planCode)
    {
        if (planCode == null || planCode.trim().isEmpty())
        {
            return null;
        }
        MsdsSubscriptionPlan plan = planService.selectMsdsSubscriptionPlanByCode(planCode);
        if (plan == null || plan.getQuotaLimit() == null)
        {
            return null;
        }
        return plan.getQuotaLimit();
    }
}
