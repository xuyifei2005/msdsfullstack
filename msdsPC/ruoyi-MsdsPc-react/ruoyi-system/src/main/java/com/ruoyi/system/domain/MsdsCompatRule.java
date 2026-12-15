package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 配存规则库
 *
 * @author ruoyi
 * @date 2026-12-11
 */
public class MsdsCompatRule extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String ruleCode;
    private String ruleType;
    private String sceneA;
    private String sceneB;
    private String level;
    private String storageMode;
    private String basisText;
    private String source;
    private Integer enabled;
    private Integer sort;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRuleCode() { return ruleCode; }
    public void setRuleCode(String ruleCode) { this.ruleCode = ruleCode; }
    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }
    public String getSceneA() { return sceneA; }
    public void setSceneA(String sceneA) { this.sceneA = sceneA; }
    public String getSceneB() { return sceneB; }
    public void setSceneB(String sceneB) { this.sceneB = sceneB; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getStorageMode() { return storageMode; }
    public void setStorageMode(String storageMode) { this.storageMode = storageMode; }
    public String getBasisText() { return basisText; }
    public void setBasisText(String basisText) { this.basisText = basisText; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public Integer getEnabled() { return enabled; }
    public void setEnabled(Integer enabled) { this.enabled = enabled; }
    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }
}
