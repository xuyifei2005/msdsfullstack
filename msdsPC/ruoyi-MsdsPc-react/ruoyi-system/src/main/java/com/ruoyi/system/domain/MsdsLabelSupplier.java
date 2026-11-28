package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 标签企业档案（GB 15258-2009 4.2.8 / 4.2.9 生产者标识与应急咨询）
 *
 * <p>库内 msds_main 的企业四字段有 2801 条是「无资料」占位值，导致标签无法通过合规校验。
 * 本表用于集中维护「单位 → 企业名称/地址/邮编/电话/应急咨询电话」的对应关系，
 * 再由批量回填写回 msds_main，不在标签上编造任何未登记的企业信息。</p>
 *
 * @author ruoyi
 * @date 2026-11-28
 */
public class MsdsLabelSupplier extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 单位名称（与 msds_main.company_name 对应） */
    private String supplierName;

    /** 单位简称（用于名称包含匹配，如「高纯化工」匹配「XX市高纯化工有限公司」） */
    private String shortName;

    /** 地址（GB 15258-2009 4.2.8） */
    private String address;

    /** 邮政编码（GB 15258-2009 4.2.8） */
    private String zipCode;

    /** 联系电话（GB 15258-2009 4.2.8） */
    private String phone;

    /** 应急咨询电话（GB 15258-2009 4.2.9） */
    private String emergencyPhone;

    /** 是否默认档案（未被任何档案匹配时作为兜底） */
    private Integer isDefault;

    /** 是否有效 */
    private Integer isActive;

    /** 关联化学品数量（查询统计用，非持久化） */
    private Long msdsCount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
    public String getShortName() { return shortName; }
    public void setShortName(String shortName) { this.shortName = shortName; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getZipCode() { return zipCode; }
    public void setZipCode(String zipCode) { this.zipCode = zipCode; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmergencyPhone() { return emergencyPhone; }
    public void setEmergencyPhone(String emergencyPhone) { this.emergencyPhone = emergencyPhone; }
    public Integer getIsDefault() { return isDefault; }
    public void setIsDefault(Integer isDefault) { this.isDefault = isDefault; }
    public Integer getIsActive() { return isActive; }
    public void setIsActive(Integer isActive) { this.isActive = isActive; }
    public Long getMsdsCount() { return msdsCount; }
    public void setMsdsCount(Long msdsCount) { this.msdsCount = msdsCount; }
}
