package com.ruoyi.web.controller.system;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.pay.MsdsWxPushPayload;
import com.ruoyi.system.service.IMsdsPaymentService;
import com.ruoyi.system.service.IMsdsSubscriptionPlanService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * MSDS 会员自助续费支付 Controller（面向小程序与微信支付回调）
 *
 * <p>GET  /system/msds/pay/plans          上架套餐（游客可读，用于展示价格）
 * GET  /system/msds/pay/config           支付开关 / 模拟模式 / iOS 提示文案
 * POST /system/msds/pay/prepay           下单（登录用户）
 * GET  /system/msds/pay/order/{no}       查单（前端轮询）
 * POST /system/msds/pay/notify           微信支付结果回调（匿名）
 * POST /system/msds/pay/refundNotify     微信退款结果回调（匿名）</p>
 *
 * <p>回调地址必须配置在 xss.excludes 中：RuoYi 的 XSS 过滤器会清洗 JSON 请求体
 * （EscapeUtil.clean + trim），会破坏微信回调报文的签名，导致验签失败。</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@RestController
@RequestMapping("/system/msds/pay")
public class MsdsPaymentController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(MsdsPaymentController.class);

    @Autowired
    private IMsdsPaymentService paymentService;

    @Autowired
    private IMsdsSubscriptionPlanService planService;

    /** 上架套餐列表（游客可读，价格由服务端维护） */
    @Anonymous
    @GetMapping("/plans")
    public AjaxResult plans()
    {
        return success(planService.selectEnabledPlans());
    }

    /** 支付配置：功能开关、模拟模式、回调地址、iOS 提示文案 */
    @Anonymous
    @GetMapping("/config")
    public AjaxResult config()
    {
        return success(paymentService.buildPayConfig());
    }

    /** 下单：只接受 planCode，金额由服务端按套餐表计算 */
    @PostMapping("/prepay")
    public AjaxResult prepay(@RequestBody Map<String, String> body)
    {
        String planCode = body == null ? null : body.get("planCode");
        String code = body == null ? null : body.get("code");
        String scene = body == null ? null : body.get("scene");
        if (StringUtils.isEmpty(planCode))
        {
            return error("请选择套餐");
        }
        return success(paymentService.prepay(SecurityUtils.getUserId(), SecurityUtils.getUsername(),
                planCode, code, scene));
    }

    /**
     * 小程序「消息推送」URL 校验（MP 后台保存推送地址时发起）
     *
     * <p>验签通过后必须原样返回 echostr，否则 MP 后台会提示地址校验失败。</p>
     */
    @Anonymous
    @GetMapping("/deliver")
    public ResponseEntity<String> deliverVerify(HttpServletRequest request)
    {
        try
        {
            String echostr = paymentService.verifyPushUrl(request.getParameter("signature"),
                    request.getParameter("timestamp"), request.getParameter("nonce"),
                    request.getParameter("echostr"));
            return ResponseEntity.ok(echostr == null ? "" : echostr);
        }
        catch (Exception e)
        {
            log.error("消息推送地址校验失败：{}", e.getMessage());
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("invalid signature");
        }
    }

    /**
     * 接收微信虚拟支付的 xpay_* 消息推送（发货 / 退款 / iOS 退款问询）
     *
     * <p>应答格式跟随推送格式：XML 推 XML，JSON 推 JSON。</p>
     */
    @Anonymous
    @PostMapping("/deliver")
    public ResponseEntity<String> deliver(HttpServletRequest request) throws IOException
    {
        String body = readBody(request);
        Map<String, String> query = new LinkedHashMap<>();
        Enumeration<String> names = request.getParameterNames();
        while (names.hasMoreElements())
        {
            String name = names.nextElement();
            query.put(name, request.getParameter(name));
        }
        try
        {
            String ack = paymentService.handleDeliverNotify(body, query);
            return ResponseEntity.ok().contentType(contentTypeOf(body)).body(ack);
        }
        catch (Exception e)
        {
            log.error("处理虚拟支付推送失败：{}", e.getMessage(), e);
            // 应答格式不对时微信会按 2/4/8/16… 重推，最多 15 次
            String ack;
            try
            {
                ack = MsdsWxPushPayload.parse(body).ackFail("处理失败");
            }
            catch (Exception ignore)
            {
                ack = "<xml><ErrCode>1</ErrCode><ErrMsg>fail</ErrMsg></xml>";
            }
            return ResponseEntity.ok().contentType(contentTypeOf(body)).body(ack);
        }
    }

    /** 推送是 XML 就回 XML，是 JSON 就回 JSON */
    private MediaType contentTypeOf(String body)
    {
        String text = body == null ? "" : body.trim();
        return text.startsWith("{") ? MediaType.APPLICATION_JSON : MediaType.APPLICATION_XML;
    }

    /** 查单：前端在支付后轮询该接口，不依赖回调 */
    @GetMapping("/order/{outTradeNo}")
    public AjaxResult order(@PathVariable("outTradeNo") String outTradeNo)
    {
        return success(paymentService.queryOrderStatus(SecurityUtils.getUserId(), outTradeNo));
    }

    /** 微信支付结果回调 */
    @Anonymous
    @PostMapping("/notify")
    public ResponseEntity<String> notify(HttpServletRequest request) throws IOException
    {
        String body = readBody(request);
        try
        {
            String result = paymentService.handleNotify(body,
                    request.getHeader("Wechatpay-Timestamp"),
                    request.getHeader("Wechatpay-Nonce"),
                    request.getHeader("Wechatpay-Signature"));
            return ResponseEntity.ok("{\"code\":\"" + result + "\",\"message\":\"成功\"}");
        }
        catch (Exception e)
        {
            log.error("处理微信支付回调失败：{}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"code\":\"FAIL\",\"message\":\"处理失败\"}");
        }
    }

    /** 微信退款结果回调 */
    @Anonymous
    @PostMapping("/refundNotify")
    public ResponseEntity<String> refundNotify(HttpServletRequest request) throws IOException
    {
        String body = readBody(request);
        try
        {
            String result = paymentService.handleRefundNotify(body,
                    request.getHeader("Wechatpay-Timestamp"),
                    request.getHeader("Wechatpay-Nonce"),
                    request.getHeader("Wechatpay-Signature"));
            return ResponseEntity.ok("{\"code\":\"" + result + "\",\"message\":\"成功\"}");
        }
        catch (Exception e)
        {
            log.error("处理微信退款回调失败：{}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("{\"code\":\"FAIL\",\"message\":\"处理失败\"}");
        }
    }

    /** 读取原始请求体（必须是未被 XSS 过滤器改动的原文，签名校验依赖字节一致） */
    private String readBody(HttpServletRequest request) throws IOException
    {
        return StreamUtils.copyToString(request.getInputStream(), StandardCharsets.UTF_8);
    }
}
