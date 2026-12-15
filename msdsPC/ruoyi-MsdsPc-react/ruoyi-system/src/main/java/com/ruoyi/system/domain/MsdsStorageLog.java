package com.ruoyi.system.domain;

/**
 * 危化品仓储 - 出入库/移库日志
 *
 * @author ruoyi
 * @date 2026-12-14
 */
public class MsdsStorageLog
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String logNo;
    private Long slotId;
    private String slotCode;
    private Long msdsId;
    private String productName;
    private String opType;
    private String fromLocation;
    private String toLocation;
    private String quantity;
    private String checkResult;
    private String checkDetail;
    private String operator;
    private java.util.Date opTime;
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getLogNo() { return logNo; }
    public void setLogNo(String logNo) { this.logNo = logNo; }
    public Long getSlotId() { return slotId; }
    public void setSlotId(Long slotId) { this.slotId = slotId; }
    public String getSlotCode() { return slotCode; }
    public void setSlotCode(String slotCode) { this.slotCode = slotCode; }
    public Long getMsdsId() { return msdsId; }
    public void setMsdsId(Long msdsId) { this.msdsId = msdsId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getOpType() { return opType; }
    public void setOpType(String opType) { this.opType = opType; }
    public String getFromLocation() { return fromLocation; }
    public void setFromLocation(String fromLocation) { this.fromLocation = fromLocation; }
    public String getToLocation() { return toLocation; }
    public void setToLocation(String toLocation) { this.toLocation = toLocation; }
    public String getQuantity() { return quantity; }
    public void setQuantity(String quantity) { this.quantity = quantity; }
    public String getCheckResult() { return checkResult; }
    public void setCheckResult(String checkResult) { this.checkResult = checkResult; }
    public String getCheckDetail() { return checkDetail; }
    public void setCheckDetail(String checkDetail) { this.checkDetail = checkDetail; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
    public java.util.Date getOpTime() { return opTime; }
    public void setOpTime(java.util.Date opTime) { this.opTime = opTime; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
