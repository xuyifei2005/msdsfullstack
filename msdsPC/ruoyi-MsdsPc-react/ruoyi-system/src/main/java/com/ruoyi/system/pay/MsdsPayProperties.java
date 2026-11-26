package com.ruoyi.system.pay;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MSDS 微信支付配置
 *
 * <p>密钥红线：APIv3 密钥 / 商户私钥 / AppSecret 一律走环境变量或容器挂载文件，
 * 禁止写入 sys_config（超管后台可见）与数据库。</p>
 *
 * <p>开关类参数（功能开关、模拟模式、回调地址、iOS 提示文案）存 sys_config，
 * 由业务层读取，与本类分离。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@Component
@ConfigurationProperties(prefix = "msds.pay")
public class MsdsPayProperties
{
    /** 小程序 AppID */
    private String appId;

    /** 小程序 AppSecret（敏感，仅用于 code 换 openid） */
    private String appSecret;

    /** 微信支付商户号 */
    private String mchId;

    /** APIv3 密钥（敏感，32 字节） */
    private String apiV3Key;

    /** 商户 API 证书序列号（用于请求签名） */
    private String mchCertSerialNo;

    /** 商户 API 私钥文件路径（容器内挂载） */
    private String mchPrivateKeyPath;

    /** 微信支付公钥 / 平台证书公钥文件路径（用于应答与回调验签） */
    private String platformPublicKeyPath;

    /** 微信支付公钥 ID / 平台证书序列号 */
    private String platformSerialNo;

    /** 小程序虚拟支付 · 现网 AppKey（敏感） */
    private String appKey;

    /** 小程序虚拟支付 · 沙箱 AppKey（敏感，仅开发调试） */
    private String sandboxAppKey;

    /** 小程序消息推送 Token（敏感，仅参与入站验签，不是虚拟支付 AppKey） */
    private String pushToken;

    /** 小程序消息推送 EncodingAESKey（敏感，仅参与消息体加解密） */
    private String encodingAesKey;

    public String getAppId()
    {
        return appId;
    }

    public void setAppId(String appId)
    {
        this.appId = appId;
    }

    public String getAppSecret()
    {
        return appSecret;
    }

    public void setAppSecret(String appSecret)
    {
        this.appSecret = appSecret;
    }

    public String getMchId()
    {
        return mchId;
    }

    public void setMchId(String mchId)
    {
        this.mchId = mchId;
    }

    public String getApiV3Key()
    {
        return apiV3Key;
    }

    public void setApiV3Key(String apiV3Key)
    {
        this.apiV3Key = apiV3Key;
    }

    public String getMchCertSerialNo()
    {
        return mchCertSerialNo;
    }

    public void setMchCertSerialNo(String mchCertSerialNo)
    {
        this.mchCertSerialNo = mchCertSerialNo;
    }

    public String getMchPrivateKeyPath()
    {
        return mchPrivateKeyPath;
    }

    public void setMchPrivateKeyPath(String mchPrivateKeyPath)
    {
        this.mchPrivateKeyPath = mchPrivateKeyPath;
    }

    public String getPlatformPublicKeyPath()
    {
        return platformPublicKeyPath;
    }

    public void setPlatformPublicKeyPath(String platformPublicKeyPath)
    {
        this.platformPublicKeyPath = platformPublicKeyPath;
    }

    public String getPlatformSerialNo()
    {
        return platformSerialNo;
    }

    public void setPlatformSerialNo(String platformSerialNo)
    {
        this.platformSerialNo = platformSerialNo;
    }

    /** 虚拟支付现网 AppKey */
    public String getAppKey()
    {
        return appKey;
    }

    public void setAppKey(String appKey)
    {
        this.appKey = appKey;
    }

    /** 虚拟支付沙箱 AppKey */
    public String getSandboxAppKey()
    {
        return sandboxAppKey;
    }

    public void setSandboxAppKey(String sandboxAppKey)
    {
        this.sandboxAppKey = sandboxAppKey;
    }

    /** 消息推送 Token */
    public String getPushToken()
    {
        return pushToken;
    }

    public void setPushToken(String pushToken)
    {
        this.pushToken = pushToken;
    }

    /** 消息推送 EncodingAESKey */
    public String getEncodingAesKey()
    {
        return encodingAesKey;
    }

    public void setEncodingAesKey(String encodingAesKey)
    {
        this.encodingAesKey = encodingAesKey;
    }

    /** 商户基础信息是否齐全（用于下单前置校验） */
    public boolean isMerchantReady()
    {
        return notBlank(appId) && notBlank(mchId) && notBlank(apiV3Key)
                && notBlank(mchCertSerialNo) && notBlank(mchPrivateKeyPath);
    }

    /** 验签所需的平台公钥是否配置 */
    public boolean isPlatformKeyReady()
    {
        return notBlank(platformPublicKeyPath);
    }

    /** 换 openid 所需的 AppSecret 是否配置 */
    public boolean isAppSecretReady()
    {
        return notBlank(appId) && notBlank(appSecret);
    }

    /** 虚拟支付 AppKey 是否已配置（按环境取现网或沙箱） */
    public String getAppKey(int env)
    {
        return env == 1 ? sandboxAppKey : appKey;
    }

    /** 虚拟支付是否具备基础配置（AppID + AppSecret + AppKey + OfferID 由配置提供） */
    public boolean isVirtualPayReady()
    {
        return notBlank(appId) && notBlank(appSecret) && notBlank(appKey);
    }

    /** 消息推送入站验签 Token 是否已配置 */
    public boolean isPushTokenReady()
    {
        return notBlank(pushToken);
    }

    private static boolean notBlank(String value)
    {
        return value != null && !value.trim().isEmpty();
    }
}
