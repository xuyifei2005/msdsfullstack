package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.MsdsCompatPair;

/**
 * 配伍逐对判定 Mapper
 *
 * @author ruoyi
 * @date 2026-12-11
 */
public interface MsdsCompatPairMapper
{
    public int insert(MsdsCompatPair pair);

    public List<MsdsCompatPair> selectByAnalysisId(Long analysisId);
}
