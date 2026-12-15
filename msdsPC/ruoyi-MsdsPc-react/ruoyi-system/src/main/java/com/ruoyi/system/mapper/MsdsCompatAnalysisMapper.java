package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.MsdsCompatAnalysis;

/**
 * 配伍分析单 Mapper
 *
 * @author ruoyi
 * @date 2026-12-11
 */
public interface MsdsCompatAnalysisMapper
{
    public MsdsCompatAnalysis selectById(Long id);

    public List<MsdsCompatAnalysis> selectList(MsdsCompatAnalysis query);

    public int insert(MsdsCompatAnalysis analysis);

    /** 回写统计列与布局/结果快照（insert 时统计尚未算出） */
    public int updateStats(MsdsCompatAnalysis analysis);
}
