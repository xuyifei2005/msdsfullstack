package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 配伍禁忌逐对判定
 *
 * @author ruoyi
 * @date 2026-12-11
 */
public class MsdsCompatPair extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long analysisId;
    private Long itemA;
    private Long itemB;
    private String nameA;
    private String nameB;
    /** 等级 TABOO/SEPARATE/CUT_OFF/SEGREGATED/UNKNOWN */
    private String level;
    /** 储存方式 ISOLATED/CUT_OFF/DETACHED */
    private String storageMode;
    /** 依据条款 */
    private String basis;
    /** 置信度 high/mid/low */
    private String confidence;
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAnalysisId() { return analysisId; }
    public void setAnalysisId(Long analysisId) { this.analysisId = analysisId; }
    public Long getItemA() { return itemA; }
    public void setItemA(Long itemA) { this.itemA = itemA; }
    public Long getItemB() { return itemB; }
    public void setItemB(Long itemB) { this.itemB = itemB; }
    public String getNameA() { return nameA; }
    public void setNameA(String nameA) { this.nameA = nameA; }
    public String getNameB() { return nameB; }
    public void setNameB(String nameB) { this.nameB = nameB; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getStorageMode() { return storageMode; }
    public void setStorageMode(String storageMode) { this.storageMode = storageMode; }
    public String getBasis() { return basis; }
    public void setBasis(String basis) { this.basis = basis; }
    public String getConfidence() { return confidence; }
    public void setConfidence(String confidence) { this.confidence = confidence; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
