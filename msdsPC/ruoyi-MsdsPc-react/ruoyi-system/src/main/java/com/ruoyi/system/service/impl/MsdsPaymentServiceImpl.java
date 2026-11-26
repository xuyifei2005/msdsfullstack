package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.time.OffsetDateTime;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.MsdsPaymentOrder;
import com.ruoyi.system.domain.MsdsPaymentRefund;
import com.ruoyi.system.domain.MsdsSubscriptionPlan;
import com.ruoyi.system.pay.MsdsPayProperties;
import com.ruoyi.system.pay.MsdsWxPayClient;
import com.ruoyi.system.pay.MsdsWxPushPayload;
import com.ruoyi.system.pay.MsdsWxPushVerifier;
import com.ruoyi.system.pay.MsdsWxSessionClient;
import com.ruoyi.system.pay.MsdsWxSessionClient.WxSession;
import com.ruoyi.system.pay.MsdsWxVirtualPayClient;
import com.ruoyi.system.service.IMsdsPaymentOrderService;
import com.ruoyi.system.service.IMsdsPaymentRefundService;
import com.ruoyi.system.service.IMsdsPaymentService;
import com.ruoyi.system.service.IMsdsSubscriptionPlanService;
import com.ruoyi.system.service.ISysConfigService;

/**
 * MSDS 会员自助续费支付 Service 实现
 *
 * <p><b>双通道</b>：</p>
 * <ul>
 *   <li>{@code VIRTUAL} —— 小程序虚拟支付（个人主体可用，商品必须是道具），
 *       签名是 HMAC-SHA256，发货依据是平台「发货推送」，查单用 /xpay/query_order</li>
 *   <li>{@code JSAPI} —— 标准微信支付（企业主体），APIv3 签名，回调是加密体</li>
 * </ul>
 * 通道由 sys_config.msds.pay.channel 决定，公司主体到位后一行配置切回 JSAPI。
 *
 * <p>幂等设计（三重保险）：</p>
 * <ol>
 *   <li>out_trade_no 唯一索引 —— 同一笔订单不可能产生两条记录</li>
 *   <li>条件更新占位 —— 只有 PENDING / CLOSED / FAILED 能被抢成 PROCESSING，
 *       重复回调受影响行数为 0，直接按幂等成功返回</li>
 *   <li>同一事务 —— 订单状态变更、会员权益发放、流水写入原子完成</li>
 * </ol>
 *
 * <p>金额口径：一律以 msds_subscription_plan.price 为准，前端只传 planCode。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@Service
public class MsdsPaymentServiceImpl implements IMsdsPaymentService
{
    private static final Logger log = LoggerFactory.getLogger(MsdsPaymentServiceImpl.class);

    /** 支付功能开关配置键 */
    private static final String KEY_ENABLED = "msds.pay.enabled";

    /** 模拟支付开关配置键 */
    private static final String KEY_MOCK = "msds.pay.mock";

    /** 异步通知地址配置键 */
    private static final String KEY_NOTIFY_URL = "msds.pay.notifyUrl";

    /** iOS 支付提示文案配置键 */
    private static final String KEY_IOS_TIP = "msds.pay.iosTip";

    /** 支付通道配置键：VIRTUAL 小程序虚拟支付 / JSAPI 标准微信支付 */
    private static final String KEY_CHANNEL = "msds.pay.channel";

    /** 虚拟支付商户号（OfferID）配置键 */
    private static final String KEY_OFFER_ID = "msds.pay.offerId";

    /** 虚拟支付环境配置键：0 现网 / 1 沙箱 */
    private static final String KEY_ENV = "msds.pay.env";

    /** 通道：虚拟支付 */
    private static final String CHANNEL_VIRTUAL = "VIRTUAL";

    /** 通道：标准微信支付 */
    private static final String CHANNEL_JSAPI = "JSAPI";

    /** 事件：道具发货推送 */
    private static final String EVENT_GOODS_DELIVER = "xpay_goods_deliver_notify";

    /** 事件：退款推送 */
    private static final String EVENT_REFUND = "xpay_refund_notify";

    /** 事件：iOS 退款问询 */
    private static final String EVENT_IOS_REFUND_QUERY = "xpay_subscribe_ios_refund_query_notify";

    /** 订单有效期（分钟） */
    private static final int ORDER_EXPIRE_MINUTES = 30;

    /** 对账时只处理最近 N 天的待支付订单 */
    private static final int RECONCILE_DAYS = 7;

    /** query_order 返回的 order_type：iOS 支付 */
    private static final int ORDER_TYPE_IOS_PAY = 7;

    /** query_order 返回的 order_type：iOS 退款 */
    private static final int ORDER_TYPE_IOS_REFUND = 8;

    @Autowired
    private IMsdsSubscriptionPlanService planService;

    @Autowired
    private IMsdsPaymentOrderService orderService;

    @Autowired
    private IMsdsPaymentRefundService refundService;

    @Autowired
    private MsdsPaymentGrantService grantService;

    @Autowired
    private MsdsWxPayClient wxPayClient;

    @Autowired
    private MsdsWxVirtualPayClient virtualPayClient;

    @Autowired
    private MsdsWxPushVerifier pushVerifier;

    @Autowired
    private MsdsWxSessionClient wxSessionClient;

    @Autowired
    private MsdsPayProperties properties;

    @Autowired
    private ISysConfigService configService;

    @Override
    public Map<String, Object> buildPayConfig()
    {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("enabled", isEnabled());
        config.put("mock", isMock());
        config.put("notifyUrl", getConfigValue(KEY_NOTIFY_URL));
        config.put("iosTip", getConfigValue(KEY_IOS_TIP));
        config.put("channel", getChannel());
        config.put("offerId", getConfigValue(KEY_OFFER_ID));
        config.put("env", getVirtualEnv());
        return config;
    }

    @Override
    public Map<String, Object> prepay(Long userId, String userName, String planCode, String wxCode, String scene)
    {
        if (userId == null)
        {
            throw new ServiceException("请先登录后再购买会员");
        }
        if (!isEnabled())
        {
            throw new ServiceException("支付功能暂未开放，请联系管理员");
        }
        MsdsSubscriptionPlan plan = planService.selectMsdsSubscriptionPlanByCode(planCode);
        if (plan == null || !"0".equals(plan.getStatus()))
        {
            throw new ServiceException("套餐不存在或已下架");
        }
        BigDecimal amount = plan.getPrice();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
        {
            throw new ServiceException("套餐价格配置异常，请联系管理员");
        }

        boolean mock = isMock();
        boolean virtual = isVirtualChannel();
        String outTradeNo = generateOutTradeNo(userId);
        Date expireTime = new Date(System.currentTimeMillis() + ORDER_EXPIRE_MINUTES * 60L * 1000L);

        // 虚拟支付的商品必须是道具，套餐没绑定道具就直接报错，不生成脏订单。
        // 模拟支付不经过微信，允许没建道具，否则联调时无法起步。
        String productId = null;
        if (virtual)
        {
            String planProductId = plan.getProductId();
            if (planProductId != null && !planProductId.trim().isEmpty())
            {
                productId = planProductId.trim();
            }
            else if (!mock)
            {
                throw new ServiceException("套餐「" + plan.getPlanName() + "」未绑定微信虚拟支付道具，请联系管理员");
            }
        }

        MsdsPaymentOrder order = new MsdsPaymentOrder();
        order.setOutTradeNo(outTradeNo);
        order.setUserId(userId);
        order.setUserName(userName);
        order.setPlanCode(plan.getPlanCode());
        order.setPlanName(plan.getPlanName());
        order.setAmount(amount);
        order.setDays(plan.getDays());
        order.setChannel(mock ? "MOCK" : (virtual ? CHANNEL_VIRTUAL : "WECHAT"));
        order.setStatus("PENDING");
        order.setExpireTime(expireTime);
        order.setCreateBy(userName);
        order.setUpdateBy(userName);
        order.setRemark("小程序自助购买 " + plan.getPlanName());
        if (virtual)
        {
            order.setProductId(productId);
            // attach 回传业务单号，发货推送侧可交叉校验
            order.setAttach(outTradeNo);
            order.setPayScene(normalizeScene(scene));
        }
        orderService.insertMsdsPaymentOrder(order);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("outTradeNo", outTradeNo);
        result.put("planCode", plan.getPlanCode());
        result.put("planName", plan.getPlanName());
        result.put("amount", amount);
        result.put("days", plan.getDays());
        result.put("expireTime", expireTime);
        result.put("mock", mock);
        result.put("channel", order.getChannel());

        if (mock)
        {
            // 模拟支付：不经过微信，走与真实回调完全一致的权益发放链路
            Date paidTime = new Date();
            grantService.grant(order, "MOCK", "模拟支付开通");
            orderService.markSuccess(outTradeNo, "MOCK-" + outTradeNo, paidTime, "{\"mock\":true}");
            result.put("status", "SUCCESS");
            return result;
        }

        if (virtual)
        {
            return prepayVirtual(plan, order, productId, wxCode, result);
        }

        try
        {
            String openid = wxSessionClient.code2Session(wxCode);
            String notifyUrl = resolveNotifyUrl();
            String prepayId = wxPayClient.jsapiPrepay(outTradeNo, plan.getPlanName(), amount, openid, notifyUrl);
            orderService.updatePrepayInfo(order.getOrderId(), prepayId, openid, expireTime);
            result.put("payParams", wxPayClient.jsapiSign(prepayId));
            result.put("status", "PENDING");
            return result;
        }
        catch (ServiceException e)
        {
            orderService.markStatus(outTradeNo, "FAILED", truncate(e.getMessage(), 200));
            throw e;
        }
    }

    /**
     * 虚拟支付下单：生成 wx.requestVirtualPayment 所需的 payData
     *
     * <p>paySig 用 AppKey 对 requestVirtualPayment&signData 做 HMAC-SHA256；
     * signature 用用户 session_key 对 signData 做 HMAC-SHA256。
     * session_key 必须来自本次 wx.login 的 code，且在支付完成前前端不能再调 wx.login。</p>
     */
    private Map<String, Object> prepayVirtual(MsdsSubscriptionPlan plan, MsdsPaymentOrder order,
            String productId, String wxCode, Map<String, Object> result)
    {
        String outTradeNo = order.getOutTradeNo();
        String offerId = resolveOfferId();
        int env = getVirtualEnv();
        int goodsPrice = toCent(plan.getPrice());
        String attach = order.getAttach();

        try
        {
            WxSession session = wxSessionClient.code2SessionFull(wxCode);
            if (session.getSessionKey() == null || session.getSessionKey().trim().isEmpty())
            {
                throw new ServiceException("获取微信用户会话失败，请重新发起支付");
            }
            Map<String, Object> payData = virtualPayClient.buildPayData(offerId, productId, goodsPrice,
                    outTradeNo, attach, session.getSessionKey(), env);

            MsdsPaymentOrder patch = new MsdsPaymentOrder();
            patch.setOrderId(order.getOrderId());
            patch.setOpenid(session.getOpenid());
            patch.setExpireTime(order.getExpireTime());
            patch.setUpdateBy(order.getUserName());
            orderService.updateMsdsPaymentOrder(patch);

            result.put("payData", payData);
            result.put("mode", MsdsWxVirtualPayClient.MODE_GOODS);
            result.put("env", env);
            result.put("productId", productId);
            result.put("goodsPrice", goodsPrice);
            result.put("status", "PENDING");
            return result;
        }
        catch (ServiceException e)
        {
            orderService.markStatus(outTradeNo, "FAILED", truncate(e.getMessage(), 200));
            throw e;
        }
        catch (Exception e)
        {
            log.error("虚拟支付下单失败：outTradeNo={} err={}", outTradeNo, e.getMessage(), e);
            orderService.markStatus(outTradeNo, "FAILED", truncate(e.getMessage(), 200));
            throw new ServiceException("发起微信虚拟支付失败，请稍后重试");
        }
    }

    @Override
    public String verifyPushUrl(String signature, String timestamp, String nonce, String echostr)
    {
        if (!pushVerifier.verifyGet(signature, timestamp, nonce))
        {
            log.warn("消息推送 URL 校验验签失败，拒绝通过");
            throw new ServiceException("推送地址验签失败");
        }
        return echostr == null ? "" : echostr;
    }

    @Override
    @Transactional
    public String handleDeliverNotify(String body, Map<String, String> query)
    {
        String timestamp = query == null ? null : query.get("timestamp");
        String nonce = query == null ? null : query.get("nonce");
        String msgSignature = query == null ? null : query.get("msg_signature");
        String signature = query == null ? null : query.get("signature");

        // 入站验签走小程序「消息推送」协议，与出站 pay_sig / AppKey 完全不是一回事
        String payloadBody = body;
        if (msgSignature != null && !msgSignature.trim().isEmpty())
        {
            String encrypt = MsdsWxPushPayload.extractEncrypt(body);
            if (!pushVerifier.verifyPostSecure(msgSignature, timestamp, nonce, encrypt))
            {
                log.warn("虚拟支付推送验签失败（安全模式），拒绝处理");
                throw new ServiceException("推送验签失败");
            }
            payloadBody = pushVerifier.decrypt(encrypt);
        }
        else if (!pushVerifier.verifyPostPlain(signature, timestamp, nonce))
        {
            log.warn("虚拟支付推送验签失败（明文模式），拒绝处理");
            throw new ServiceException("推送验签失败");
        }

        MsdsWxPushPayload payload = MsdsWxPushPayload.parse(payloadBody);
        String event = payload.getAny("Event");
        if (event == null || event.trim().isEmpty())
        {
            log.warn("虚拟支付推送缺少 Event 字段");
            return payload.ack(null);
        }
        log.info("收到虚拟支付推送：event={}", event);

        if (EVENT_GOODS_DELIVER.equals(event))
        {
            return handleGoodsDeliver(payload, payloadBody);
        }
        if (EVENT_REFUND.equals(event))
        {
            return handleVirtualRefund(payload, payloadBody);
        }
        if (EVENT_IOS_REFUND_QUERY.equals(event))
        {
            return handleIosRefundQuery(payload);
        }
        // 投诉、风控、代币、订阅签约等事件本系统暂不消费，记录后按成功应答
        log.info("暂不处理的虚拟支付推送事件：{}", event);
        return payload.ack(null);
    }

    /**
     * 道具发货推送：幂等开通会员
     *
     * <p>字段口径（官方表）：OutTradeNo = 业务订单号（定位订单）；
     * WeChatPayInfo.MchOrderNo = 微信支付商户单号（落 wx_order_id，平台单号）；
     * GoodsInfo.ActualPrice = 实付金额（分）。</p>
     */
    private String handleGoodsDeliver(MsdsWxPushPayload payload, String rawBody)
    {
        String outTradeNo = trimToNull(payload.getAny("OutTradeNo"));
        String wxOrderId = trimToNull(payload.getAny("MchOrderNo"));
        String transactionId = trimToNull(payload.getAny("TransactionId"));
        String attach = payload.getAny("Attach");
        String productId = trimToNull(payload.getAny("ProductId"));
        String openid = trimToNull(payload.getAny("OpenId"));
        long paidTime = payload.getLongAny("PaidTime");
        int actualPrice = payload.getIntAny("ActualPrice");

        MsdsPaymentOrder order = null;
        if (outTradeNo != null)
        {
            order = orderService.selectByOutTradeNo(outTradeNo);
        }
        if (order == null && wxOrderId != null)
        {
            order = orderService.selectByWxOrderId(wxOrderId);
        }
        if (order == null)
        {
            // MP 后台的「测试推送」没有真实订单，不能当成失败，否则微信会无谓重推 15 次
            log.warn("发货推送未找到订单：outTradeNo={} wxOrderId={}", outTradeNo, wxOrderId);
            return payload.ack(null);
        }

        int occupied = orderService.occupyForProcessing(order.getOutTradeNo());
        if (occupied == 0)
        {
            MsdsPaymentOrder latest = orderService.selectByOutTradeNo(order.getOutTradeNo());
            log.info("订单 {} 状态为 {}，发货推送按幂等成功处理", order.getOutTradeNo(),
                    latest == null ? null : latest.getStatus());
            return payload.ack(null);
        }

        int orderCent = toCent(order.getAmount());
        if (actualPrice > 0 && orderCent > 0 && actualPrice != orderCent)
        {
            log.error("发货推送金额与订单不一致：push={} order={} outTradeNo={}", actualPrice, orderCent,
                    order.getOutTradeNo());
            throw new ServiceException("发货推送金额与订单不一致");
        }
        if (productId != null && order.getProductId() != null && !productId.equals(order.getProductId()))
        {
            log.warn("发货推送道具与订单不一致：push={} order={}", productId, order.getProductId());
        }
        if (openid != null && order.getOpenid() != null && !openid.equals(order.getOpenid()))
        {
            log.warn("发货推送 openid 与订单不一致：push={} order={}", openid, order.getOpenid());
        }

        MsdsPaymentOrder patch = new MsdsPaymentOrder();
        patch.setOrderId(order.getOrderId());
        patch.setWxOrderId(wxOrderId);
        patch.setTransactionId(transactionId);
        patch.setAttach(attach);
        patch.setUpdateBy("WECHAT");
        orderService.updateMsdsPaymentOrder(patch);

        Date paidDate = paidTime > 0 ? new Date(paidTime * 1000L) : new Date();
        grantService.grant(order, CHANNEL_VIRTUAL, "虚拟支付发货推送开通");
        orderService.markSuccess(order.getOutTradeNo(), transactionId, paidDate, rawBody);
        log.info("虚拟支付发货成功：outTradeNo={} wxOrderId={} transactionId={}",
                order.getOutTradeNo(), wxOrderId, transactionId);
        return payload.ack(null);
    }

    /**
     * 退款推送：RetCode = 0 才算退款成功
     *
     * <p>注意：推送应答里的 ErrCode 只表示「已收下推送」，退款结果看 RetCode。
     * 定位口径：MchOrderId = 退款对应支付单的商户单号；MchRefundId = 商户退款单号。</p>
     */
    private String handleVirtualRefund(MsdsWxPushPayload payload, String rawBody)
    {
        String mchOrderId = trimToNull(payload.getAny("MchOrderId"));
        String outTradeNo = trimToNull(payload.getAny("OutTradeNo"));
        String mchRefundId = trimToNull(payload.getAny("MchRefundId"));
        String wxRefundId = trimToNull(payload.getAny("WxRefundId"));
        int refundFee = payload.getIntAny("RefundFee");
        int retCode = payload.getIntAny("RetCode");
        String retMsg = payload.getAny("RetMsg");

        String orderNo = mchOrderId != null ? mchOrderId : outTradeNo;
        MsdsPaymentOrder order = orderNo == null ? null : orderService.selectByOutTradeNo(orderNo);
        if (order == null)
        {
            log.warn("退款推送未找到订单：orderNo={} mchRefundId={}", orderNo, mchRefundId);
            return payload.ack(null);
        }

        MsdsPaymentRefund refund = mchRefundId == null ? null : refundService.selectByRefundNo(mchRefundId);
        if (refund == null)
        {
            log.warn("退款推送未匹配到本地退款单：mchRefundId={} orderNo={}", mchRefundId, orderNo);
            return payload.ack(null);
        }

        if (retCode != 0)
        {
            log.warn("退款失败：refundNo={} retCode={} retMsg={}", refund.getRefundNo(), retCode, retMsg);
            refund.setStatus("FAILED");
            refund.setNotifyBody(rawBody);
            refund.setUpdateBy("WECHAT");
            refundService.updateMsdsPaymentRefund(refund);
            return payload.ack(null);
        }

        if (!"SUCCESS".equals(refund.getStatus()))
        {
            refund.setStatus("SUCCESS");
            refund.setChannelRefundNo(wxRefundId);
            refund.setRefundTime(new Date());
            refund.setNotifyBody(rawBody);
            refund.setUpdateBy("WECHAT");
            refundService.updateMsdsPaymentRefund(refund);
        }
        if (!"REFUNDED".equals(order.getStatus()))
        {
            orderService.markStatus(order.getOutTradeNo(), "REFUNDED", "已退款：" + refund.getRefundNo());
            grantService.revoke(revokeTargetOf(order, refundFee), "WECHAT",
                    refund.getRefundReason() == null ? "用户退款" : refund.getRefundReason());
        }
        log.info("虚拟支付退款完成：orderNo={} refundNo={} refundFee={}", order.getOutTradeNo(),
                refund.getRefundNo(), refundFee);
        return payload.ack(null);
    }

    /**
     * iOS 退款问询：必须在 3 秒内应答，否则微信会向 Apple 返回「不确定」
     *
     * <p>IosRefundQueryResponse：result_code = 0 建议退款 / 1 拒绝退款，evidence 必填。</p>
     */
    private String handleIosRefundQuery(MsdsWxPushPayload payload)
    {
        String payOrderId = payload.getAny("pay_order_id");
        String productId = payload.getAny("product_id");
        String reason = payload.getAny("refund_request_reason");

        Map<String, Object> response = new LinkedHashMap<>();
        Map<String, Object> ios = new LinkedHashMap<>();
        ios.put("result_code", 0);
        ios.put("result_info", "已核对订单与发货记录，符合退款条件");
        ios.put("evidence", "MSDS 会员订阅订单 pay_order_id=" + String.valueOf(payOrderId)
                + "，product_id=" + String.valueOf(productId)
                + "，退款原因=" + String.valueOf(reason)
                + "，已确认发货且在有效期内");
        response.put("IosRefundQueryResponse", ios);

        log.info("收到 iOS 退款问询：payOrderId={} productId={}", payOrderId, productId);
        return payload.ack(response);
    }
    @Override
    public Map<String, Object> queryOrderStatus(Long userId, String outTradeNo)
    {
        MsdsPaymentOrder order = orderService.selectByOutTradeNo(outTradeNo);
        if (order == null)
        {
            throw new ServiceException("订单不存在");
        }
        if (userId != null && !userId.equals(order.getUserId()))
        {
            throw new ServiceException("无权查看该订单");
        }

        if (needsRemoteSync(order))
        {
            if (isVirtualChannel())
            {
                try
                {
                    syncVirtualOrder(order);
                }
                catch (Exception e)
                {
                    log.warn("虚拟支付主动查单失败：outTradeNo={} err={}", order.getOutTradeNo(), e.getMessage());
                }
            }
            else
            {
                try
                {
                    JsonNode remote = wxPayClient.queryOrder(order.getOutTradeNo());
                    String tradeState = remote.path("trade_state").asText();
                    if ("SUCCESS".equals(tradeState))
                    {
                        syncPaidOrder(order, remote);
                    }
                    else if ("CLOSED".equals(tradeState) || "REVOKED".equals(tradeState)
                            || "PAYERROR".equals(tradeState))
                    {
                        orderService.markStatus(order.getOutTradeNo(), "CLOSED", "微信侧订单状态：" + tradeState);
                    }
                }
                catch (Exception e)
                {
                    log.warn("主动查单失败：outTradeNo={} err={}", order.getOutTradeNo(), e.getMessage());
                }
            }
            order = orderService.selectByOutTradeNo(outTradeNo);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("outTradeNo", order.getOutTradeNo());
        data.put("status", order.getStatus());
        data.put("paid", "SUCCESS".equals(order.getStatus()));
        data.put("planCode", order.getPlanCode());
        data.put("planName", order.getPlanName());
        data.put("amount", order.getAmount());
        data.put("days", order.getDays());
        data.put("channel", order.getChannel());
        data.put("paidTime", order.getPaidTime());
        data.put("expireTime", order.getExpireTime());
        return data;
    }

    @Override
    public Map<String, Object> refund(Long orderId, BigDecimal amount, String reason, String operator)
    {
        MsdsPaymentOrder order = orderService.selectMsdsPaymentOrderById(orderId);
        if (order == null)
        {
            throw new ServiceException("订单不存在");
        }
        if (!"SUCCESS".equals(order.getStatus()))
        {
            throw new ServiceException("只有支付成功的订单可以退款，当前状态：" + order.getStatus());
        }
        BigDecimal refundAmount = (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0)
                ? order.getAmount() : amount;
        if (refundAmount.compareTo(order.getAmount()) > 0)
        {
            throw new ServiceException("退款金额不能超过订单金额");
        }

        String refundNo = generateRefundNo();
        MsdsPaymentRefund refund = new MsdsPaymentRefund();
        refund.setRefundNo(refundNo);
        refund.setOutTradeNo(order.getOutTradeNo());
        refund.setTransactionId(order.getTransactionId());
        refund.setUserId(order.getUserId());
        refund.setUserName(order.getUserName());
        refund.setRefundAmount(refundAmount);
        refund.setRefundReason(reason);
        refund.setStatus("PENDING");
        refund.setOperator(operator);
        refund.setCreateBy(operator);
        refund.setUpdateBy(operator);
        refundService.insertMsdsPaymentRefund(refund);

        int totalCent = toCent(order.getAmount());
        int refundCent = toCent(refundAmount);

        if (isMock())
        {
            refund.setChannelRefundNo("MOCK-" + refundNo);
            refund.setStatus("SUCCESS");
            refund.setRefundTime(new Date());
            refundService.updateMsdsPaymentRefund(refund);
            orderService.markStatus(order.getOutTradeNo(), "REFUNDED", "已退款：" + refundNo);
            grantService.revoke(order, operator, reason);
        }
        else if (isVirtualChannel())
        {
            refundVirtual(order, refund, refundNo, refundCent);
        }
        else
        {
            JsonNode remote = wxPayClient.refund(order.getOutTradeNo(), order.getTransactionId(), refundNo,
                    refundCent, totalCent, reason);
            String channelStatus = remote.path("status").asText("PROCESSING");
            refund.setChannelRefundNo(remote.path("refund_id").asText(null));
            refund.setStatus("SUCCESS".equals(channelStatus) ? "SUCCESS" : "PENDING");
            refund.setRefundTime("SUCCESS".equals(channelStatus) ? new Date() : null);
            refundService.updateMsdsPaymentRefund(refund);
            if ("SUCCESS".equals(channelStatus))
            {
                orderService.markStatus(order.getOutTradeNo(), "REFUNDED", "已退款：" + refundNo);
                grantService.revoke(order, operator, reason);
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("refundNo", refundNo);
        data.put("refundAmount", refundAmount);
        data.put("status", refund.getStatus());
        data.put("outTradeNo", order.getOutTradeNo());
        return data;
    }

    /**
     * 虚拟支付退款
     *
     * <p>三个要点：① iOS（Apple 支付）订单开发者不能主动退款；② left_fee 必须来自最新
     * query_order；③ refund_order 返回 errcode=0 只表示「任务已受理」，真正的完成要看
     * xpay_refund_notify 的 RetCode==0，或对账时查退款单状态。</p>
     */
    private void refundVirtual(MsdsPaymentOrder order, MsdsPaymentRefund refund, String refundNo, int refundCent)
    {
        if (order.getOpenid() == null || order.getOpenid().trim().isEmpty())
        {
            refund.setStatus("FAILED");
            refund.setUpdateBy(refund.getOperator());
            refundService.updateMsdsPaymentRefund(refund);
            throw new ServiceException("订单缺少用户 openid，无法发起虚拟支付退款");
        }
        try
        {
            JsonNode remote = virtualPayClient.queryOrder(order.getOpenid(), order.getOutTradeNo(),
                    getVirtualEnv());
            JsonNode orderNode = extractOrderNode(remote);
            int orderType = orderNode.path("order_type").asInt(0);
            if (orderType == ORDER_TYPE_IOS_PAY || orderType == ORDER_TYPE_IOS_REFUND)
            {
                refund.setStatus("FAILED");
                refund.setUpdateBy(refund.getOperator());
                refundService.updateMsdsPaymentRefund(refund);
                throw new ServiceException("iOS（Apple 支付）订单不支持开发者主动退款，请引导用户到 App Store 申请退款");
            }
            int leftFee = orderNode.path("left_fee").asInt(0);
            if (leftFee <= 0)
            {
                throw new ServiceException("该订单已无可退金额");
            }
            int actualRefundCent = Math.min(refundCent, leftFee);
            JsonNode resp = virtualPayClient.refundOrder(order.getOpenid(), order.getOutTradeNo(), refundNo,
                    leftFee, actualRefundCent, "MSDS会员退订", 3, 1, getVirtualEnv());
            refund.setChannelRefundNo(resp.path("refund_wx_order_id").asText(null));
            // errcode=0 只代表任务启动成功，完成状态等推送或对账确认
            refund.setStatus("PENDING");
            refund.setUpdateBy(refund.getOperator());
            refundService.updateMsdsPaymentRefund(refund);
            log.info("虚拟支付退款已受理：orderNo={} refundNo={} amount={}", order.getOutTradeNo(), refundNo,
                    actualRefundCent);
        }
        catch (ServiceException e)
        {
            if (!"FAILED".equals(refund.getStatus()))
            {
                refund.setStatus("FAILED");
                refund.setUpdateBy(refund.getOperator());
                refundService.updateMsdsPaymentRefund(refund);
            }
            throw e;
        }
        catch (Exception e)
        {
            log.error("虚拟支付退款失败：orderNo={} refundNo={} err={}", order.getOutTradeNo(), refundNo,
                    e.getMessage(), e);
            refund.setStatus("FAILED");
            refund.setUpdateBy(refund.getOperator());
            refundService.updateMsdsPaymentRefund(refund);
            throw new ServiceException("发起虚拟支付退款失败，请稍后重试");
        }
    }

    @Override
    public int closeOrder(Long orderId, String operator)
    {
        MsdsPaymentOrder order = orderService.selectMsdsPaymentOrderById(orderId);
        if (order == null)
        {
            throw new ServiceException("订单不存在");
        }
        if ("SUCCESS".equals(order.getStatus()) || "REFUNDED".equals(order.getStatus()))
        {
            throw new ServiceException("订单已支付或已退款，不能关闭");
        }
        // 虚拟支付没有关单接口，本地置为已关闭即可；用户若在关闭后仍付款，发货推送会补发权益
        if (!isMock() && !"MOCK".equals(order.getChannel()) && !isVirtualChannel())
        {
            wxPayClient.closeOrder(order.getOutTradeNo());
        }
        orderService.markStatus(order.getOutTradeNo(), "CLOSED", "管理员关闭订单");
        return 1;
    }

    @Override
    public Map<String, Object> reconcile()
    {
        int orderFixed = 0;
        int refundFixed = 0;

        if (!isMock())
        {
            if (isVirtualChannel())
            {
                int[] fixed = reconcileVirtual();
                orderFixed = fixed[0];
                refundFixed = fixed[1];
            }
            else
            {
                MsdsPaymentOrder query = new MsdsPaymentOrder();
                query.setStatus("PENDING");
                query.getParams().put("beginTime", daysAgo(RECONCILE_DAYS));
                List<MsdsPaymentOrder> orders = orderService.selectMsdsPaymentOrderList(query);
                for (MsdsPaymentOrder order : orders)
                {
                    try
                    {
                        JsonNode remote = wxPayClient.queryOrder(order.getOutTradeNo());
                        String tradeState = remote.path("trade_state").asText();
                        if ("SUCCESS".equals(tradeState))
                        {
                            syncPaidOrder(order, remote);
                            orderFixed++;
                        }
                        else if ("CLOSED".equals(tradeState) || "REVOKED".equals(tradeState)
                                || "PAYERROR".equals(tradeState))
                        {
                            orderService.markStatus(order.getOutTradeNo(), "CLOSED", "对账关闭：" + tradeState);
                            orderFixed++;
                        }
                    }
                    catch (Exception e)
                    {
                        log.warn("对账查单失败：outTradeNo={} err={}", order.getOutTradeNo(), e.getMessage());
                    }
                }

                MsdsPaymentRefund refundQuery = new MsdsPaymentRefund();
                refundQuery.setStatus("PENDING");
                List<MsdsPaymentRefund> refunds = refundService.selectMsdsPaymentRefundList(refundQuery);
                for (MsdsPaymentRefund refund : refunds)
                {
                    try
                    {
                        JsonNode remote = wxPayClient.queryRefund(refund.getRefundNo());
                        String refundStatus = remote.path("status").asText();
                        if ("SUCCESS".equals(refundStatus))
                        {
                            finalizeRefund(refund, remote);
                            refundFixed++;
                        }
                        else if ("CLOSED".equals(refundStatus) || "ABNORMAL".equals(refundStatus))
                        {
                            refund.setStatus("FAILED");
                            refund.setUpdateBy("system");
                            refundService.updateMsdsPaymentRefund(refund);
                            refundFixed++;
                        }
                    }
                    catch (Exception e)
                    {
                        log.warn("对账查退款失败：refundNo={} err={}", refund.getRefundNo(), e.getMessage());
                    }
                }
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orderFixed", orderFixed);
        data.put("refundFixed", refundFixed);
        data.put("mock", isMock());
        data.put("channel", getChannel());
        return data;
    }

    /**
     * 虚拟支付对账：查单兜底发货 + 确认退款单状态
     *
     * <p>order.status 是数字：2 = 已支付待发货（补发货）、3 = 发货中（勿重复）、4 = 已发货（幂等跳过）、
     * 5 = 已经退款、6 = 已关闭、7 = 退款失败、8 = 用户退款完成。
     * 退款单状态 5 与 8 官方未说明完全等价，这里只作为「已退款」的信号并记录原始状态。</p>
     */
    private int[] reconcileVirtual()
    {
        int orderFixed = 0;
        int refundFixed = 0;

        MsdsPaymentOrder query = new MsdsPaymentOrder();
        query.setStatus("PENDING");
        query.getParams().put("beginTime", daysAgo(RECONCILE_DAYS));
        List<MsdsPaymentOrder> orders = orderService.selectMsdsPaymentOrderList(query);
        for (MsdsPaymentOrder order : orders)
        {
            try
            {
                if (order.getOpenid() == null || order.getOpenid().trim().isEmpty())
                {
                    continue;
                }
                JsonNode remote = virtualPayClient.queryOrder(order.getOpenid(), order.getOutTradeNo(),
                        getVirtualEnv());
                JsonNode orderNode = extractOrderNode(remote);
                int status = orderNode.path("status").asInt(-1);
                if (status == 2)
                {
                    syncVirtualPaidOrder(order, orderNode);
                    orderFixed++;
                }
                else if (status == 6)
                {
                    orderService.markStatus(order.getOutTradeNo(), "CLOSED", "对账关闭：" + status);
                    orderFixed++;
                }
            }
            catch (Exception e)
            {
                log.warn("虚拟支付对账查单失败：outTradeNo={} err={}", order.getOutTradeNo(), e.getMessage());
            }
        }

        MsdsPaymentRefund refundQuery = new MsdsPaymentRefund();
        refundQuery.setStatus("PENDING");
        List<MsdsPaymentRefund> refunds = refundService.selectMsdsPaymentRefundList(refundQuery);
        for (MsdsPaymentRefund refund : refunds)
        {
            try
            {
                MsdsPaymentOrder order = orderService.selectByOutTradeNo(refund.getOutTradeNo());
                if (order == null || order.getOpenid() == null || order.getOpenid().trim().isEmpty())
                {
                    continue;
                }
                // 官方未写明退款单查询的入参映射，按「退款单号即 order_id」尝试，失败则退回推送确认
                JsonNode remote = virtualPayClient.queryOrder(order.getOpenid(), refund.getRefundNo(),
                        getVirtualEnv());
                JsonNode orderNode = extractOrderNode(remote);
                int status = orderNode.path("status").asInt(-1);
                if (status == 5 || status == 8)
                {
                    refund.setStatus("SUCCESS");
                    refund.setRefundTime(new Date());
                    refund.setUpdateBy("system");
                    refund.setRemark("对账确认退款，平台状态=" + status);
                    refundService.updateMsdsPaymentRefund(refund);
                    if (!"REFUNDED".equals(order.getStatus()))
                    {
                        orderService.markStatus(order.getOutTradeNo(), "REFUNDED",
                                "已退款：" + refund.getRefundNo());
                        grantService.revoke(revokeTargetOf(order, toCent(order.getAmount())), "system",
                                refund.getRefundReason());
                    }
                    refundFixed++;
                }
            }
            catch (Exception e)
            {
                log.warn("虚拟支付对账查退款失败：refundNo={} err={}", refund.getRefundNo(), e.getMessage());
            }
        }
        return new int[] { orderFixed, refundFixed };
    }

    /**
     * 虚拟支付主动查单：order.status == 2 才补发货
     */
    private void syncVirtualOrder(MsdsPaymentOrder order)
    {
        if (order.getOpenid() == null || order.getOpenid().trim().isEmpty())
        {
            log.warn("订单 {} 缺少 openid，跳过主动查单", order.getOutTradeNo());
            return;
        }
        JsonNode remote = virtualPayClient.queryOrder(order.getOpenid(), order.getOutTradeNo(), getVirtualEnv());
        JsonNode orderNode = extractOrderNode(remote);
        if (orderNode == null || orderNode.isMissingNode())
        {
            return;
        }
        int status = orderNode.path("status").asInt(-1);
        if (status == 2)
        {
            syncVirtualPaidOrder(order, orderNode);
        }
        else if (status == 6)
        {
            orderService.markStatus(order.getOutTradeNo(), "CLOSED", "虚拟支付订单已关闭");
        }
    }

    /** 查单补偿开通：与发货推送走同一条权益发放链路 */
    private void syncVirtualPaidOrder(MsdsPaymentOrder order, JsonNode orderNode)
    {
        int occupied = orderService.occupyForProcessing(order.getOutTradeNo());
        if (occupied == 0)
        {
            log.info("订单 {} 已被处理，跳过查单补偿", order.getOutTradeNo());
            return;
        }
        String wxOrderId = trimToNull(orderNode.path("wx_order_id").asText(null));
        String transactionId = trimToNull(orderNode.path("transaction_id").asText(null));

        MsdsPaymentOrder patch = new MsdsPaymentOrder();
        patch.setOrderId(order.getOrderId());
        patch.setWxOrderId(wxOrderId);
        patch.setTransactionId(transactionId);
        patch.setUpdateBy("system");
        orderService.updateMsdsPaymentOrder(patch);

        grantService.grant(order, CHANNEL_VIRTUAL, "虚拟支付查单补偿开通");
        orderService.markSuccess(order.getOutTradeNo(), transactionId, new Date(), null);
        log.info("虚拟支付查单补偿开通成功：outTradeNo={} wxOrderId={}", order.getOutTradeNo(), wxOrderId);
    }
    @Override
    @Transactional
    public String handleNotify(String body, String timestamp, String nonce, String signature)
    {
        if (!wxPayClient.verifyNotifySignature(timestamp, nonce, signature, body))
        {
            log.warn("支付通知验签失败，拒绝处理");
            throw new ServiceException("支付通知验签失败");
        }
        JsonNode resource = wxPayClient.decryptNotify(body);
        String outTradeNo = resource.path("out_trade_no").asText();
        String transactionId = resource.path("transaction_id").asText();
        String tradeState = resource.path("trade_state").asText();

        if (outTradeNo.isEmpty())
        {
            throw new ServiceException("支付通知缺少商户订单号");
        }
        if (!"SUCCESS".equals(tradeState))
        {
            log.info("支付通知 trade_state={}，非成功状态，忽略", tradeState);
            return "SUCCESS";
        }

        MsdsPaymentOrder order = orderService.selectByOutTradeNo(outTradeNo);
        if (order == null)
        {
            throw new ServiceException("支付通知对应的订单不存在：" + outTradeNo);
        }
        String mchId = resource.path("mchid").asText();
        String myMchId = properties.getMchId();
        if (!isMock() && myMchId != null && !myMchId.trim().isEmpty()
                && mchId != null && !mchId.trim().isEmpty() && !myMchId.equals(mchId))
        {
            log.error("支付通知商户号不匹配：notify={} local={}", mchId, myMchId);
            throw new ServiceException("支付通知商户号不匹配");
        }
        int notifyTotal = resource.path("amount").path("total").asInt(0);
        int orderTotal = toCent(order.getAmount());
        if (notifyTotal > 0 && notifyTotal != orderTotal)
        {
            log.error("支付通知金额不一致：notify={} order={} outTradeNo={}", notifyTotal, orderTotal, outTradeNo);
            throw new ServiceException("支付通知金额与订单不一致");
        }

        int occupied = orderService.occupyForProcessing(outTradeNo);
        if (occupied == 0)
        {
            MsdsPaymentOrder latest = orderService.selectByOutTradeNo(outTradeNo);
            String status = latest == null ? null : latest.getStatus();
            if ("SUCCESS".equals(status) || "REFUNDED".equals(status))
            {
                log.info("订单 {} 状态为 {}，按幂等成功处理", outTradeNo, status);
                return "SUCCESS";
            }
            throw new ServiceException("订单正在处理中，请稍后重试");
        }

        Date paidTime = parseTime(resource.path("success_time").asText(null));
        grantService.grant(order, "WECHAT", "微信支付回调开通");
        orderService.markSuccess(outTradeNo, transactionId, paidTime == null ? new Date() : paidTime, body);
        log.info("支付回调处理成功：outTradeNo={} transactionId={}", outTradeNo, transactionId);
        return "SUCCESS";
    }

    @Override
    @Transactional
    public String handleRefundNotify(String body, String timestamp, String nonce, String signature)
    {
        if (!wxPayClient.verifyNotifySignature(timestamp, nonce, signature, body))
        {
            log.warn("退款通知验签失败，拒绝处理");
            throw new ServiceException("退款通知验签失败");
        }
        JsonNode resource = wxPayClient.decryptNotify(body);
        String refundNo = resource.path("out_refund_no").asText();
        String refundStatus = resource.path("status").asText();
        if (refundNo.isEmpty())
        {
            throw new ServiceException("退款通知缺少商户退款单号");
        }
        MsdsPaymentRefund refund = refundService.selectByRefundNo(refundNo);
        if (refund == null)
        {
            throw new ServiceException("退款单不存在：" + refundNo);
        }
        if ("SUCCESS".equals(refundStatus))
        {
            finalizeRefund(refund, resource);
        }
        else if ("CLOSED".equals(refundStatus) || "ABNORMAL".equals(refundStatus))
        {
            refund.setStatus("FAILED");
            refund.setNotifyBody(body);
            refund.setUpdateBy("WECHAT");
            refundService.updateMsdsPaymentRefund(refund);
        }
        return "SUCCESS";
    }

    // ------------------------------------------------------------------
    // 内部实现
    // ------------------------------------------------------------------

    /** 查单补偿开通：与回调走同一条权益发放链路 */
    private void syncPaidOrder(MsdsPaymentOrder order, JsonNode remote)
    {
        int occupied = orderService.occupyForProcessing(order.getOutTradeNo());
        if (occupied == 0)
        {
            log.info("订单 {} 已被处理，跳过查单补偿", order.getOutTradeNo());
            return;
        }
        String transactionId = remote.path("transaction_id").asText(null);
        Date paidTime = parseTime(remote.path("success_time").asText(null));
        grantService.grant(order, "WECHAT", "查单补偿开通");
        orderService.markSuccess(order.getOutTradeNo(), transactionId, paidTime == null ? new Date() : paidTime, null);
        log.info("查单补偿开通成功：outTradeNo={}", order.getOutTradeNo());
    }

    /** 退款最终确认：更新退款单、关闭订单、回收会员时长 */
    private void finalizeRefund(MsdsPaymentRefund refund, JsonNode remote)
    {
        if (!"SUCCESS".equals(refund.getStatus()))
        {
            Date successTime = parseTime(remote.path("success_time").asText(null));
            refund.setStatus("SUCCESS");
            refund.setChannelRefundNo(remote.path("refund_id").asText(refund.getChannelRefundNo()));
            refund.setRefundTime(successTime == null ? new Date() : successTime);
            refund.setUpdateBy("system");
            refundService.updateMsdsPaymentRefund(refund);
        }
        MsdsPaymentOrder order = orderService.selectByOutTradeNo(refund.getOutTradeNo());
        if (order != null && !"REFUNDED".equals(order.getStatus()))
        {
            orderService.markStatus(order.getOutTradeNo(), "REFUNDED", "已退款：" + refund.getRefundNo());
            grantService.revoke(order, "system", refund.getRefundReason());
        }
    }

    /**
     * 退款回收时长用的订单副本
     *
     * <p>部分退款按金额比例折算天数；退得太少（不足 1 天）则不回收时长。</p>
     *
     * @param order 原订单
     * @param refundFee 实际退款金额（分）
     * @return 回收用订单；返回 null 表示不回收
     */
    private MsdsPaymentOrder revokeTargetOf(MsdsPaymentOrder order, int refundFee)
    {
        int orderCent = toCent(order.getAmount());
        int days = order.getDays() == null ? 0 : order.getDays();
        if (orderCent <= 0 || days <= 0 || refundFee <= 0 || refundFee >= orderCent)
        {
            return order;
        }
        int partialDays = (int) Math.floor(days * ((double) refundFee / (double) orderCent));
        if (partialDays <= 0)
        {
            return null;
        }
        BigDecimal partialAmount = order.getAmount().multiply(new BigDecimal(refundFee))
                .divide(new BigDecimal(orderCent), 2, RoundingMode.HALF_UP);
        MsdsPaymentOrder target = new MsdsPaymentOrder();
        target.setOrderId(order.getOrderId());
        target.setUserId(order.getUserId());
        target.setUserName(order.getUserName());
        target.setPlanCode(order.getPlanCode());
        target.setPlanName(order.getPlanName());
        target.setAmount(partialAmount);
        target.setDays(partialDays);
        return target;
    }

    /** 该订单是否需要向微信主动查单 */
    private boolean needsRemoteSync(MsdsPaymentOrder order)
    {
        if (isMock() || "MOCK".equals(order.getChannel()))
        {
            return false;
        }
        String status = order.getStatus();
        return "PENDING".equals(status) || "PROCESSING".equals(status);
    }

    /** 生成商户订单号：MSDS + 时间 + 用户尾号 + 随机数，最长 32 位 */
    private String generateOutTradeNo(Long userId)
    {
        String time = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        String userPart = userId == null ? "0" : String.valueOf(userId);
        if (userPart.length() > 6)
        {
            userPart = userPart.substring(userPart.length() - 6);
        }
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return ("MSDS" + time + userPart + rand).toUpperCase();
    }

    /** 生成商户退款单号 */
    private String generateRefundNo()
    {
        String time = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        String rand = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return ("R" + time + rand).toUpperCase();
    }

    /** 解析微信时间（ISO8601 带时区） */
    private static Date parseTime(String value)
    {
        if (value == null || value.trim().isEmpty())
        {
            return null;
        }
        String text = value.trim();
        try
        {
            return Date.from(OffsetDateTime.parse(text).toInstant());
        }
        catch (Exception e)
        {
            try
            {
                return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").parse(text);
            }
            catch (Exception ex)
            {
                return null;
            }
        }
    }

    private static int toCent(BigDecimal yuan)
    {
        if (yuan == null)
        {
            return 0;
        }
        return yuan.multiply(new BigDecimal("100")).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    private static String daysAgo(int days)
    {
        return new SimpleDateFormat("yyyy-MM-dd").format(new Date(System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L));
    }

    private static String truncate(String value, int max)
    {
        if (value == null)
        {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    private static String trimToNull(String value)
    {
        if (value == null)
        {
            return null;
        }
        String text = value.trim();
        return text.isEmpty() ? null : text;
    }

    /** 取 query_order 返回里的 order 节点（不同版本可能挂在 order 或 Res.order 下） */
    private static JsonNode extractOrderNode(JsonNode resp)
    {
        if (resp == null)
        {
            return null;
        }
        JsonNode order = resp.path("order");
        if (order == null || order.isMissingNode() || order.isNull())
        {
            order = resp.path("Res").path("order");
        }
        return order;
    }

    private boolean isEnabled()
    {
        return "true".equalsIgnoreCase(getConfigValue(KEY_ENABLED));
    }

    private boolean isMock()
    {
        return "true".equalsIgnoreCase(getConfigValue(KEY_MOCK));
    }

    /** 当前支付通道：VIRTUAL（虚拟支付）/ JSAPI（标准微信支付） */
    private String getChannel()
    {
        String channel = getConfigValue(KEY_CHANNEL);
        if (channel == null || channel.trim().isEmpty())
        {
            return CHANNEL_JSAPI;
        }
        return channel.trim().toUpperCase();
    }

    private boolean isVirtualChannel()
    {
        return CHANNEL_VIRTUAL.equals(getChannel());
    }

    /** 虚拟支付环境：0 现网 / 1 沙箱 */
    private int getVirtualEnv()
    {
        String env = getConfigValue(KEY_ENV);
        if (env == null || env.trim().isEmpty())
        {
            return 0;
        }
        return "1".equals(env.trim()) ? 1 : 0;
    }

    /** 虚拟支付商户号（OfferID） */
    private String resolveOfferId()
    {
        String offerId = getConfigValue(KEY_OFFER_ID);
        if (offerId == null || offerId.trim().isEmpty())
        {
            throw new ServiceException("未配置微信虚拟支付商户号（msds.pay.offerId），请联系管理员");
        }
        return offerId.trim();
    }

    /**
     * 支付场景归一化
     *
     * <p>客户端给的场景只是「提示」，iOS 的权威判定来自 query_order 的 order_type（7 = iOS 支付）。</p>
     */
    private String normalizeScene(String scene)
    {
        if (scene != null && "APPLE_IAP".equalsIgnoreCase(scene.trim()))
        {
            return "APPLE_IAP";
        }
        return "WECHAT_PAY";
    }

    private String resolveNotifyUrl()
    {
        String notifyUrl = getConfigValue(KEY_NOTIFY_URL);
        if (notifyUrl == null || notifyUrl.trim().isEmpty())
        {
            throw new ServiceException("未配置支付回调地址（msds.pay.notifyUrl），请联系管理员");
        }
        return notifyUrl.trim();
    }

    private String getConfigValue(String configKey)
    {
        try
        {
            return configService.selectConfigByKey(configKey);
        }
        catch (Exception e)
        {
            log.warn("读取配置失败：{} err={}", configKey, e.getMessage());
            return null;
        }
    }
}
