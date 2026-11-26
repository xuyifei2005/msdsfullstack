package com.ruoyi.web.controller.system;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.MsdsPaymentOrder;
import com.ruoyi.system.domain.MsdsPaymentRefund;
import com.ruoyi.system.service.IMsdsPaymentOrderService;
import com.ruoyi.system.service.IMsdsPaymentRefundService;
import com.ruoyi.system.service.IMsdsPaymentService;

/**
 * MSDS 支付订单与退款 Controller（后台）
 *
 * <p>GET  /system/msds/payment/order/list      支付订单列表
 * GET  /system/msds/payment/order/{orderId}   支付订单详情
 * GET  /system/msds/payment/refund/list       退款单列表
 * POST /system/msds/payment/refund            发起退款
 * POST /system/msds/payment/order/close       关闭未支付订单
 * POST /system/msds/payment/reconcile         对账</p>
 *
 * @author ruoyi
 * @date 2026-11-23
 */
@RestController
@RequestMapping("/system/msds/payment")
public class MsdsPaymentAdminController extends BaseController
{
    @Autowired
    private IMsdsPaymentOrderService orderService;

    @Autowired
    private IMsdsPaymentRefundService refundService;

    @Autowired
    private IMsdsPaymentService paymentService;

    /** 支付订单列表 */
    @PreAuthorize("@ss.hasPermi('system:msds:pay:list')")
    @GetMapping("/order/list")
    public TableDataInfo orderList(MsdsPaymentOrder query)
    {
        startPage();
        List<MsdsPaymentOrder> list = orderService.selectMsdsPaymentOrderList(query);
        return getDataTable(list);
    }

    /** 支付订单详情 */
    @PreAuthorize("@ss.hasPermi('system:msds:pay:list')")
    @GetMapping("/order/{orderId}")
    public AjaxResult orderDetail(@PathVariable("orderId") Long orderId)
    {
        return success(orderService.selectMsdsPaymentOrderById(orderId));
    }

    /** 退款单列表 */
    @PreAuthorize("@ss.hasPermi('system:msds:pay:list')")
    @GetMapping("/refund/list")
    public TableDataInfo refundList(MsdsPaymentRefund query)
    {
        startPage();
        List<MsdsPaymentRefund> list = refundService.selectMsdsPaymentRefundList(query);
        return getDataTable(list);
    }

    /** 发起退款：退款成功后自动回收会员时长 */
    @PreAuthorize("@ss.hasPermi('system:msds:pay:refund')")
    @Log(title = "会员退款", businessType = BusinessType.UPDATE)
    @PostMapping("/refund")
    public AjaxResult refund(@RequestBody Map<String, Object> body)
    {
        Object orderId = body == null ? null : body.get("orderId");
        if (orderId == null)
        {
            return error("缺少订单主键");
        }
        Object amount = body.get("amount");
        Object reason = body.get("reason");
        BigDecimal refundAmount = null;
        if (amount != null && !"".equals(String.valueOf(amount)))
        {
            try
            {
                refundAmount = new BigDecimal(String.valueOf(amount));
            }
            catch (NumberFormatException e)
            {
                return error("退款金额格式不正确");
            }
        }
        String operator = SecurityUtils.getUsername();
        return success(paymentService.refund(Long.valueOf(String.valueOf(orderId)), refundAmount,
                reason == null ? null : String.valueOf(reason), operator));
    }

    /** 关闭未支付订单 */
    @PreAuthorize("@ss.hasPermi('system:msds:pay:close')")
    @Log(title = "关闭支付订单", businessType = BusinessType.UPDATE)
    @PostMapping("/order/close")
    public AjaxResult close(@RequestBody Map<String, Object> body)
    {
        Object orderId = body == null ? null : body.get("orderId");
        if (orderId == null)
        {
            return error("缺少订单主键");
        }
        String operator = SecurityUtils.getUsername();
        int rows = paymentService.closeOrder(Long.valueOf(String.valueOf(orderId)), operator);
        return rows > 0 ? success() : error("关闭失败");
    }

    /** 对账：向微信查单/查退款，同步本地状态 */
    @PreAuthorize("@ss.hasPermi('system:msds:pay:list')")
    @Log(title = "支付对账", businessType = BusinessType.OTHER)
    @PostMapping("/reconcile")
    public AjaxResult reconcile()
    {
        return success(paymentService.reconcile());
    }
}
