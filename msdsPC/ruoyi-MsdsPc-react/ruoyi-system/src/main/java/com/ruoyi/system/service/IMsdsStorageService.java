package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;

import com.ruoyi.system.domain.MsdsStorageCabinet;
import com.ruoyi.system.domain.MsdsStorageLayer;
import com.ruoyi.system.domain.MsdsStorageLog;
import com.ruoyi.system.domain.MsdsStorageRoom;
import com.ruoyi.system.domain.MsdsStorageSlot;

/**
 * 危化品仓储台账服务
 *
 * @author ruoyi
 * @date 2026-12-14
 */
public interface IMsdsStorageService
{
    // ---- 四级台账 CRUD ----
    public List<MsdsStorageRoom> selectRoomList(MsdsStorageRoom q);
    public int insertRoom(MsdsStorageRoom o);
    public int updateRoom(MsdsStorageRoom o);
    public int deleteRoom(Long id);
    public List<MsdsStorageCabinet> selectCabinetList(MsdsStorageCabinet q);
    public int insertCabinet(MsdsStorageCabinet o);
    public int updateCabinet(MsdsStorageCabinet o);
    public int deleteCabinet(Long id);
    public List<MsdsStorageLayer> selectLayerList(MsdsStorageLayer q);
    public int insertLayer(MsdsStorageLayer o);
    public int updateLayer(MsdsStorageLayer o);
    public int deleteLayer(Long id);
    public List<MsdsStorageSlot> selectSlotList(MsdsStorageSlot q);
    public int insertSlot(MsdsStorageSlot o);
    /** 批量生成库位：按 房间-柜-层 生成 N 个位 */
    public int generateSlots(Map<String, Object> body);
    public int updateSlot(MsdsStorageSlot o);
    public int deleteSlot(Long id);

    // ---- 落位业务 ----
    /** 落位预校验（不写库）：填什么品到哪个位是否合规 */
    public Map<String, Object> check(Map<String, Object> body);
    /** 落位登记（匹配化学品 + 校验 + 写入 + 日志） */
    public Map<String, Object> place(Map<String, Object> body);
    /** 移库 */
    public Map<String, Object> move(Map<String, Object> body);
    /** 出库 */
    public Map<String, Object> out(Map<String, Object> body);

    // ---- 查询 ----
    /** 按化学品查存放位置 */
    public List<MsdsStorageSlot> locateByMsds(Long msdsId);
    /** 按库位编码/ID 查（扫码入口） */
    public Map<String, Object> slotDetail(String slotCode, Long slotId);
    /** 全库合规巡检 */
    public Map<String, Object> audit();
    /** 推荐合规空位 */
    public List<Map<String, Object>> recommend(Map<String, Object> body);
    /** 日志 */
    public List<MsdsStorageLog> selectLogList(MsdsStorageLog q);
    /** 台账概览统计 */
    public Map<String, Object> overview();
    /** 树形台账（房间→柜→层→位） */
    public List<Map<String, Object>> tree(Map<String, Object> query);
    /** 批量导入台账（房间/柜/层/位） */
    public Map<String, Object> importLedger(List<Map<String, Object>> rows);
}
