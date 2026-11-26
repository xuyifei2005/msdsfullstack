package com.ruoyi.system.pay;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;

/**
 * 微信小程序虚拟支付客户端（个人主体可用）
 *
 * <p>与标准微信支付（{@link MsdsWxPayClient}）是<b>两套独立链路</b>：</p>
 * <ul>
 *   <li>虚拟支付走 MP 后台「虚拟支付」通道，商品必须是「道具」或「代币」，不能是任意金额</li>
 *   <li>签名不是 RSA，而是 <b>HMAC-SHA256</b>：
 *       <pre>paySig   = hex(hmac_sha256(appKey, uri + '&' + postBody))
 *signature = hex(hmac_sha256(sessionKey, postBody))</pre></li>
 *   <li>出站 uri：C 端下单固定 requestVirtualPayment；B 端服务接口用实际路径（如 /xpay/query_order）</li>
 *   <li>入站验签（发货推送）走小程序「消息推送」协议，与这里的 pay_sig 无关</li>
 * </ul>
 *
 * <p>密钥红线：AppKey / 沙箱 AppKey 只从环境变量来，禁止入库。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@Component
public class MsdsWxVirtualPayClient
{
    private static final Logger log = LoggerFactory.getLogger(MsdsWxVirtualPayClient.class);

    /** 微信接口调用凭证地址 */
    private static final String TOKEN_URL =
            "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid=%s&secret=%s";

    /** 虚拟支付服务端接口根地址 */
    private static final String XPAY_BASE = "https://api.weixin.qq.com";

    /** access_token 缓存键前缀 */
    private static final String TOKEN_CACHE_KEY = "msds:wx:access_token:";

    /** 道具直购模式 */
    public static final String MODE_GOODS = "short_series_goods";

    @Autowired
    private MsdsPayProperties properties;

    @Autowired
    private RedisCache redisCache;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 获取接口调用凭证（带缓存）
     *
     * @return access_token
     */
    public String getAccessToken()
    {
        String cached = redisCache.getCacheObject(TOKEN_CACHE_KEY + properties.getAppId());
        if (cached != null && !cached.trim().isEmpty())
        {
            return cached;
        }
        if (properties.getAppId() == null || properties.getAppSecret() == null
                || properties.getAppSecret().trim().isEmpty())
        {
            throw new ServiceException("未配置小程序 AppSecret，无法调用微信虚拟支付接口");
        }
        String url = String.format(TOKEN_URL, properties.getAppId(), properties.getAppSecret());
        String body = httpGet(url);
        try
        {
            JsonNode node = objectMapper.readTree(body);
            int errcode = node.path("errcode").asInt(0);
            if (errcode != 0)
            {
                throw new ServiceException("获取微信接口凭证失败：" + node.path("errmsg").asText());
            }
            String token = node.path("access_token").asText();
            int expiresIn = node.path("expires_in").asInt(7200);
            if (token.isEmpty())
            {
                throw new ServiceException("获取微信接口凭证失败：未返回 access_token");
            }
            redisCache.setCacheObject(TOKEN_CACHE_KEY + properties.getAppId(), token,
                    Math.max(60, expiresIn - 300), TimeUnit.SECONDS);
            return token;
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("解析 access_token 响应失败：{}", e.getMessage(), e);
            throw new ServiceException("获取微信接口凭证失败");
        }
    }

    /**
     * 支付签名（出站）
     *
     * @param uri      C 端固定 requestVirtualPayment；B 端为实际接口路径
     * @param postBody 实际发出的原始请求体字符串
     * @param appKey   对应环境的 AppKey
     * @return 十六进制小写签名
     */
    public String calcPaySig(String uri, String postBody, String appKey)
    {
        return hmacSha256Hex(appKey, uri + "&" + postBody);
    }

    /**
     * 用户态签名（用 session_key 对 signData 签名）
     *
     * @param postBody  signData 字符串
     * @param sessionKey 用户 session_key
     */
    public String calcUserSignature(String postBody, String sessionKey)
    {
        return hmacSha256Hex(sessionKey, postBody);
    }

    /**
     * 构造小程序 wx.requestVirtualPayment 所需的 payData
     *
     * @param offerId    虚拟支付商户号
     * @param productId  道具 ID
     * @param goodsPrice 道具单价（分）
     * @param outTradeNo 业务订单号（8-32 位，不能以下划线开头）
     * @param attach     透传数据（发货时原样返回）
     * @param sessionKey 用户 session_key
     * @param env        0 现网 / 1 沙箱
     */
    public Map<String, Object> buildPayData(String offerId, String productId, int goodsPrice,
            String outTradeNo, String attach, String sessionKey, int env)
    {
        Map<String, Object> sign = new LinkedHashMap<>();
        sign.put("offerId", offerId);
        sign.put("buyQuantity", 1);
        sign.put("env", env);
        sign.put("currencyType", "CNY");
        sign.put("productId", productId);
        sign.put("goodsPrice", goodsPrice);
        sign.put("outTradeNo", outTradeNo);
        sign.put("attach", attach);

        String signData = writeJson(sign);
        String appKey = properties.getAppKey(env);
        if (appKey == null || appKey.trim().isEmpty())
        {
            throw new ServiceException("未配置微信虚拟支付 AppKey（env=" + env + "），请联系管理员");
        }

        Map<String, Object> payData = new LinkedHashMap<>();
        payData.put("signData", signData);
        payData.put("mode", MODE_GOODS);
        payData.put("paySig", calcPaySig("requestVirtualPayment", signData, appKey));
        payData.put("signature", calcUserSignature(signData, sessionKey));
        return payData;
    }

    /**
     * 查单（推送丢失时兜底发货）
     *
     * @param openid     用户 openid
     * @param outTradeNo 业务订单号
     * @param env        0 现网 / 1 沙箱
     */
    public JsonNode queryOrder(String openid, String outTradeNo, int env)
    {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("openid", openid);
        body.put("env", env);
        body.put("order_id", outTradeNo);
        return postXpay("/xpay/query_order", body, env);
    }

    /**
     * 启动退款任务（注意：只是受理成功，需再用 query_order 查退款单状态）
     *
     * @param openid        下单时的用户 openid
     * @param outTradeNo    业务订单号
     * @param refundOrderId 本次退款单号（[8,32]，仅字母数字 _ -）
     * @param leftFee       当前剩余可退金额（分），必须来自最新 query_order
     * @param refundFee     本次退款金额（分），(0, leftFee]
     * @param bizMeta       商家自定义数据
     * @param refundReason  0 暂无描述 1 产品问题 2 售后问题 3 用户主动退款 4 价格问题 5 其他
     * @param reqFrom       1 人工客服 2 用户自己发起 3 其他
     * @param env           0 现网 / 1 沙箱
     */
    public JsonNode refundOrder(String openid, String outTradeNo, String refundOrderId,
            int leftFee, int refundFee, String bizMeta, int refundReason, int reqFrom, int env)
    {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("openid", openid);
        body.put("order_id", outTradeNo);
        body.put("refund_order_id", refundOrderId);
        body.put("left_fee", leftFee);
        body.put("refund_fee", refundFee);
        body.put("biz_meta", bizMeta == null ? "" : bizMeta);
        body.put("refund_reason", String.valueOf(refundReason));
        body.put("req_from", String.valueOf(reqFrom));
        body.put("env", env);
        return postXpay("/xpay/refund_order", body, env);
    }

    /** 调用一个 /xpay/* 接口 */
    private JsonNode postXpay(String uri, Map<String, Object> body, int env)
    {
        String postBody = writeJson(body);
        String appKey = properties.getAppKey(env);
        if (appKey == null || appKey.trim().isEmpty())
        {
            throw new ServiceException("未配置微信虚拟支付 AppKey（env=" + env + "），请联系管理员");
        }
        String paySig = calcPaySig(uri, postBody, appKey);
        String url = XPAY_BASE + uri + "?access_token=" + getAccessToken() + "&pay_sig=" + paySig;

        String resp = httpPost(url, postBody);
        try
        {
            JsonNode node = objectMapper.readTree(resp);
            int errcode = node.path("errcode").asInt(0);
            if (errcode != 0)
            {
                log.error("微信虚拟支付接口失败：uri={} errcode={} errmsg={}", uri, errcode, node.path("errmsg").asText());
                throw new ServiceException("微信虚拟支付接口失败(" + errcode + ")：" + node.path("errmsg").asText());
            }
            return node;
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("解析微信虚拟支付应答失败：uri={} err={}", uri, e.getMessage(), e);
            throw new ServiceException("解析微信虚拟支付应答失败");
        }
    }

    /** HMAC-SHA256，输出十六进制小写 */
    private String hmacSha256Hex(String key, String message)
    {
        try
        {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] bytes = mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes)
            {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        }
        catch (Exception e)
        {
            throw new ServiceException("微信虚拟支付签名失败");
        }
    }

    private String writeJson(Object value)
    {
        try
        {
            return objectMapper.writeValueAsString(value);
        }
        catch (Exception e)
        {
            throw new ServiceException("构造微信虚拟支付请求报文失败");
        }
    }

    private String httpGet(String url)
    {
        try
        {
            java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(url))
                    .header("Accept", "application/json")
                    .timeout(java.time.Duration.ofSeconds(15))
                    .GET()
                    .build();
            java.net.http.HttpResponse<String> response = newHttpClient().send(request,
                    java.net.http.HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return response.body();
        }
        catch (Exception e)
        {
            log.error("调用微信接口失败：url={} err={}", url, e.getMessage(), e);
            throw new ServiceException("调用微信接口失败，请稍后重试");
        }
    }

    private String httpPost(String url, String body)
    {
        try
        {
            java.net.http.HttpRequest request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create(url))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(java.time.Duration.ofSeconds(20))
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            java.net.http.HttpResponse<String> response = newHttpClient().send(request,
                    java.net.http.HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return response.body();
        }
        catch (Exception e)
        {
            log.error("调用微信虚拟支付接口失败：url={} err={}", url, e.getMessage(), e);
            throw new ServiceException("调用微信虚拟支付接口失败，请稍后重试");
        }
    }

    private java.net.http.HttpClient newHttpClient()
    {
        return java.net.http.HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(15))
                .build();
    }
}
