package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.MsdsLabelPhrase;

/**
 * GB15258 标准短语库 Mapper
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public interface MsdsLabelPhraseMapper
{
    /** 按类型取短语（A=危险性概述，B=安全措施） */
    public List<MsdsLabelPhrase> selectMsdsLabelPhraseByType(String phraseType);

    /** 按场景标签取短语（逗号分隔命中即返回） */
    public List<MsdsLabelPhrase> selectMsdsLabelPhraseByTags(@Param("tags") String tags);

    /** 全部有效短语 */
    public List<MsdsLabelPhrase> selectAllActivePhrases();
}
