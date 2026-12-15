package com.ruoyi.system.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

import org.apache.commons.io.IOUtils;
import org.springframework.stereotype.Service;

import com.itextpdf.io.font.FontProgram;
import com.itextpdf.io.font.FontProgramFactory;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;

import com.ruoyi.system.domain.MsdsCompatAnalysis;
import com.ruoyi.system.domain.MsdsCompatItem;
import com.ruoyi.system.domain.MsdsCompatPair;

/**
 * 配伍分析单 PDF 导出（iText + 内嵌 Noto Sans SC 中文字体）
 *
 * @author ruoyi
 * @date 2026-12-11
 */
@Service
public class MsdsCompatPdfService
{
    private static final String FONT_REGULAR = "/fonts/NotoSansSC-Regular.ttf";
    private static FontProgram REGULAR_PROGRAM = null;

    public byte[] buildPdf(MsdsCompatAnalysis a, List<MsdsCompatItem> items, List<MsdsCompatPair> pairs)
            throws Exception
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(out);
        PdfDocument pdf = new PdfDocument(writer);
        pdf.setDefaultPageSize(PageSize.A4.rotate());
        Document doc = new Document(pdf);
        PdfFont font = font();

        doc.add(new Paragraph("配伍禁忌与储存建议分析单").setFont(font).setFontSize(18));
        doc.add(new Paragraph("依据 GB 15603-2022《危险化学品仓库储存通则》附录A · 辅助建议，须人工复核")
                .setFont(font).setFontSize(9));
        doc.add(new Paragraph(" ").setFontSize(6));

        Table meta = new Table(2);
        meta.setWidth(UnitValue.createPercentValue(100));
        addCell(meta, font, "分析单号：" + nvl(a.getAnalysisNo()));
        addCell(meta, font, "提交人：" + nvl(a.getUserName()));
        addCell(meta, font, "条目数：" + (a.getItemCount() == null ? "" : a.getItemCount()));
        addCell(meta, font, "禁忌/分离对数：" + (a.getTabooCount() == null ? "" : a.getTabooCount()));
        addCell(meta, font, "规则版本：" + nvl(a.getRuleVersion()));
        addCell(meta, font, "分析时间：" + (a.getCreateTime() == null ? "" : a.getCreateTime().toString()));
        doc.add(meta);
        doc.add(new Paragraph(" ").setFontSize(6));

        doc.add(new Paragraph("一、逐对配伍判定").setFont(font).setFontSize(13));
        Table t = new Table(new float[]{3, 3, 2, 2, 6});
        t.setWidth(UnitValue.createPercentValue(100));
        addHead(t, font, new String[]{"品名A", "品名B", "判定", "储存方式", "依据"});
        for (MsdsCompatPair p : pairs)
        {
            addCell(t, font, nvl(p.getNameA()));
            addCell(t, font, nvl(p.getNameB()));
            addCell(t, font, levelCN(p.getLevel()));
            addCell(t, font, modeCN(p.getStorageMode()));
            addCell(t, font, nvl(p.getBasis()));
        }
        doc.add(t);
        doc.add(new Paragraph(" ").setFontSize(6));

        doc.add(new Paragraph("二、清单匹配明细").setFont(font).setFontSize(13));
        Table t2 = new Table(new float[]{1, 5, 3, 3, 6});
        t2.setWidth(UnitValue.createPercentValue(100));
        addHead(t2, font, new String[]{"#", "输入品名", "CAS", "匹配", "危险类别/提示"});
        for (MsdsCompatItem it : items)
        {
            addCell(t2, font, String.valueOf(it.getLineNo() == null ? "" : it.getLineNo()));
            addCell(t2, font, nvl(it.getInputName()));
            addCell(t2, font, nvl(it.getInputCas()));
            addCell(t2, font, Integer.valueOf(1).equals(it.getMatched()) ? "已匹配" : "未匹配");
            String cat = nvl(it.getHazardCategory());
            String warn = nvl(it.getWarning());
            addCell(t2, font, cat.isEmpty() ? warn : cat + (warn.isEmpty() ? "" : "；" + warn));
        }
        doc.add(t2);
        doc.add(new Paragraph(" ").setFontSize(6));

        doc.add(new Paragraph("三、免责声明").setFont(font).setFontSize(13));
        doc.add(new Paragraph("本分析单为依据 GB 15603-2022 与各物质 SDS 的辅助判定结果。危险类别为“无资料”或无法识别的品名已降级为“人工复核”，系统不编造结论。最终储存方式须以现场实际与各化学品安全技术说明书（SDS）原文为准，并经专业人员复核确认。")
                .setFont(font).setFontSize(9));

        doc.close();
        return out.toByteArray();
    }

    private PdfFont font() throws Exception
    {
        if (REGULAR_PROGRAM == null)
        {
            InputStream in = MsdsCompatPdfService.class.getResourceAsStream(FONT_REGULAR);
            if (in == null) throw new IllegalStateException("缺少中文字体资源 " + FONT_REGULAR);
            try
            {
                REGULAR_PROGRAM = FontProgramFactory.createFont(IOUtils.toByteArray(in));
            }
            finally { in.close(); }
        }
        return PdfFontFactory.createFont(REGULAR_PROGRAM);
    }

    private void addHead(Table t, PdfFont font, String[] heads)
    {
        for (String h : heads)
        {
            t.addHeaderCell(new com.itextpdf.layout.element.Cell().add(new Paragraph(h).setFont(font).setFontSize(9)));
        }
    }

    private void addCell(Table t, PdfFont font, String v)
    {
        t.addCell(new com.itextpdf.layout.element.Cell().add(new Paragraph(nvl(v)).setFont(font).setFontSize(8)));
    }

    private static String nvl(String s) { return s == null ? "" : s; }
    private static String levelCN(String v)
    {
        if (v == null) return "";
        switch (v)
        {
            case "TABOO": return "禁忌";
            case "SEPARATE": return "分离储存";
            case "CUT_OFF": return "隔开储存";
            case "SEGREGATED": return "隔离储存";
            case "UNKNOWN": return "人工复核";
            default: return v;
        }
    }
    private static String modeCN(String v)
    {
        if (v == null) return "";
        switch (v)
        {
            case "ISOLATED": return "隔离";
            case "CUT_OFF": return "隔开";
            case "DETACHED": return "分离";
            default: return v;
        }
    }
}
