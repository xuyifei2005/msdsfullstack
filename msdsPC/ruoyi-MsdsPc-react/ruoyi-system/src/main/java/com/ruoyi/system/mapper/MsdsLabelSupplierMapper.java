package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.MsdsLabelSupplier;

/**
 * 标签企业档案 Mapper
 *
 * @author ruoyi
 * @date 2026-11-28
 */
public interface MsdsLabelSupplierMapper
{
    public List<MsdsLabelSupplier> selectMsdsLabelSupplierList(MsdsLabelSupplier query);

    public MsdsLabelSupplier selectMsdsLabelSupplierById(Long id);

    public int insertMsdsLabelSupplier(MsdsLabelSupplier supplier);

    public int updateMsdsLabelSupplier(MsdsLabelSupplier supplier);

    public int deleteMsdsLabelSupplierById(Long id);

    /** 统计某个单位名称下的化学品数量 */
    public Long countMsdsBySupplierName(String supplierName);

    /** 游标式取待回填的化学品企业字段 */
    public List<Map<String, Object>> selectSupplierCandidates(@Param("afterId") Long afterId, @Param("limit") int limit);

    /** 写回 msds_main 的企业字段（只更新传入的非空列） */
    public int updateMsdsSupplierInfo(Map<String, Object> info);
}
