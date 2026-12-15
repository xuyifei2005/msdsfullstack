package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 危化品仓储 - 最小库位单元
 *
 * @author ruoyi
 * @date 2026-12-14
 */
public class MsdsStorageSlot extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String slotCode;
    private String slotName;
    private Long roomId;
    private Long cabinetId;
    private Long layerId;
    private Integer slotNo;
    /** 存放物（空位时均为 null） */
    private Long msdsId;
    private String productName;
    private String casNumber;
    private String hazardCategory;
    private String sceneTags;
    private String quantity;
    private String unit;
    private String batchNo;
    private java.util.Date expireDate;
    private java.util.Date inTime;
    /** 状态 0空位 1已占用 2禁用 */
    private Integer status;
    /** 查询辅助字段 */
    private String roomName;
    private String cabinetName;
    private String cabinetType;
    private String layerName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSlotCode() { return slotCode; }
    public void setSlotCode(String slotCode) { this.slotCode = slotCode; }
    public String getSlotName() { return slotName; }
    public void setSlotName(String slotName) { this.slotName = slotName; }
    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
    public Long getCabinetId() { return cabinetId; }
    public void setCabinetId(Long cabinetId) { this.cabinetId = cabinetId; }
    public Long getLayerId() { return layerId; }
    public void setLayerId(Long layerId) { this.layerId = layerId; }
    public Integer getSlotNo() { return slotNo; }
    public void setSlotNo(Integer slotNo) { this.slotNo = slotNo; }
    public Long getMsdsId() { return msdsId; }
    public void setMsdsId(Long msdsId) { this.msdsId = msdsId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getCasNumber() { return casNumber; }
    public void setCasNumber(String casNumber) { this.casNumber = casNumber; }
    public String getHazardCategory() { return hazardCategory; }
    public void setHazardCategory(String hazardCategory) { this.hazardCategory = hazardCategory; }
    public String getSceneTags() { return sceneTags; }
    public void setSceneTags(String sceneTags) { this.sceneTags = sceneTags; }
    public String getQuantity() { return quantity; }
    public void setQuantity(String quantity) { this.quantity = quantity; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
    public java.util.Date getExpireDate() { return expireDate; }
    public void setExpireDate(java.util.Date expireDate) { this.expireDate = expireDate; }
    public java.util.Date getInTime() { return inTime; }
    public void setInTime(java.util.Date inTime) { this.inTime = inTime; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getCabinetName() { return cabinetName; }
    public void setCabinetName(String cabinetName) { this.cabinetName = cabinetName; }
    public String getCabinetType() { return cabinetType; }
    public void setCabinetType(String cabinetType) { this.cabinetType = cabinetType; }
    public String getLayerName() { return layerName; }
    public void setLayerName(String layerName) { this.layerName = layerName; }
}
