package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.MsdsLabelElement;

/**
 * MSDS 标签法规要素 Mapper
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public interface MsdsLabelElementMapper
{
    /** 查询某篇 MSDS 的法规要素 */
    public MsdsLabelElement selectMsdsLabelElementByMsdsId(Long msdsId);

    /** 写入法规要素（msds_id 唯一，重复则更新） */
    public int upsertMsdsLabelElement(MsdsLabelElement element);

    /** 人工确认或修订法规要素（confirmed=1 后规则引擎不再覆盖） */
    public int updateMsdsLabelElement(MsdsLabelElement element);

    /** 待人工确认队列（按置信度升序，低置信度在前；分页由 PageHelper 接管） */
    public List<MsdsLabelElement> selectPendingElements(@Param("confidence") String confidence,
            @Param("keyword") String keyword);

    /** 待人工确认条数（与队列同条件） */
    public int countPendingElements(@Param("confidence") String confidence,
            @Param("keyword") String keyword);

    /** 补录工作台看板统计（总数/已确认/待确认/置信度分布/要素缺失） */
    public Map<String, Object> selectElementStatistics();

    /** 批量推导游标：取主键大于 afterId 的下一批 */
    public List<Long> selectMsdsIdsAfter(@Param("afterId") Long afterId, @Param("limit") int limit);

    /** 在册化学品总数（批量推导进度分母） */
    public int countActiveChemicals();

    /** 已人工确认的条数 */
    public int countConfirmed();

    /** 待确认条数 */
    public int countPending();

    /** 全部 MSDS 主键（批量推导用） */
    public List<Long> selectAllMsdsIds();

    /** 批量查询监管名录标签代码（TOXIC=剧毒等），返回 msds_id + category_code */
    public List<Map<String, Object>> selectRegulatoryTagCodes(@Param("msdsIds") List<Long> msdsIds);

    /** 标签工作台的化学品候选列表（名称 / CAS / 英文名 / 别名 模糊匹配） */
    public List<Map<String, Object>> selectChemicalOptions(@Param("keyword") String keyword, @Param("limit") int limit);
}
