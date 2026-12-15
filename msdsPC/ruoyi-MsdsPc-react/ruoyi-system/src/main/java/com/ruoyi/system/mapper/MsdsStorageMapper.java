package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Param;

import com.ruoyi.system.domain.MsdsStorageCabinet;
import com.ruoyi.system.domain.MsdsStorageLayer;
import com.ruoyi.system.domain.MsdsStorageLog;
import com.ruoyi.system.domain.MsdsStorageRoom;
import com.ruoyi.system.domain.MsdsStorageSlot;

/**
 * 危化品仓储台账 Mapper（房间-柜-层-位）
 *
 * @author ruoyi
 * @date 2026-12-14
 */
public interface MsdsStorageMapper
{
    // ---- 房间 ----
    public List<MsdsStorageRoom> selectRoomList(@Param("q") MsdsStorageRoom q);
    public MsdsStorageRoom selectRoomById(Long id);
    public int insertRoom(MsdsStorageRoom o);
    public int updateRoom(MsdsStorageRoom o);
    public int deleteRoomById(Long id);

    // ---- 柜 ----
    public List<MsdsStorageCabinet> selectCabinetList(@Param("q") MsdsStorageCabinet q);
    public MsdsStorageCabinet selectCabinetById(Long id);
    public int insertCabinet(MsdsStorageCabinet o);
    public int updateCabinet(MsdsStorageCabinet o);
    public int deleteCabinetById(Long id);

    // ---- 层 ----
    public List<MsdsStorageLayer> selectLayerList(@Param("q") MsdsStorageLayer q);
    public MsdsStorageLayer selectLayerById(Long id);
    public int insertLayer(MsdsStorageLayer o);
    public int updateLayer(MsdsStorageLayer o);
    public int deleteLayerById(Long id);

    // ---- 位 ----
    public List<MsdsStorageSlot> selectSlotList(@Param("q") MsdsStorageSlot q);
    public MsdsStorageSlot selectSlotById(Long id);
    public MsdsStorageSlot selectSlotByCode(String code);
    public int insertSlot(MsdsStorageSlot o);
    public int updateSlot(MsdsStorageSlot o);
    /** 释放库位：无条件清空全部存放字段（updateSlot 为动态列，无法置 NULL，故单独提供） */
    public int clearSlot(@Param("id") Long id, @Param("updateBy") String updateBy);
    public int deleteSlotById(Long id);
    /** 批量生成库位 */
    public int insertSlotBatch(@Param("list") List<MsdsStorageSlot> list);
    /** 同房间已占用的库位（落位合规校验用，可排除某位） */
    public List<MsdsStorageSlot> selectOccupiedByRoom(@Param("roomId") Long roomId, @Param("excludeSlotId") Long excludeSlotId);
    /** 同柜已占用的库位 */
    public List<MsdsStorageSlot> selectOccupiedByCabinet(@Param("cabinetId") Long cabinetId, @Param("excludeSlotId") Long excludeSlotId);
    /** 按 MSDS 查所有在库位 */
    public List<MsdsStorageSlot> selectSlotsByMsds(@Param("msdsId") Long msdsId);
    /** 全部已占用库位（合规巡检用） */
    public List<MsdsStorageSlot> selectAllOccupied();
    /** 空位数统计（按柜） */
    public List<Map<String, Object>> countEmptyByCabinet();

    // ---- 日志 ----
    public List<MsdsStorageLog> selectLogList(@Param("q") MsdsStorageLog q);
    public int insertLog(MsdsStorageLog o);

    // ---- 化学品匹配（落位时按名称/CAS 匹配库内 SDS） ----
    public Map<String, Object> matchChemical(@Param("name") String name, @Param("cas") String cas);
    public Map<String, Object> selectChemicalByMsdsId(@Param("msdsId") Long msdsId);

    // ---- 统计 ----
    public Map<String, Object> overviewStats();
}
