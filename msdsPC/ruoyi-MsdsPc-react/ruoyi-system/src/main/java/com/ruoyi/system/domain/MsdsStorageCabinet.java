package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 危化品仓储 - 柜/货架
 *
 * @author ruoyi
 * @date 2026-12-14
 */
public class MsdsStorageCabinet extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String cabinetCode;
    private String cabinetName;
    private Long roomId;
    private String roomName;
    private String cabinetType;
    private String material;
    private String capacityL;
    private Integer fireRated;
    private Integer ventilated;
    private Integer doubleLock;
    private String positionDesc;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCabinetCode() { return cabinetCode; }
    public void setCabinetCode(String cabinetCode) { this.cabinetCode = cabinetCode; }
    public String getCabinetName() { return cabinetName; }
    public void setCabinetName(String cabinetName) { this.cabinetName = cabinetName; }
    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getCabinetType() { return cabinetType; }
    public void setCabinetType(String cabinetType) { this.cabinetType = cabinetType; }
    public String getMaterial() { return material; }
    public void setMaterial(String material) { this.material = material; }
    public String getCapacityL() { return capacityL; }
    public void setCapacityL(String capacityL) { this.capacityL = capacityL; }
    public Integer getFireRated() { return fireRated; }
    public void setFireRated(Integer fireRated) { this.fireRated = fireRated; }
    public Integer getVentilated() { return ventilated; }
    public void setVentilated(Integer ventilated) { this.ventilated = ventilated; }
    public Integer getDoubleLock() { return doubleLock; }
    public void setDoubleLock(Integer doubleLock) { this.doubleLock = doubleLock; }
    public String getPositionDesc() { return positionDesc; }
    public void setPositionDesc(String positionDesc) { this.positionDesc = positionDesc; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
