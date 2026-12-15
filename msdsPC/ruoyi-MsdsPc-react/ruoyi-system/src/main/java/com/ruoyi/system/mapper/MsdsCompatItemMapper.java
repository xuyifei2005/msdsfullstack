package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.MsdsCompatItem;

/**
 * 配伍清单项 Mapper
 *
 * @author ruoyi
 * @date 2026-12-11
 */
public interface MsdsCompatItemMapper
{
    public int insert(MsdsCompatItem item);

    public List<MsdsCompatItem> selectByAnalysisId(Long analysisId);

    /**
     * 按清单行匹配 MSDS：CAS 精确 > 名称精确 > 别名精确 > 名称模糊。
     * 返回 msds_id, hazard_category, product_name, match_type
     */
    public Map<String, Object> matchChemical(@Param("name") String name, @Param("cas") String cas);

    /** 按 msdsId 取危险类别与品名（单品反查） */
    public Map<String, Object> selectChemicalByMsdsId(Long msdsId);
}
