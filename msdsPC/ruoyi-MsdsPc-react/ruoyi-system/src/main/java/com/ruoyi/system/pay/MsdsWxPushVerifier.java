package com.ruoyi.system.pay;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ruoyi.common.exception.ServiceException;

/**
 * 小程序「消息推送」入站验签与解密
 *
 * <p>虚拟支付的发货推送走小程序消息推送通道（MP 后台 → 开发 → 开发管理 → 消息推送），
 * 入站协议与出站 pay_sig 是<b>两套完全不同的东西</b>，不要混用。</p>
 *
 * <ul>
 *   <li>GET（保存配置时的 URL 校验）：query 带 signature / timestamp / nonce / echostr，
 *       校验 signature == sha1(sort(token, timestamp, nonce))，通过后<b>原样返回 echostr</b></li>
 *   <li>POST 明文模式：用 query 的 signature 验签，算法与 GET 相同，body 即事件</li>
 *   <li>POST 安全模式：验 query 的 msg_signature（原串为 token、timestamp、nonce、body 里的 Encrypt
 *       四个字段排序拼接后 SHA1），再用 EncodingAESKey 做 AES-256-CBC/PKCS#7 解密；
 *       明文布局为 random(16B) + msg_len(4B 网络字节序) + msg + appid</li>
 * </ul>
 *
 * <p>Token 与 EncodingAESKey 都不是虚拟支付 AppKey，三者互不通用。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@Component
public class MsdsWxPushVerifier
{
    private static final Logger log = LoggerFactory.getLogger(MsdsWxPushVerifier.class);

    @Autowired
    private MsdsPayProperties properties;

    /**
     * 校验 GET 配置验证请求的签名
     *
     * @param signature query 参数 signature
     * @param timestamp query 参数 timestamp
     * @param nonce     query 参数 nonce
     * @return 是否来自微信服务器
     */
    public boolean verifyGet(String signature, String timestamp, String nonce)
    {
        return verifySignature(signature, token(), timestamp, nonce);
    }

    /**
     * 校验 POST 推送（明文模式）的签名
     */
    public boolean verifyPostPlain(String signature, String timestamp, String nonce)
    {
        return verifySignature(signature, token(), timestamp, nonce);
    }

    /**
     * 校验 POST 推送（安全模式）的 msg_signature
     *
     * @param msgSignature query 参数 msg_signature
     * @param timestamp     query 参数 timestamp
     * @param nonce         query 参数 nonce
     * @param encrypt       body 中的 Encrypt 字段
     */
    public boolean verifyPostSecure(String msgSignature, String timestamp, String nonce, String encrypt)
    {
        if (encrypt == null || encrypt.trim().isEmpty())
        {
            return false;
        }
        String expect = sha1(token(), timestamp, nonce, encrypt);
        return constantTimeEquals(expect, msgSignature);
    }

    /**
     * 安全模式解密
     *
     * @param encrypt body 中的 Encrypt 字段
     * @return 明文消息体
     */
    public String decrypt(String encrypt)
    {
        String encodingAesKey = properties.getEncodingAesKey();
        if (encodingAesKey == null || encodingAesKey.trim().isEmpty())
        {
            throw new ServiceException("未配置消息推送 EncodingAESKey，无法解密推送报文");
        }
        try
        {
            byte[] aesKey = Base64.getDecoder().decode((encodingAesKey.trim() + "=").getBytes(StandardCharsets.UTF_8));
            byte[] iv = Arrays.copyOfRange(aesKey, 0, 16);
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(aesKey, "AES"), new IvParameterSpec(iv));
            byte[] plain = cipher.doFinal(Base64.getDecoder().decode(encrypt.trim()));

            // 明文布局：random(16B) + msg_len(4B 网络字节序) + msg + appid
            if (plain.length < 20)
            {
                throw new ServiceException("推送报文解密结果长度异常");
            }
            int msgLength = ((plain[16] & 0xFF) << 24) | ((plain[17] & 0xFF) << 16)
                    | ((plain[18] & 0xFF) << 8) | (plain[19] & 0xFF);
            if (msgLength < 0 || 20 + msgLength > plain.length)
            {
                throw new ServiceException("推送报文解密结果长度异常");
            }
            String msg = new String(plain, 20, msgLength, StandardCharsets.UTF_8);
            String appid = new String(plain, 20 + msgLength, plain.length - 20 - msgLength, StandardCharsets.UTF_8);
            if (properties.getAppId() != null && !properties.getAppId().equals(appid))
            {
                throw new ServiceException("推送报文 appid 与本小程序不一致");
            }
            return msg;
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("推送报文解密失败：{}", e.getMessage(), e);
            throw new ServiceException("推送报文解密失败");
        }
    }

    /** 消息推送 Token */
    private String token()
    {
        String token = properties.getPushToken();
        if (token == null || token.trim().isEmpty())
        {
            throw new ServiceException("未配置消息推送 Token，无法验签");
        }
        return token.trim();
    }

    /** 三参数签名：token、timestamp、nonce 字典序排序后拼接做 SHA1 */
    private boolean verifySignature(String signature, String token, String timestamp, String nonce)
    {
        if (signature == null || timestamp == null || nonce == null)
        {
            return false;
        }
        String expect = sha1(token, timestamp, nonce);
        return constantTimeEquals(expect, signature.trim());
    }

    /** 多参数签名：按字典序排序后拼接做 SHA1 */
    private String sha1(String... parts)
    {
        String[] sorted = parts.clone();
        Arrays.sort(sorted);
        try
        {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(String.join("", sorted).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest)
            {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        }
        catch (Exception e)
        {
            throw new ServiceException("计算推送验签失败");
        }
    }

    /** 定长比较，避免时序侧信道 */
    private boolean constantTimeEquals(String a, String b)
    {
        if (a == null || b == null)
        {
            return false;
        }
        byte[] x = a.getBytes(StandardCharsets.UTF_8);
        byte[] y = b.getBytes(StandardCharsets.UTF_8);
        if (x.length != y.length)
        {
            return false;
        }
        int diff = 0;
        for (int i = 0; i < x.length; i++)
        {
            diff |= x[i] ^ y[i];
        }
        return diff == 0;
    }
}
