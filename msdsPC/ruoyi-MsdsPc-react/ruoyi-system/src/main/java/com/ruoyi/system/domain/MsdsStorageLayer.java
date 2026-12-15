package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 危化品仓储 - 柜内层
 *
 * @author ruoyi
 * @date 2026-12-14
 */
public class MsdsStorageLayer extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String layerCode;
    private String layerName;
    private Long cabinetId;
    private Integer layerNo;
    private Integer capacitySlots;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getLayerCode() { return layerCode; }
    public void setLayerCode(String layerCode) { this.layerCode = layerCode; }
    public String getLayerName() { return layerName; }
    public void setLayerName(String layerName) { this.layerName = layerName; }
    public Long getCabinetId() { return cabinetId; }
    public void setCabinetId(Long cabinetId) { this.cabinetId = cabinetId; }
    public Integer getLayerNo() { return layerNo; }
    public void setLayerNo(Integer layerNo) { this.layerNo = layerNo; }
    public Integer getCapacitySlots() { return capacitySlots; }
    public void setCapacitySlots(Integer capacitySlots) { this.capacitySlots = capacitySlots; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
