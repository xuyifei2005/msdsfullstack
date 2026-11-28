package com.ruoyi.system.domain;

/**
 * GB15258-2009 附录 A/B 标准短语库
 *
 * <p>附录A 为危险性概述常用短语(A01-A246)，附录B 为安全措施常用短语(B01-B95)。
 * 作为规则引擎的受控输出词表，保证自动生成的标签用词与国标一致。</p>
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public class MsdsLabelPhrase
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** A:危险性概述短语 B:安全措施短语 */
    private String phraseType;

    /** 短语编号(A01/B01) */
    private String phraseCode;

    /** 短语内容 */
    private String content;

    /** 场景标签,逗号分隔 */
    private String sceneTags;

    /** 来源(GB15258-2009 附录A/B) */
    private String standardRef;

    /** 是否有效 */
    private Integer isActive;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPhraseType() { return phraseType; }
    public void setPhraseType(String phraseType) { this.phraseType = phraseType; }
    public String getPhraseCode() { return phraseCode; }
    public void setPhraseCode(String phraseCode) { this.phraseCode = phraseCode; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getSceneTags() { return sceneTags; }
    public void setSceneTags(String sceneTags) { this.sceneTags = sceneTags; }
    public String getStandardRef() { return standardRef; }
    public void setStandardRef(String standardRef) { this.standardRef = standardRef; }
    public Integer getIsActive() { return isActive; }
    public void setIsActive(Integer isActive) { this.isActive = isActive; }
}
