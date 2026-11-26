package com.ruoyi.system.service;

import java.math.BigDecimal;
import java.util.Map;

/**
 * MSDS 会员自助续费支付 Service 接口
 *
 * <p>金额一律服务端按套餐表取值，只接受 planCode，不接受前端传入金额。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
public interface IMsdsPaymentService
{
    /** 支付配置（开关 / 模拟模式 / 回调地址 / iOS 提示文案） */
    public Map<String, Object> buildPayConfig();

    /**
     * 下单
     *
     * @param userId 下单用户
     * @param userName 用户名
     * @param planCode 套餐代码（价格由服务端查表）
     * @param wxCode wx.login() 临时凭证
     * @param scene 支付场景提示（WECHAT_PAY / APPLE_IAP），仅作辅助标记，
     *              iOS 的权威判定来自 query_order 的 order_type
     * @return 订单号与支付调起参数
     */
    public Map<String, Object> prepay(Long userId, String userName, String planCode, String wxCode, String scene);

    /**
     * 校验小程序「消息推送」保存 URL 时的 GET 请求
     *
     * @param signature query 参数 signature
     * @param timestamp query 参数 timestamp
     * @param nonce query 参数 nonce
     * @param echostr query 参数 echostr，验签通过后原样返回
     * @return echostr
     */
    public String verifyPushUrl(String signature, String timestamp, String nonce, String echostr);

    /**
     * 处理微信支付结果通知
     *
     * @return 微信要求的应答体
     */
    public String handleNotify(String body, String timestamp, String nonce, String signature);

    /**
     * 接收微信虚拟支付的消息推送（发货 / 退款 / iOS 退款问询）
     *
     * <p>入站协议是小程序「消息推送」（Token 验签 + XML 明文），与标准微信支付的
     * APIv3 加密回调完全是两套东西。</p>
     *
     * @param body 推送报文（XML）
     * @param query URL 查询参数（signature / timestamp / nonce / echostr）
     * @return 应答体（XML）
     */
    public String handleDeliverNotify(String body, Map<String, String> query);

    /**
     * 处理微信退款结果通知
     *
     * @return 微信要求的应答体
     */
    public String handleRefundNotify(String body, String timestamp, String nonce, String signature);

    /**
     * 查单（前端轮询使用，必要时向微信主动查单补偿）
     *
     * @param userId 当前用户，为空表示不做归属校验
     * @param outTradeNo 商户订单号
     */
    public Map<String, Object> queryOrderStatus(Long userId, String outTradeNo);

    /**
     * 退款
     *
     * @param orderId 订单主键
     * @param amount 退款金额，为空表示全额
     * @param reason 退款原因
     * @param operator 操作人
     */
    public Map<String, Object> refund(Long orderId, BigDecimal amount, String reason, String operator);

    /**
     * 关闭未支付订单
     *
     * @param orderId 订单主键
     * @param operator 操作人
     * @return 受影响行数
     */
    public int closeOrder(Long orderId, String operator);

    /**
     * 对账：向微信查单/查退款，同步本地订单状态
     */
    public Map<String, Object> reconcile();
}
