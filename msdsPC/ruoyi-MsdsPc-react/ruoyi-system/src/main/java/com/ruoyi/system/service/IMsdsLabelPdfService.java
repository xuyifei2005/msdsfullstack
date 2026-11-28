package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;

/**
 * 危化品标签 PDF 服务（归档 / 批量拼版）
 *
 * <p>后端出 PDF 与浏览器打印互为补充：浏览器打印所见即所得、支持标签机自定义纸张；
 * 后端 PDF 用于批量拼版、归档留痕与分享。</p>
 *
 * @author ruoyi
 * @date 2026-11-28
 */
public interface IMsdsLabelPdfService
{
    /**
     * 生成单个标签 PDF
     *
     * @param msdsId    MSDS 主键
     * @param templateId 模板 ID（可空，取默认模板）
     * @param editable 可编辑区内容（批号/日期/班次/容器编号/补充说明/是否显示二维码）
     * @param warnConfirmed 是否允许在合规校验未通过时带警示生成
     * @return PDF 字节
     */
    byte[] buildSinglePdf(Long msdsId, Long templateId, Map<String, Object> editable, boolean warnConfirmed);

    /**
     * 批量拼版 PDF
     *
     * @param msdsIds   MSDS 主键列表
     * @param templateId 模板 ID
     * @param editable  可编辑区内容
     * @param mode      拼版模式：a4（A4 多标签拼版）/ roll（卷标连续纸）
     * @param warnConfirmed 是否允许带警示生成
     * @return PDF 字节
     */
    byte[] buildBatchPdf(List<Long> msdsIds, Long templateId, Map<String, Object> editable, String mode,
            boolean warnConfirmed);

    /**
     * 生成并归档（落盘 + 写归档记录）
     *
     * @return 归档记录
     */
    Map<String, Object> archive(Long msdsId, Long templateId, Map<String, Object> editable, boolean warnConfirmed);

    /**
     * 归档列表
     */
    List<Map<String, Object>> listArchive(Map<String, Object> query);

    /**
     * 归档文件绝对路径（不存在返回 null）
     */
    String resolveArchivePath(Long id);
}
