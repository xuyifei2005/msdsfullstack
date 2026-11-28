package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.MsdsLabelSupplier;

/**
 * 标签企业档案 Service
 *
 * @author ruoyi
 * @date 2026-11-28
 */
public interface IMsdsLabelSupplierService
{
    /** 查询企业档案列表 */
    public List<MsdsLabelSupplier> selectMsdsLabelSupplierList(MsdsLabelSupplier query);

    /** 查询企业档案详情 */
    public MsdsLabelSupplier selectMsdsLabelSupplierById(Long id);

    /** 新增企业档案 */
    public int insertMsdsLabelSupplier(MsdsLabelSupplier supplier);

    /** 修改企业档案 */
    public int updateMsdsLabelSupplier(MsdsLabelSupplier supplier);

    /** 删除企业档案 */
    public int deleteMsdsLabelSupplierById(Long id);

    /**
     * 批量回填：把企业档案写回 msds_main 的企业字段
     *
     * <p>只填补「未登记/占位值」的列，已有真实值一律不覆盖。</p>
     *
     * @return 统计信息：total / matched / updated / unmatched / fieldsFilled
     */
    public Map<String, Object> backfillToMsds();

    /**
     * 单条补录：写入某个化学品的企业信息（GB 15258-2009 4.2.8 / 4.2.9）
     */
    public int updateMsdsSupplierInfo(Long msdsId, MsdsLabelSupplier info);
}
