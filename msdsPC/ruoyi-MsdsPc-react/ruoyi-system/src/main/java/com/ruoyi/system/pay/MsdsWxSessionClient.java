package com.ruoyi.system.pay;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.exception.ServiceException;

/**
 * 微信小程序会话客户端：用 wx.login 的 code 换 openid
 *
 * <p>JSAPI 支付必须绑定用户 openid，而 openid 只能由 AppSecret 换取，
 * 因此 AppSecret 只能存在服务端环境变量里。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@Component
public class MsdsWxSessionClient
{
    private static final Logger log = LoggerFactory.getLogger(MsdsWxSessionClient.class);

    private static final String JSCODE2SESSION_URL =
            "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code";

    @Autowired
    private MsdsPayProperties properties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    /**
     * 用小程序登录 code 换 openid
     *
     * @param code wx.login() 返回的临时凭证
     * @return openid
     */
    public String code2Session(String code)
    {
        return code2SessionFull(code).getOpenid();
    }

    /**
     * 用小程序登录 code 换完整会话信息
     *
     * <p>虚拟支付的用户态签名需要 session_key，必须用最新的 wx.login code 换取，
     * session_key 失效会返回 268490009。</p>
     *
     * @param code wx.login() 返回的临时凭证
     * @return 会话信息
     */
    public WxSession code2SessionFull(String code)
    {
        if (code == null || code.trim().isEmpty())
        {
            throw new ServiceException("缺少小程序登录凭证，请重新发起支付");
        }
        if (!properties.isAppSecretReady())
        {
            throw new ServiceException("服务端未配置小程序 AppSecret，无法发起支付");
        }

        String url = String.format(JSCODE2SESSION_URL,
                urlEncode(properties.getAppId()),
                urlEncode(properties.getAppSecret()),
                urlEncode(code.trim()));

        String body;
        try
        {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            body = response.body();
        }
        catch (Exception e)
        {
            log.error("调用微信 jscode2session 失败：{}", e.getMessage(), e);
            throw new ServiceException("获取微信用户身份失败，请稍后重试");
        }

        try
        {
            JsonNode node = objectMapper.readTree(body);
            int errcode = node.path("errcode").asInt(0);
            if (errcode != 0)
            {
                log.warn("jscode2session 返回错误：errcode={} errmsg={}", errcode, node.path("errmsg").asText());
                throw new ServiceException("获取微信用户身份失败：" + node.path("errmsg").asText());
            }
            String openid = node.path("openid").asText();
            if (openid.isEmpty())
            {
                throw new ServiceException("获取微信用户身份失败：未返回 openid");
            }
            WxSession session = new WxSession();
            session.setOpenid(openid);
            session.setSessionKey(node.path("session_key").asText(""));
            session.setUnionid(node.path("unionid").asText(""));
            return session;
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.error("解析 jscode2session 响应失败：{}", e.getMessage(), e);
            throw new ServiceException("获取微信用户身份失败，请稍后重试");
        }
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

    /**
     * 小程序会话信息
     */
    public static class WxSession
    {
        /** 用户 openid */
        private String openid;

        /** 用户 session_key（虚拟支付用户态签名用，禁止外泄） */
        private String sessionKey;

        /** 开放平台 unionid */
        private String unionid;

        public String getOpenid()
        {
            return openid;
        }

        public void setOpenid(String openid)
        {
            this.openid = openid;
        }

        public String getSessionKey()
        {
            return sessionKey;
        }

        public void setSessionKey(String sessionKey)
        {
            this.sessionKey = sessionKey;
        }

        public String getUnionid()
        {
            return unionid;
        }

        public void setUnionid(String unionid)
        {
            this.unionid = unionid;
        }
    }
}
