package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 用户标签方案（只存可编辑区内容）
 *
 * <p>可编辑区字段白名单：batchNo / productionDate / shift / containerNo /
 * extraNote / logoUrl / showQrCode。法规要素不落此表，由后端实时装配，
 * 因此用户无法通过保存方案篡改受法规约束的内容。</p>
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public class MsdsLabelDesign extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 所属用户 ID */
    private Long userId;

    /** 方案名称 */
    private String designName;

    /** 关联 MSDS 主表 ID */
    private Long msdsId;

    /** 关联模板 ID */
    private Long templateId;

    /** 可编辑区内容 JSON */
    private String editableJson;

    /** 是否默认方案 */
    private Integer isDefault;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getDesignName() { return designName; }
    public void setDesignName(String designName) { this.designName = designName; }
    public Long getMsdsId() { return msdsId; }
    public void setMsdsId(Long msdsId) { this.msdsId = msdsId; }
    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }
    public String getEditableJson() { return editableJson; }
    public void setEditableJson(String editableJson) { this.editableJson = editableJson; }
    public Integer getIsDefault() { return isDefault; }
    public void setIsDefault(Integer isDefault) { this.isDefault = isDefault; }
}
