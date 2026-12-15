package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 配伍禁忌清单项
 *
 * @author ruoyi
 * @date 2026-12-11
 */
public class MsdsCompatItem extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long analysisId;
    private Integer lineNo;
    private String inputName;
    private String inputCas;
    private String quantity;
    private Long msdsId;
    private Integer matched;
    private String matchType;
    private String hazardCategory;
    private String sceneTags;
    private String warning;

    /** 匹配到的化学品名称（非本表字段，join 展示用） */
    private String productName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAnalysisId() { return analysisId; }
    public void setAnalysisId(Long analysisId) { this.analysisId = analysisId; }
    public Integer getLineNo() { return lineNo; }
    public void setLineNo(Integer lineNo) { this.lineNo = lineNo; }
    public String getInputName() { return inputName; }
    public void setInputName(String inputName) { this.inputName = inputName; }
    public String getInputCas() { return inputCas; }
    public void setInputCas(String inputCas) { this.inputCas = inputCas; }
    public String getQuantity() { return quantity; }
    public void setQuantity(String quantity) { this.quantity = quantity; }
    public Long getMsdsId() { return msdsId; }
    public void setMsdsId(Long msdsId) { this.msdsId = msdsId; }
    public Integer getMatched() { return matched; }
    public void setMatched(Integer matched) { this.matched = matched; }
    public String getMatchType() { return matchType; }
    public void setMatchType(String matchType) { this.matchType = matchType; }
    public String getHazardCategory() { return hazardCategory; }
    public void setHazardCategory(String hazardCategory) { this.hazardCategory = hazardCategory; }
    public String getSceneTags() { return sceneTags; }
    public void setSceneTags(String sceneTags) { this.sceneTags = sceneTags; }
    public String getWarning() { return warning; }
    public void setWarning(String warning) { this.warning = warning; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
}
