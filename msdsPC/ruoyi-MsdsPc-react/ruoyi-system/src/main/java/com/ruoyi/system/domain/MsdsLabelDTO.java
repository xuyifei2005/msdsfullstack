package com.ruoyi.system.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 标签装配结果（后端法规装配的唯一输出，前端只做版式渲染）
 *
 * <p>字段分两类：</p>
 * <ul>
 *   <li><b>锁定区</b>：全部来自 MSDS 源数据与规则引擎，用户不可编辑，
 *       保存方案与出 PDF 时后端会二次校验；</li>
 *   <li><b>可编辑区</b>：batchNo / productionDate / shift / containerNo /
 *       extraNote / logoUrl / showQrCode，由前端表单收集后存 msds_label_design。</li>
 * </ul>
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public class MsdsLabelDTO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** MSDS 主键 */
    private Long msdsId;

    /** 化学品中文名（锁定） */
    private String productName;

    /** 化学品英文名（锁定） */
    private String productEnglishName;

    /** CAS 号（锁定） */
    private String casNumber;

    /** MSDS 编号（锁定） */
    private String msdsCode;

    /** 分子式（锁定） */
    private String molecularFormula;

    /** 主要成分及含量（锁定） */
    private List<Component> components = new ArrayList<>();

    /** UN 编号（锁定） */
    private String unNumber;

    /** 中国危险货物编号 CN No.（锁定） */
    private String cnNumber;

    /** 警示词（锁定）danger/warning/none */
    private String signalWord;

    /** 象形图（锁定，最多 2 个） */
    private List<Pictogram> pictograms = new ArrayList<>();

    /** 危险性说明 H（锁定） */
    private List<String> hazardStatements = new ArrayList<>();

    /** 防范措施 P（锁定，四段） */
    private Precautionary precautionary = new Precautionary();

    /** 灭火（锁定） */
    private FireFighting fireFighting = new FireFighting();

    /** 供应商与应急（锁定） */
    private Supplier supplier = new Supplier();

    /** 索取安全技术说明书提示（固定文案，锁定） */
    private String msdsPrompt = "请向供应商索取安全技术说明书";

    /** MSDS 二维码内容（锁定） */
    private String msdsQrUrl;

    /** 法规要素来源 AUTO_RULE / MANUAL */
    private String elementSource;

    /** 规则引擎版本 */
    private String ruleVersion;

    /** 置信度 high / mid / low */
    private String confidence;

    /** 是否已人工确认 */
    private Boolean confirmed;

    /** 合规校验结果 */
    private Compliance compliance = new Compliance();

    /** 模板编码 */
    private String templateCode;

    /** 模板名称 */
    private String templateName;

    /** 标签宽(mm) */
    private BigDecimal labelWidthMm;

    /** 标签高(mm) */
    private BigDecimal labelHeightMm;

    /** 是否简化标签(GB15258-2009 4.3) */
    private Boolean simplified;

    /** 法规来源标注 */
    private String standardRef = "GB 15258-2009";

    /** 主要成分 */
    public static class Component implements Serializable
    {
        private static final long serialVersionUID = 1L;
        private String name;
        private String casNumber;
        private String content;
        private Boolean hazardous;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getCasNumber() { return casNumber; }
        public void setCasNumber(String casNumber) { this.casNumber = casNumber; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Boolean getHazardous() { return hazardous; }
        public void setHazardous(Boolean hazardous) { this.hazardous = hazardous; }
    }

    /** 象形图 */
    public static class Pictogram implements Serializable
    {
        private static final long serialVersionUID = 1L;
        /** 代码 GHS01..GHS09 */
        private String code;
        /** 中文名 */
        private String name;
        /** 前端静态资源路径 */
        private String svgUrl;

        public Pictogram() { }
        public Pictogram(String code, String name) { this.code = code; this.name = name; this.svgUrl = "/ghs/" + code + ".svg"; }

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getSvgUrl() { return svgUrl; }
        public void setSvgUrl(String svgUrl) { this.svgUrl = svgUrl; }
    }

    /** 防范措施四段 */
    public static class Precautionary implements Serializable
    {
        private static final long serialVersionUID = 1L;
        private List<String> prevention = new ArrayList<>();
        private List<String> response = new ArrayList<>();
        private List<String> storage = new ArrayList<>();
        private List<String> disposal = new ArrayList<>();

        public List<String> getPrevention() { return prevention; }
        public void setPrevention(List<String> prevention) { this.prevention = prevention; }
        public List<String> getResponse() { return response; }
        public void setResponse(List<String> response) { this.response = response; }
        public List<String> getStorage() { return storage; }
        public void setStorage(List<String> storage) { this.storage = storage; }
        public List<String> getDisposal() { return disposal; }
        public void setDisposal(List<String> disposal) { this.disposal = disposal; }
    }

    /** 灭火 */
    public static class FireFighting implements Serializable
    {
        private static final long serialVersionUID = 1L;
        private String suitable;
        private String unsuitable;

        public String getSuitable() { return suitable; }
        public void setSuitable(String suitable) { this.suitable = suitable; }
        public String getUnsuitable() { return unsuitable; }
        public void setUnsuitable(String unsuitable) { this.unsuitable = unsuitable; }
    }

    /** 供应商与应急 */
    public static class Supplier implements Serializable
    {
        private static final long serialVersionUID = 1L;
        private String name;
        private String address;
        private String zipCode;
        private String phone;
        private String emergencyPhone;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getZipCode() { return zipCode; }
        public void setZipCode(String zipCode) { this.zipCode = zipCode; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getEmergencyPhone() { return emergencyPhone; }
        public void setEmergencyPhone(String emergencyPhone) { this.emergencyPhone = emergencyPhone; }
    }

    /** 合规校验 */
    public static class Compliance implements Serializable
    {
        private static final long serialVersionUID = 1L;
        /** 是否全部齐备 */
        private Boolean pass = Boolean.FALSE;
        /** 缺失的法定要素 */
        private List<Item> missing = new ArrayList<>();
        /** 提示项 */
        private List<Item> warnings = new ArrayList<>();
        /** 待补录项（企业档案等运维数据，不阻断打印输出） */
        private List<Item> pending = new ArrayList<>();

        public Boolean getPass() { return pass; }
        public void setPass(Boolean pass) { this.pass = pass; }
        public List<Item> getMissing() { return missing; }
        public void setMissing(List<Item> missing) { this.missing = missing; }
        public List<Item> getWarnings() { return warnings; }
        public void setWarnings(List<Item> warnings) { this.warnings = warnings; }
        public List<Item> getPending() { return pending; }
        public void setPending(List<Item> pending) { this.pending = pending; }
    }

    /** 合规条目 */
    public static class Item implements Serializable
    {
        private static final long serialVersionUID = 1L;
        /** 要素名称 */
        private String element;
        /** 条款号 */
        private String clause;
        /** 是否阻断打印 */
        private Boolean blocking = Boolean.FALSE;
        /** 说明 */
        private String detail;

        public Item() { }
        public Item(String element, String clause, Boolean blocking, String detail)
        {
            this.element = element; this.clause = clause; this.blocking = blocking; this.detail = detail;
        }

        public String getElement() { return element; }
        public void setElement(String element) { this.element = element; }
        public String getClause() { return clause; }
        public void setClause(String clause) { this.clause = clause; }
        public Boolean getBlocking() { return blocking; }
        public void setBlocking(Boolean blocking) { this.blocking = blocking; }
        public String getDetail() { return detail; }
        public void setDetail(String detail) { this.detail = detail; }
    }

    public Long getMsdsId() { return msdsId; }
    public void setMsdsId(Long msdsId) { this.msdsId = msdsId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getProductEnglishName() { return productEnglishName; }
    public void setProductEnglishName(String productEnglishName) { this.productEnglishName = productEnglishName; }
    public String getCasNumber() { return casNumber; }
    public void setCasNumber(String casNumber) { this.casNumber = casNumber; }
    public String getMsdsCode() { return msdsCode; }
    public void setMsdsCode(String msdsCode) { this.msdsCode = msdsCode; }
    public String getMolecularFormula() { return molecularFormula; }
    public void setMolecularFormula(String molecularFormula) { this.molecularFormula = molecularFormula; }
    public List<Component> getComponents() { return components; }
    public void setComponents(List<Component> components) { this.components = components; }
    public String getUnNumber() { return unNumber; }
    public void setUnNumber(String unNumber) { this.unNumber = unNumber; }
    public String getCnNumber() { return cnNumber; }
    public void setCnNumber(String cnNumber) { this.cnNumber = cnNumber; }
    public String getSignalWord() { return signalWord; }
    public void setSignalWord(String signalWord) { this.signalWord = signalWord; }
    public List<Pictogram> getPictograms() { return pictograms; }
    public void setPictograms(List<Pictogram> pictograms) { this.pictograms = pictograms; }
    public List<String> getHazardStatements() { return hazardStatements; }
    public void setHazardStatements(List<String> hazardStatements) { this.hazardStatements = hazardStatements; }
    public Precautionary getPrecautionary() { return precautionary; }
    public void setPrecautionary(Precautionary precautionary) { this.precautionary = precautionary; }
    public FireFighting getFireFighting() { return fireFighting; }
    public void setFireFighting(FireFighting fireFighting) { this.fireFighting = fireFighting; }
    public Supplier getSupplier() { return supplier; }
    public void setSupplier(Supplier supplier) { this.supplier = supplier; }
    public String getMsdsPrompt() { return msdsPrompt; }
    public void setMsdsPrompt(String msdsPrompt) { this.msdsPrompt = msdsPrompt; }
    public String getMsdsQrUrl() { return msdsQrUrl; }
    public void setMsdsQrUrl(String msdsQrUrl) { this.msdsQrUrl = msdsQrUrl; }
    public String getElementSource() { return elementSource; }
    public void setElementSource(String elementSource) { this.elementSource = elementSource; }
    public String getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(String ruleVersion) { this.ruleVersion = ruleVersion; }
    public String getConfidence() { return confidence; }
    public void setConfidence(String confidence) { this.confidence = confidence; }
    public Boolean getConfirmed() { return confirmed; }
    public void setConfirmed(Boolean confirmed) { this.confirmed = confirmed; }
    public Compliance getCompliance() { return compliance; }
    public void setCompliance(Compliance compliance) { this.compliance = compliance; }
    public String getTemplateCode() { return templateCode; }
    public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }
    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }
    public BigDecimal getLabelWidthMm() { return labelWidthMm; }
    public void setLabelWidthMm(BigDecimal labelWidthMm) { this.labelWidthMm = labelWidthMm; }
    public BigDecimal getLabelHeightMm() { return labelHeightMm; }
    public void setLabelHeightMm(BigDecimal labelHeightMm) { this.labelHeightMm = labelHeightMm; }
    public Boolean getSimplified() { return simplified; }
    public void setSimplified(Boolean simplified) { this.simplified = simplified; }
    public String getStandardRef() { return standardRef; }
    public void setStandardRef(String standardRef) { this.standardRef = standardRef; }
}
