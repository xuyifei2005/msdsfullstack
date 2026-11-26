package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.MsdsSubscriptionRecord;
import com.ruoyi.system.domain.MsdsUserSubscription;
import com.ruoyi.system.service.IMsdsUserSubscriptionService;

/**
 * MSDS 会员订阅 Controller
 *
 * <p>GET  /system/msds/subscription/my          当前用户会员状态（登录即可）
 * GET  /system/msds/subscription/list         后台列表
 * GET  /system/msds/subscription/{id}         详情
 * POST /system/msds/subscription              开通会员
 * PUT  /system/msds/subscription              修改
 * DELETE /system/msds/subscription/{ids}      删除
 * POST /system/msds/subscription/renew        续费
 * GET  /system/msds/subscription/records      续费流水</p>
 *
 * @author ruoyi
 * @date 2026-11-22
 */
@RestController
@RequestMapping("/system/msds/subscription")
public class MsdsSubscriptionController extends BaseController
{
    @Autowired
    private IMsdsUserSubscriptionService subscriptionService;

    /** 当前登录用户的会员状态与检索配额 */
    @GetMapping("/my")
    public AjaxResult my()
    {
        Long userId = SecurityUtils.getUserId();
        Map<String, Object> quota = subscriptionService.buildQuota(userId);
        MsdsUserSubscription subscription = subscriptionService.selectByUserId(userId);

        Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("subscription", subscription);
        data.put("member", quota.get("member"));
        data.put("planCode", quota.get("planCode"));
        data.put("planName", quota.get("planName"));
        data.put("status", quota.get("status"));
        data.put("expireTime", quota.get("expireTime"));
        data.put("remainDays", quota.get("remainDays"));
        data.put("renewCount", quota.get("renewCount"));
        data.put("limit", quota.get("limit"));
        data.put("message", quota.get("message"));
        return success(data);
    }

    /** 后台会员列表 */
    @PreAuthorize("@ss.hasPermi('system:msds:subscription:list')")
    @GetMapping("/list")
    public TableDataInfo list(MsdsUserSubscription query)
    {
        startPage();
        List<MsdsUserSubscription> list = subscriptionService.selectMsdsUserSubscriptionList(query);
        return getDataTable(list);
    }

    /** 订阅详情 */
    @PreAuthorize("@ss.hasPermi('system:msds:subscription:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(subscriptionService.selectMsdsUserSubscriptionById(id));
    }

    /** 开通会员 */
    @PreAuthorize("@ss.hasPermi('system:msds:subscription:add')")
    @Log(title = "会员订阅", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody MsdsUserSubscription subscription)
    {
        if (subscription.getUserId() == null)
        {
            return error("请选择用户");
        }
        if (subscriptionService.selectByUserId(subscription.getUserId()) != null)
        {
            return error("该用户已存在订阅记录，请改用续费");
        }
        return toAjax(subscriptionService.insertMsdsUserSubscription(subscription));
    }

    /** 修改订阅 */
    @PreAuthorize("@ss.hasPermi('system:msds:subscription:edit')")
    @Log(title = "会员订阅", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody MsdsUserSubscription subscription)
    {
        if (subscription.getSubscriptionId() == null)
        {
            return error("缺少订阅主键");
        }
        return toAjax(subscriptionService.updateMsdsUserSubscription(subscription));
    }

    /** 删除订阅 */
    @PreAuthorize("@ss.hasPermi('system:msds:subscription:remove')")
    @Log(title = "会员订阅", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(subscriptionService.deleteMsdsUserSubscriptionByIds(ids));
    }

    /** 续费 */
    @PreAuthorize("@ss.hasPermi('system:msds:subscription:renew')")
    @Log(title = "会员续费", businessType = BusinessType.UPDATE)
    @PostMapping("/renew")
    public AjaxResult renew(@RequestBody MsdsUserSubscription renew)
    {
        if (renew.getSubscriptionId() == null)
        {
            return error("缺少订阅主键");
        }
        int rows = subscriptionService.renew(renew);
        if (rows <= 0)
        {
            return error("续费失败，订阅记录不存在");
        }
        return success(subscriptionService.selectMsdsUserSubscriptionById(renew.getSubscriptionId()));
    }

    /** 续费流水 */
    @PreAuthorize("@ss.hasPermi('system:msds:subscription:list')")
    @GetMapping("/records")
    public AjaxResult records(@RequestParam(required = false) Long userId)
    {
        List<MsdsSubscriptionRecord> records = subscriptionService.selectRecordList(userId);
        return success(records);
    }
}
