package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.MsdsLabelDesign;
import com.ruoyi.system.domain.MsdsLabelDTO;
import com.ruoyi.system.domain.MsdsLabelElement;
import com.ruoyi.system.domain.MsdsLabelPrintLog;
import com.ruoyi.system.domain.MsdsLabelTemplate;

/**
 * 危化品标签打印服务
 *
 * <p>职责边界：法规装配（锁定区内容生成与校验）全部在服务端，
 * 前端只负责版式渲染与可编辑区表单。</p>
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public interface IMsdsLabelService
{
    /**
     * 装配标签预览数据
     *
     * @param msdsId MSDS 主键
     * @param templateId 模板 ID，为空时取系统默认模板
     * @return 标签装配结果
     */
    public MsdsLabelDTO buildLabel(Long msdsId, Long templateId);

    /**
     * 装配标签预览数据（只读，不落库）
     *
     * <p>用于移动端公开只读接口：要素缺失或规则版本过期时只推导、不写 msds_label_element，
     * 避免匿名请求产生写库副作用。</p>
     *
     * @param msdsId MSDS 主键
     * @param templateId 模板 ID，为空时取系统默认模板
     * @return 标签装配结果
     */
    public MsdsLabelDTO buildLabelReadOnly(Long msdsId, Long templateId);

    /** 模板列表 */
    public List<MsdsLabelTemplate> selectTemplates();

    /** 标签工作台的化学品候选列表 */
    public List<Map<String, Object>> selectChemicals(String keyword, int limit);

    /** 查询法规要素 */
    public MsdsLabelElement selectElement(Long msdsId);

    /** 人工确认 / 修订法规要素 */
    public int updateElement(MsdsLabelElement element);

    /** 规则引擎推导并落库（单条） */
    public MsdsLabelElement inferElement(Long msdsId, boolean force);

    /**
     * 批量推导并落库（游标式，可分批调用）
     *
     * @param limit 本批处理条数，0 表示默认 200
     * @param afterId 游标，只处理主键大于该值的化学品；为空表示从头开始
     * @return 推导结果与进度游标
     */
    public Map<String, Object> batchInfer(int limit, Long afterId);

    /** 待人工确认队列（分页由调用方 PageHelper 接管） */
    public List<MsdsLabelElement> selectPendingElements(String confidence, String keyword);

    /** 待人工确认条数（与队列同条件） */
    public int countPendingElements(String confidence, String keyword);

    /** 补录工作台看板统计 */
    public Map<String, Object> selectElementStatistics();

    /** 合规校验 */
    public MsdsLabelDTO.Compliance checkCompliance(Long msdsId);

    /** 用户标签方案列表 */
    public List<MsdsLabelDesign> selectDesigns(Long userId, Long msdsId);

    /** 保存标签方案（只接受可编辑区字段，法规要素不落库） */
    public int saveDesign(MsdsLabelDesign design, Long userId);

    /** 删除标签方案 */
    public int removeDesign(Long designId, Long userId);

    /** 记录打印（校验配额后写审计留痕） */
    public int recordPrint(MsdsLabelPrintLog log, Long userId, String operator);

    /** 打印记录列表 */
    public List<MsdsLabelPrintLog> selectPrintLogs(MsdsLabelPrintLog query);
}
