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
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.MsdsStorageCabinet;
import com.ruoyi.system.domain.MsdsStorageLayer;
import com.ruoyi.system.domain.MsdsStorageLog;
import com.ruoyi.system.domain.MsdsStorageRoom;
import com.ruoyi.system.domain.MsdsStorageSlot;
import com.ruoyi.system.service.IMsdsStorageService;

/**
 * 危化品仓储台账与真实落位（PC 管理端）
 *
 * <p>四级台账房间-柜-层-位维护 + 落位/移库/出库 + 合规巡检 + 推荐。
 * 全部接口带 @PreAuthorize 权限。所有落位判定基于真实 SDS 与 GB 15603-2022。</p>
 *
 * @author ruoyi
 * @date 2026-12-14
 */
@RestController
@RequestMapping("/system/msds/storage")
public class MsdsStorageController extends BaseController
{
    @Autowired
    private IMsdsStorageService storageService;

    // ==================== 概览 / 树 ====================
    @PreAuthorize("@ss.hasPermi('system:msds:storage:list')")
    @GetMapping("/overview")
    public AjaxResult overview() { return success(storageService.overview()); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:list')")
    @GetMapping("/tree")
    public AjaxResult tree(@RequestParam(required = false) Map<String, Object> query) { return success(storageService.tree(query)); }

    // ==================== 房间 ====================
    @PreAuthorize("@ss.hasPermi('system:msds:storage:list')")
    @GetMapping("/room/list")
    public AjaxResult roomList(MsdsStorageRoom q) { return success(storageService.selectRoomList(q)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:room:edit')")
    @Log(title = "仓储房间", businessType = BusinessType.INSERT)
    @PostMapping("/room")
    public AjaxResult roomAdd(@RequestBody MsdsStorageRoom o) { return toAjax(storageService.insertRoom(o)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:room:edit')")
    @Log(title = "仓储房间", businessType = BusinessType.UPDATE)
    @PutMapping("/room")
    public AjaxResult roomEdit(@RequestBody MsdsStorageRoom o) { return toAjax(storageService.updateRoom(o)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:room:edit')")
    @Log(title = "仓储房间", businessType = BusinessType.DELETE)
    @DeleteMapping("/room/{id}")
    public AjaxResult roomRemove(@PathVariable("id") Long id) { return toAjax(storageService.deleteRoom(id)); }

    // ==================== 柜 ====================
    @PreAuthorize("@ss.hasPermi('system:msds:storage:list')")
    @GetMapping("/cabinet/list")
    public AjaxResult cabinetList(MsdsStorageCabinet q) { return success(storageService.selectCabinetList(q)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:cabinet:edit')")
    @Log(title = "仓储柜", businessType = BusinessType.INSERT)
    @PostMapping("/cabinet")
    public AjaxResult cabinetAdd(@RequestBody MsdsStorageCabinet o) { return toAjax(storageService.insertCabinet(o)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:cabinet:edit')")
    @Log(title = "仓储柜", businessType = BusinessType.UPDATE)
    @PutMapping("/cabinet")
    public AjaxResult cabinetEdit(@RequestBody MsdsStorageCabinet o) { return toAjax(storageService.updateCabinet(o)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:cabinet:edit')")
    @Log(title = "仓储柜", businessType = BusinessType.DELETE)
    @DeleteMapping("/cabinet/{id}")
    public AjaxResult cabinetRemove(@PathVariable("id") Long id) { return toAjax(storageService.deleteCabinet(id)); }

    // ==================== 层 ====================
    @PreAuthorize("@ss.hasPermi('system:msds:storage:list')")
    @GetMapping("/layer/list")
    public AjaxResult layerList(MsdsStorageLayer q) { return success(storageService.selectLayerList(q)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:slot:edit')")
    @Log(title = "仓储层", businessType = BusinessType.INSERT)
    @PostMapping("/layer")
    public AjaxResult layerAdd(@RequestBody MsdsStorageLayer o) { return toAjax(storageService.insertLayer(o)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:slot:edit')")
    @Log(title = "仓储层", businessType = BusinessType.UPDATE)
    @PutMapping("/layer")
    public AjaxResult layerEdit(@RequestBody MsdsStorageLayer o) { return toAjax(storageService.updateLayer(o)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:slot:edit')")
    @Log(title = "仓储层", businessType = BusinessType.DELETE)
    @DeleteMapping("/layer/{id}")
    public AjaxResult layerRemove(@PathVariable("id") Long id) { return toAjax(storageService.deleteLayer(id)); }

    // ==================== 位 ====================
    @PreAuthorize("@ss.hasPermi('system:msds:storage:list')")
    @GetMapping("/slot/list")
    public AjaxResult slotList(MsdsStorageSlot q) { return success(storageService.selectSlotList(q)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:slot:edit')")
    @Log(title = "库位", businessType = BusinessType.INSERT)
    @PostMapping("/slot")
    public AjaxResult slotAdd(@RequestBody MsdsStorageSlot o) { return toAjax(storageService.insertSlot(o)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:slot:edit')")
    @Log(title = "批量生成库位", businessType = BusinessType.INSERT)
    @PostMapping("/slot/generate")
    public AjaxResult slotGenerate(@RequestBody Map<String, Object> body) { return toAjax(storageService.generateSlots(body)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:slot:edit')")
    @Log(title = "库位", businessType = BusinessType.UPDATE)
    @PutMapping("/slot")
    public AjaxResult slotEdit(@RequestBody MsdsStorageSlot o) { return toAjax(storageService.updateSlot(o)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:slot:edit')")
    @Log(title = "库位", businessType = BusinessType.DELETE)
    @DeleteMapping("/slot/{id}")
    public AjaxResult slotRemove(@PathVariable("id") Long id) { return toAjax(storageService.deleteSlot(id)); }

    // ==================== 落位业务 ====================
    @PreAuthorize("@ss.hasPermi('system:msds:storage:place')")
    @PostMapping("/check")
    public AjaxResult check(@RequestBody Map<String, Object> body) { return success(storageService.check(body)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:place')")
    @Log(title = "落位登记", businessType = BusinessType.INSERT)
    @PostMapping("/place")
    public AjaxResult place(@RequestBody Map<String, Object> body) { return success(storageService.place(body)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:move')")
    @Log(title = "移库", businessType = BusinessType.UPDATE)
    @PostMapping("/move")
    public AjaxResult move(@RequestBody Map<String, Object> body) { return success(storageService.move(body)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:out')")
    @Log(title = "出库", businessType = BusinessType.UPDATE)
    @PostMapping("/out")
    public AjaxResult out(@RequestBody Map<String, Object> body) { return success(storageService.out(body)); }

    // ==================== 查询 / 巡检 / 推荐 ====================
    @PreAuthorize("@ss.hasPermi('system:msds:storage:list')")
    @GetMapping("/locate/{msdsId}")
    public AjaxResult locate(@PathVariable("msdsId") Long msdsId) { return success(storageService.locateByMsds(msdsId)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:list')")
    @GetMapping("/slotDetail")
    public AjaxResult slotDetail(@RequestParam(required = false) String slotCode,
                                 @RequestParam(required = false) Long slotId)
    {
        return success(storageService.slotDetail(slotCode, slotId));
    }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:audit:run')")
    @Log(title = "合规巡检", businessType = BusinessType.OTHER)
    @GetMapping("/audit")
    public AjaxResult audit() { return success(storageService.audit()); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:place')")
    @PostMapping("/recommend")
    public AjaxResult recommend(@RequestBody Map<String, Object> body) { return success(storageService.recommend(body)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:list')")
    @GetMapping("/log/list")
    public AjaxResult logList(MsdsStorageLog q) { return success(storageService.selectLogList(q)); }

    @PreAuthorize("@ss.hasPermi('system:msds:storage:import')")
    @Log(title = "台账导入", businessType = BusinessType.IMPORT)
    @PostMapping("/import")
    public AjaxResult importLedger(@RequestBody List<Map<String, Object>> rows) { return success(storageService.importLedger(rows)); }
}
