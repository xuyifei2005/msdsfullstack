package com.ruoyi.web.controller.system;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.domain.MsdsStorageSlot;
import com.ruoyi.system.service.IMsdsStorageService;

/**
 * 危化品仓储台账 · 手机端公开只读 Controller
 *
 * <p>小程序注册用户没有 BS 菜单权限，PC 端 /system/msds/storage/** 全部带
 * @PreAuthorize，直接调会 403，因此手机端另开匿名只读入口。
 * 只提供「按化学品查存放位置」「扫码查库位」「库位邻柜配伍」三个只读查询，
 * 不提供任何落位/移库/出库/台账维护写操作。</p>
 *
 * @author ruoyi
 * @date 2026-12-14
 */
@RestController
@RequestMapping("/system/msds/storage/public")
@Anonymous
public class MsdsStoragePublicController extends BaseController
{
    @Autowired private IMsdsStorageService storageService;

    /** 按化学品 MSDS ID 查真实存放位置 */
    @GetMapping("/locate/{msdsId}")
    public AjaxResult locate(@PathVariable("msdsId") Long msdsId)
    {
        List<MsdsStorageSlot> slots = storageService.locateByMsds(msdsId);
        AjaxResult ajax = success(slots);
        ajax.put("found", slots == null ? 0 : slots.size());
        return ajax;
    }

    /** 扫码/按编码查库位 + 同柜邻位配伍关系 */
    @GetMapping("/slot")
    public AjaxResult slot(@RequestParam(required = false) String slotCode,
                           @RequestParam(required = false) Long slotId)
    {
        return success(storageService.slotDetail(slotCode, slotId));
    }
}
