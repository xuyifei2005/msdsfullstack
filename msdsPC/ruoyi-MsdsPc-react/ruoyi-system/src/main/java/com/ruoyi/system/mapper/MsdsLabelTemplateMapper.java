package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.MsdsLabelTemplate;

/**
 * 标签模板 Mapper
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public interface MsdsLabelTemplateMapper
{
    public List<MsdsLabelTemplate> selectMsdsLabelTemplateList();
    public MsdsLabelTemplate selectMsdsLabelTemplateById(Long id);
    public MsdsLabelTemplate selectMsdsLabelTemplateByCode(String templateCode);
    public int insertMsdsLabelTemplate(MsdsLabelTemplate template);
    public int updateMsdsLabelTemplate(MsdsLabelTemplate template);
    public int deleteMsdsLabelTemplateById(Long id);
}
