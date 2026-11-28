package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 标签模板（系统预置 + 企业自定义）
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public class MsdsLabelTemplate extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 模板编码 */
    private String templateCode;

    /** 模板名称 */
    private String templateName;

    /** 法规依据 */
    private String standardRef;

    /** 标签宽(mm) */
    private BigDecimal labelWidthMm;

    /** 标签高(mm) */
    private BigDecimal labelHeightMm;

    /** 是否简化标签(GB15258-2009 4.3,容积<=100mL) */
    private Integer simplified;

    /** 版式配置 JSON */
    private String layoutJson;

    /** 是否系统预置 */
    private Integer isSystem;

    /** 是否有效 */
    private Integer isActive;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }
    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }
    public String getStandardRef() { return standardRef; }
    public void setStandardRef(String standardRef) { this.standardRef = standardRef; }
    public BigDecimal getLabelWidthMm() { return labelWidthMm; }
    public void setLabelWidthMm(BigDecimal labelWidthMm) { this.labelWidthMm = labelWidthMm; }
    public BigDecimal getLabelHeightMm() { return labelHeightMm; }
    public void setLabelHeightMm(BigDecimal labelHeightMm) { this.labelHeightMm = labelHeightMm; }
    public Integer getSimplified() { return simplified; }
    public void setSimplified(Integer simplified) { this.simplified = simplified; }
    public String getLayoutJson() { return layoutJson; }
    public void setLayoutJson(String layoutJson) { this.layoutJson = layoutJson; }
    public Integer getIsSystem() { return isSystem; }
    public void setIsSystem(Integer isSystem) { this.isSystem = isSystem; }
    public Integer getIsActive() { return isActive; }
    public void setIsActive(Integer isActive) { this.isActive = isActive; }
}
