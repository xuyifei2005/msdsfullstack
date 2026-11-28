package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * MSDS 标签法规要素（权威值）
 *
 * <p>承载 GB 15258-2009 要求的警示词、象形图、危险性说明(H)、防范措施(P)。
 * 由规则引擎推导产生，人工确认后 confirmed=1，规则引擎不再覆盖。</p>
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public class MsdsLabelElement extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 关联 MSDS 主表 ID */
    private Long msdsId;

    /** 警示词(danger:危险,warning:警告,none:无) */
    private String signalWord;

    /** 象形图代码,逗号分隔(GHS02,GHS05) */
    private String pictogramCodes;

    /** 危险性说明(H 语句) */
    private String hazardStatements;

    /** 防范措施(P 语句,四段以换行分隔) */
    private String precautionaryStatements;

    /** 灭火剂说明 */
    private String fireFightingNote;

    /** 来源(AUTO_RULE/MANUAL/IMPORT) */
    private String elementSource;

    /** 规则引擎版本 */
    private String ruleVersion;

    /** 置信度(high/mid/low) */
    private String confidence;

    /** 是否人工确认(1:已确认,规则不再覆盖) */
    private Integer confirmed;

    /** 确认人 */
    private String confirmedBy;

    /** 确认时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date confirmedTime;

    /** 化学品名称（补录工作台展示用，来自 msds_main，非本表字段） */
    private String productName;

    /** CAS 号（补录工作台展示用，来自 msds_main，非本表字段） */
    private String casNumber;

    /** 危险性类别（补录工作台展示用，来自 msds_hazard，非本表字段） */
    private String hazardCategory;

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getCasNumber() { return casNumber; }
    public void setCasNumber(String casNumber) { this.casNumber = casNumber; }
    public String getHazardCategory() { return hazardCategory; }
    public void setHazardCategory(String hazardCategory) { this.hazardCategory = hazardCategory; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMsdsId() { return msdsId; }
    public void setMsdsId(Long msdsId) { this.msdsId = msdsId; }
    public String getSignalWord() { return signalWord; }
    public void setSignalWord(String signalWord) { this.signalWord = signalWord; }
    public String getPictogramCodes() { return pictogramCodes; }
    public void setPictogramCodes(String pictogramCodes) { this.pictogramCodes = pictogramCodes; }
    public String getHazardStatements() { return hazardStatements; }
    public void setHazardStatements(String hazardStatements) { this.hazardStatements = hazardStatements; }
    public String getPrecautionaryStatements() { return precautionaryStatements; }
    public void setPrecautionaryStatements(String precautionaryStatements) { this.precautionaryStatements = precautionaryStatements; }
    public String getFireFightingNote() { return fireFightingNote; }
    public void setFireFightingNote(String fireFightingNote) { this.fireFightingNote = fireFightingNote; }
    public String getElementSource() { return elementSource; }
    public void setElementSource(String elementSource) { this.elementSource = elementSource; }
    public String getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(String ruleVersion) { this.ruleVersion = ruleVersion; }
    public String getConfidence() { return confidence; }
    public void setConfidence(String confidence) { this.confidence = confidence; }
    public Integer getConfirmed() { return confirmed; }
    public void setConfirmed(Integer confirmed) { this.confirmed = confirmed; }
    public String getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(String confirmedBy) { this.confirmedBy = confirmedBy; }
    public Date getConfirmedTime() { return confirmedTime; }
    public void setConfirmedTime(Date confirmedTime) { this.confirmedTime = confirmedTime; }
}
