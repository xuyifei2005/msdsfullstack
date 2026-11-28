package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 标签打印记录（审计留痕 + 用量统计）
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public class MsdsLabelPrintLog
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 关联 MSDS 主表 ID */
    private Long msdsId;

    /** 关联模板 ID */
    private Long templateId;

    /** 批量批次号 */
    private String batchNo;

    /** 打印张数 */
    private Integer printCount;

    /** 标签尺寸(宽x高mm) */
    private String labelSize;

    /** 打印时刻的法规要素快照 JSON */
    private String elementSnapshot;

    /** 是否带合规警示强行打印 */
    private Integer warnConfirmed;

    /** 操作用户 ID */
    private Long userId;

    /** 操作人 */
    private String operator;

    /** 客户端 */
    private String client;

    /** 打印时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date printTime;

    /** 化学品名称（列表展示用，来自 msds_main，非本表字段） */
    private String productName;

    /** CAS 号（列表展示用，来自 msds_main，非本表字段） */
    private String casNumber;

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getCasNumber() { return casNumber; }
    public void setCasNumber(String casNumber) { this.casNumber = casNumber; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMsdsId() { return msdsId; }
    public void setMsdsId(Long msdsId) { this.msdsId = msdsId; }
    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }
    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
    public Integer getPrintCount() { return printCount; }
    public void setPrintCount(Integer printCount) { this.printCount = printCount; }
    public String getLabelSize() { return labelSize; }
    public void setLabelSize(String labelSize) { this.labelSize = labelSize; }
    public String getElementSnapshot() { return elementSnapshot; }
    public void setElementSnapshot(String elementSnapshot) { this.elementSnapshot = elementSnapshot; }
    public Integer getWarnConfirmed() { return warnConfirmed; }
    public void setWarnConfirmed(Integer warnConfirmed) { this.warnConfirmed = warnConfirmed; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
    public String getClient() { return client; }
    public void setClient(String client) { this.client = client; }
    public Date getPrintTime() { return printTime; }
    public void setPrintTime(Date printTime) { this.printTime = printTime; }
}
