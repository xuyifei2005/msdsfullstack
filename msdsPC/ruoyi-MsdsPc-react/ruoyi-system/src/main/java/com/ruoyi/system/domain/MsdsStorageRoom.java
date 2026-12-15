package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 危化品仓储 - 房间/库区
 *
 * @author ruoyi
 * @date 2026-12-14
 */
public class MsdsStorageRoom extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String roomCode;
    private String roomName;
    private String building;
    private String floor;
    private String roomType;
    private java.math.BigDecimal areaM2;
    private String keeper;
    private Integer doubleLock;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoomCode() { return roomCode; }
    public void setRoomCode(String roomCode) { this.roomCode = roomCode; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getBuilding() { return building; }
    public void setBuilding(String building) { this.building = building; }
    public String getFloor() { return floor; }
    public void setFloor(String floor) { this.floor = floor; }
    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }
    public java.math.BigDecimal getAreaM2() { return areaM2; }
    public void setAreaM2(java.math.BigDecimal areaM2) { this.areaM2 = areaM2; }
    public String getKeeper() { return keeper; }
    public void setKeeper(String keeper) { this.keeper = keeper; }
    public Integer getDoubleLock() { return doubleLock; }
    public void setDoubleLock(Integer doubleLock) { this.doubleLock = doubleLock; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
