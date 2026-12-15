package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 配伍禁忌分析单主表
 *
 * @author ruoyi
 * @date 2026-12-11
 */
public class MsdsCompatAnalysis extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String analysisNo;
    private Long userId;
    private String userName;
    private String sourceType;
    private Integer itemCount;
    private Integer matchedCount;
    private Integer tabooCount;
    private String ruleVersion;
    /** 推荐分区布局JSON */
    private String layoutJson;
    /** 分析结果快照JSON */
    private String resultJson;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getAnalysisNo() { return analysisNo; }
    public void setAnalysisNo(String analysisNo) { this.analysisNo = analysisNo; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public Integer getItemCount() { return itemCount; }
    public void setItemCount(Integer itemCount) { this.itemCount = itemCount; }
    public Integer getMatchedCount() { return matchedCount; }
    public void setMatchedCount(Integer matchedCount) { this.matchedCount = matchedCount; }
    public Integer getTabooCount() { return tabooCount; }
    public void setTabooCount(Integer tabooCount) { this.tabooCount = tabooCount; }
    public String getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(String ruleVersion) { this.ruleVersion = ruleVersion; }
    public String getLayoutJson() { return layoutJson; }
    public void setLayoutJson(String layoutJson) { this.layoutJson = layoutJson; }
    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }
}
