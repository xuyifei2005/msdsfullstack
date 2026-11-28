package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;

/**
 * 标签 PDF 归档 Mapper
 *
 * @author ruoyi
 * @date 2026-11-28
 */
public interface MsdsLabelPdfArchiveMapper
{
    /** 新增归档记录 */
    int insertMsdsLabelPdfArchive(Map<String, Object> record);

    /** 查询归档列表 */
    List<Map<String, Object>> selectMsdsLabelPdfArchiveList(Map<String, Object> query);

    /** 查询归档详情 */
    Map<String, Object> selectMsdsLabelPdfArchiveById(Long id);
}
