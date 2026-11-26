package com.ruoyi.system.pay;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.exception.ServiceException;

/**
 * 微信支付 APIv3 客户端
 *
 * <p>实现要点：</p>
 * <ul>
 *   <li>请求签名：WECHATPAY2-SHA256-RSA2048，签名串 = method\nurl\ntimestamp\nnonce\nbody\n</li>
 *   <li>应答验签：Wechatpay-Timestamp / Wechatpay-Nonce / Wechatpay-Signature</li>
 *   <li>支付通知：AES-256-GCM 解密（APIv3 密钥），非对称验签防篡改</li>
 *   <li>JSAPI 调起签名：appId\ntimeStamp\nnonceStr\nprepay_id=xxx\n</li>
 * </ul>
 *
 * <p>密钥全部来自环境变量挂载的 PEM 文件与 APIv3 密钥，不落库、不进 sys_config。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@Component
public class MsdsWxPayClient
{
    private static final Logger log = LoggerFactory.getLogger(MsdsWxPayClient.class);

    /** 微信支付 API 根地址 */
    private static final String PAY_BASE_URL = "https://api.mch.weixin.qq.com";

    /** 通知时间戳允许的最大偏差（秒），超过即视为过期通知 */
    private static final long NOTIFY_TIMESTAMP_TOLERANCE = 300L;

    @Autowired
    private MsdsPayProperties properties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(java.time.Duration.ofSeconds(15))
            .build();

    private volatile PrivateKey merchantPrivateKey;

    private volatile PublicKey platformPublicKey;

    // ------------------------------------------------------------------
    // 对外能力
    // ------------------------------------------------------------------

    /**
     * JSAPI 预下单
     *
     * @param outTradeNo 商户订单号
     * @param description 商品描述
     * @param amountYuan 金额（元），服务端按套餐表取值
     * @param openid 用户 openid
     * @param notifyUrl 异步通知地址
     * @return prepay_id
     */
    public String jsapiPrepay(String outTradeNo, String description, BigDecimal amountYuan, String openid, String notifyUrl)
    {
        assertMerchantReady();

        Map<String, Object> amount = new LinkedHashMap<>();
        amount.put("total", toCent(amountYuan));
        amount.put("currency", "CNY");

        Map<String, Object> payer = new LinkedHashMap<>();
        payer.put("openid", openid);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("appid", properties.getAppId());
        body.put("mchid", properties.getMchId());
        body.put("description", truncate(description, 100));
        body.put("out_trade_no", outTradeNo);
        body.put("notify_url", notifyUrl);
        body.put("amount", amount);
        body.put("payer", payer);

        JsonNode node = parse(request("POST", "/v3/pay/transactions/jsapi", writeJson(body)));
        String prepayId = node.path("prepay_id").asText();
        if (prepayId.isEmpty())
        {
            throw new ServiceException("微信支付下单失败：未返回 prepay_id");
        }
        return prepayId;
    }

    /**
     * 生成小程序 wx.requestPayment 所需的调起参数
     *
     * @param prepayId 预支付会话标识
     * @return timeStamp / nonceStr / package / signType / paySign
     */
    public Map<String, String> jsapiSign(String prepayId)
    {
        assertMerchantReady();

        String timeStamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonceStr = randomStr(32);
        String packageStr = "prepay_id=" + prepayId;
        String message = properties.getAppId() + "\n" + timeStamp + "\n" + nonceStr + "\n" + packageStr + "\n";

        Map<String, String> params = new LinkedHashMap<>();
        params.put("timeStamp", timeStamp);
        params.put("nonceStr", nonceStr);
        params.put("package", packageStr);
        params.put("signType", "RSA");
        params.put("paySign", sign(message));
        return params;
    }

    /**
     * 主动查单
     *
     * @param outTradeNo 商户订单号
     * @return 微信订单 JSON（trade_state / transaction_id / amount）
     */
    public JsonNode queryOrder(String outTradeNo)
    {
        assertMerchantReady();
        String path = "/v3/pay/transactions/out-trade-no/" + urlEncode(outTradeNo)
                + "?mchid=" + urlEncode(properties.getMchId());
        return parse(request("GET", path, ""));
    }

    /**
     * 关闭订单（未支付超时）
     *
     * @param outTradeNo 商户订单号
     */
    public void closeOrder(String outTradeNo)
    {
        assertMerchantReady();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mchid", properties.getMchId());
        request("POST", "/v3/pay/transactions/out-trade-no/" + urlEncode(outTradeNo) + "/close", writeJson(body));
    }

    /**
     * 发起退款
     *
     * @param outTradeNo 原商户订单号
     * @param transactionId 微信支付订单号，可为空
     * @param refundNo 商户退款单号
     * @param refundCent 退款金额（分）
     * @param totalCent 订单总金额（分）
     * @param reason 退款原因
     * @return 微信退款 JSON
     */
    public JsonNode refund(String outTradeNo, String transactionId, String refundNo, int refundCent, int totalCent, String reason)
    {
        assertMerchantReady();

        Map<String, Object> amount = new LinkedHashMap<>();
        amount.put("refund", refundCent);
        amount.put("total", totalCent);
        amount.put("currency", "CNY");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("out_trade_no", outTradeNo);
        if (transactionId != null && !transactionId.trim().isEmpty())
        {
            body.put("transaction_id", transactionId);
        }
        body.put("out_refund_no", refundNo);
        body.put("reason", truncate(reason == null ? "用户申请退款" : reason, 80));
        body.put("amount", amount);

        return parse(request("POST", "/v3/refund/domestic/refunds", writeJson(body)));
    }

    /**
     * 查询退款状态
     *
     * @param outRefundNo 商户退款单号
     * @return 微信退款 JSON（status / refund_id / success_time）
     */
    public JsonNode queryRefund(String outRefundNo)
    {
        assertMerchantReady();
        String path = "/v3/refund/domestic/refunds/" + urlEncode(outRefundNo);
        return parse(request("GET", path, ""));
    }

    /**
     * 校验支付通知签名
     *
     * @param timestamp Wechatpay-Timestamp
     * @param nonce Wechatpay-Nonce
     * @param signature Wechatpay-Signature
     * @param body 原始报文
     * @return 验签是否通过
     */
    public boolean verifyNotifySignature(String timestamp, String nonce, String signature, String body)
    {
        if (timestamp == null || nonce == null || signature == null || body == null)
        {
            log.warn("支付通知缺少验签头，无法验签");
            return false;
        }
        try
        {
            long ts = Long.parseLong(timestamp.trim());
            if (Math.abs(System.currentTimeMillis() / 1000 - ts) > NOTIFY_TIMESTAMP_TOLERANCE)
            {
                log.warn("支付通知时间戳过期：{}", timestamp);
                return false;
            }
        }
        catch (NumberFormatException e)
        {
            log.warn("支付通知时间戳格式非法：{}", timestamp);
            return false;
        }
        String message = timestamp + "\n" + nonce + "\n" + body + "\n";
        return verify(message, signature);
    }

    /**
     * 解密支付通知（APIv3 密钥 AES-256-GCM）
     *
     * @param body 原始报文
     * @return resource 明文 JSON
     */
    public JsonNode decryptNotify(String body)
    {
        JsonNode root = parse(body);
        JsonNode resource = root.path("resource");
        String ciphertext = resource.path("ciphertext").asText();
        String nonce = resource.path("nonce").asText();
        String associatedData = resource.path("associated_data").asText("");

        if (ciphertext.isEmpty() || nonce.isEmpty())
        {
            throw new ServiceException("支付通知报文缺少 resource 字段");
        }
        if (properties.getApiV3Key() == null || properties.getApiV3Key().length() != 32)
        {
            throw new ServiceException("APIv3 密钥未正确配置，无法解密支付通知");
        }
        try
        {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,
                    new SecretKeySpec(properties.getApiV3Key().getBytes(StandardCharsets.UTF_8), "AES"),
                    new GCMParameterSpec(128, nonce.getBytes(StandardCharsets.UTF_8)));
            if (!associatedData.isEmpty())
            {
                cipher.updateAAD(associatedData.getBytes(StandardCharsets.UTF_8));
            }
            byte[] plain = cipher.doFinal(Base64.getDecoder().decode(ciphertext));
            return objectMapper.readTree(new String(plain, StandardCharsets.UTF_8));
        }
        catch (Exception e)
        {
            log.error("支付通知解密失败：{}", e.getMessage(), e);
            throw new ServiceException("支付通知解密失败");
        }
    }

    // ------------------------------------------------------------------
    // 内部实现
    // ------------------------------------------------------------------

    /** 发起一次 APIv3 请求并返回应答体 */
    private String request(String method, String path, String body)
    {
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonceStr = randomStr(32);
        String content = body == null ? "" : body;
        String message = method + "\n" + path + "\n" + timestamp + "\n" + nonceStr + "\n" + content + "\n";

        String authorization = "WECHATPAY2-SHA256-RSA2048 "
                + "mchid=\"" + properties.getMchId() + "\","
                + "nonce_str=\"" + nonceStr + "\","
                + "signature=\"" + sign(message) + "\","
                + "timestamp=\"" + timestamp + "\","
                + "serial_no=\"" + properties.getMchCertSerialNo() + "\"";

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(PAY_BASE_URL + path))
                .header("Authorization", authorization)
                .header("Accept", "application/json")
                .header("User-Agent", "MSDS-Pay/1.0");
        if (!content.isEmpty())
        {
            builder.header("Content-Type", "application/json");
        }

        try
        {
            if ("GET".equals(method))
            {
                builder.GET();
            }
            else
            {
                builder.method(method, HttpRequest.BodyPublishers.ofString(content, StandardCharsets.UTF_8));
            }
            HttpResponse<String> response = httpClient.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String respBody = response.body();
            if (response.statusCode() >= 200 && response.statusCode() < 300)
            {
                verifyResponseSignature(response, respBody);
                return respBody;
            }
            log.error("微信支付请求失败：method={} path={} status={} body={}", method, path, response.statusCode(), respBody);
            throw new ServiceException("微信支付请求失败(" + response.statusCode() + ")：" + respBody);
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("微信支付请求异常：method={} path={} err={}", method, path, e.getMessage(), e);
            throw new ServiceException("微信支付请求异常，请稍后重试");
        }
    }

    /** 校验应答签名 */
    private void verifyResponseSignature(HttpResponse<String> response, String respBody)
    {
        String timestamp = response.headers().firstValue("Wechatpay-Timestamp").orElse(null);
        String nonce = response.headers().firstValue("Wechatpay-Nonce").orElse(null);
        String signature = response.headers().firstValue("Wechatpay-Signature").orElse(null);
        if (timestamp == null || nonce == null || signature == null)
        {
            throw new ServiceException("微信支付应答缺少验签信息");
        }
        String message = timestamp + "\n" + nonce + "\n" + respBody + "\n";
        if (!verify(message, signature))
        {
            throw new ServiceException("微信支付应答验签失败");
        }
    }

    /** 商户私钥签名 */
    private String sign(String message)
    {
        try
        {
            Signature rsa = Signature.getInstance("SHA256withRSA");
            rsa.initSign(loadMerchantPrivateKey());
            rsa.update(message.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(rsa.sign());
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("商户签名失败：{}", e.getMessage(), e);
            throw new ServiceException("商户签名失败");
        }
    }

    /** 平台公钥验签 */
    private boolean verify(String message, String signature)
    {
        try
        {
            Signature rsa = Signature.getInstance("SHA256withRSA");
            rsa.initVerify(loadPlatformPublicKey());
            rsa.update(message.getBytes(StandardCharsets.UTF_8));
            return rsa.verify(Base64.getDecoder().decode(signature));
        }
        catch (Exception e)
        {
            log.error("验签异常：{}", e.getMessage(), e);
            return false;
        }
    }

    private PrivateKey loadMerchantPrivateKey()
    {
        if (merchantPrivateKey == null)
        {
            synchronized (this)
            {
                if (merchantPrivateKey == null)
                {
                    String pem = readPem(properties.getMchPrivateKeyPath());
                    try
                    {
                        KeyFactory factory = KeyFactory.getInstance("RSA");
                        merchantPrivateKey = factory.generatePrivate(
                                new PKCS8EncodedKeySpec(Base64.getDecoder().decode(stripPem(pem))));
                    }
                    catch (Exception e)
                    {
                        log.error("加载商户私钥失败：{}", e.getMessage(), e);
                        throw new ServiceException("商户私钥加载失败，请检查 msds.pay.mch-private-key-path");
                    }
                }
            }
        }
        return merchantPrivateKey;
    }

    private PublicKey loadPlatformPublicKey()
    {
        if (platformPublicKey == null)
        {
            synchronized (this)
            {
                if (platformPublicKey == null)
                {
                    String pem = readPem(properties.getPlatformPublicKeyPath());
                    try
                    {
                        byte[] der = Base64.getDecoder().decode(stripPem(pem));
                        if (pem.contains("BEGIN CERTIFICATE"))
                        {
                            CertificateFactory factory = CertificateFactory.getInstance("X.509");
                            X509Certificate cert = (X509Certificate) factory.generateCertificate(new ByteArrayInputStream(der));
                            platformPublicKey = cert.getPublicKey();
                        }
                        else
                        {
                            KeyFactory factory = KeyFactory.getInstance("RSA");
                            platformPublicKey = factory.generatePublic(new X509EncodedKeySpec(der));
                        }
                    }
                    catch (Exception e)
                    {
                        log.error("加载微信支付验签公钥失败：{}", e.getMessage(), e);
                        throw new ServiceException("微信支付验签公钥加载失败，请检查 msds.pay.platform-public-key-path");
                    }
                }
            }
        }
        return platformPublicKey;
    }

    private String readPem(String filePath)
    {
        if (filePath == null || filePath.trim().isEmpty())
        {
            throw new ServiceException("未配置密钥文件路径");
        }
        try
        {
            Path path = Paths.get(filePath.trim());
            if (!Files.exists(path))
            {
                throw new ServiceException("密钥文件不存在：" + filePath);
            }
            return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("读取密钥文件失败：{} err={}", filePath, e.getMessage(), e);
            throw new ServiceException("读取密钥文件失败：" + filePath);
        }
    }

    /**
     * 去掉 PEM 头尾与所有空白，只留 Base64 正文
     *
     * <p>注意：Java 15+ 的 "\s" 是「空格字符」字面量（JEP 378），不是正则的空白类，
     * 用它清不掉换行，会导致 Base64 解码报 Illegal base64 character a（0x0A）。
     * 这里改用「只保留 Base64 字符集」的白名单方式，跨换行格式都安全。</p>
     */
    private static String stripPem(String pem)
    {
        String body = pem.replaceAll("-----BEGIN [^-]+-----", "")
                .replaceAll("-----END [^-]+-----", "");
        return body.replaceAll("[^A-Za-z0-9+/=]", "");
    }

    private void assertMerchantReady()
    {
        if (!properties.isMerchantReady())
        {
            throw new ServiceException("微信支付商户配置不完整（appId / mchId / APIv3密钥 / 证书序列号 / 私钥路径），请联系管理员");
        }
        if (!properties.isPlatformKeyReady())
        {
            throw new ServiceException("未配置微信支付验签公钥（msds.pay.platform-public-key-path），请联系管理员");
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
            throw new ServiceException("构造微信支付请求报文失败");
        }
    }

    private JsonNode parse(String json)
    {
        try
        {
            return objectMapper.readTree(json == null ? "{}" : json);
        }
        catch (Exception e)
        {
            log.error("解析微信支付应答失败：{}", e.getMessage(), e);
            throw new ServiceException("解析微信支付应答失败");
        }
    }

    /** 元转分 */
    private static int toCent(BigDecimal yuan)
    {
        if (yuan == null)
        {
            throw new ServiceException("订单金额不能为空");
        }
        return yuan.multiply(new BigDecimal("100")).setScale(0, RoundingMode.HALF_UP).intValue();
    }

    private static String randomStr(int length)
    {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        while (uuid.length() < length)
        {
            uuid = uuid + UUID.randomUUID().toString().replace("-", "");
        }
        return uuid.substring(0, length);
    }

    private static String truncate(String value, int max)
    {
        if (value == null)
        {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    private static String urlEncode(String value)
    {
        try
        {
            return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8.name());
        }
        catch (Exception e)
        {
            return "";
        }
    }
}
