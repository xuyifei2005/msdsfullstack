package com.ruoyi.system.service.impl;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.MsdsLabelDTO;
import com.ruoyi.system.mapper.MsdsLabelPdfArchiveMapper;
import com.ruoyi.system.service.IMsdsLabelPdfService;
import com.ruoyi.system.service.IMsdsLabelService;
import com.ruoyi.system.util.QrCodeEncoder;

/**
 * 危化品标签 PDF 服务实现
 *
 * <p>版式与前端 LabelCanvas 保持一致（GB 15258-2009）：</p>
 * <ul>
 *   <li>边框外留白 ≥3mm，边框宽度 1mm；</li>
 *   <li>象形图居标签右边，≥15mm，直接引用法规原图位图（ghs/GHSxx.png）；</li>
 *   <li>警示词三色沿用前端：危险 #c00000 / 警告 #e36c0a / 注意 #1b4f8c；</li>
 *   <li>中文使用内嵌 Noto Sans SC（OFL），避免 Helvetica 无中文字形；</li>
 *   <li>二维码由自研 QrCodeEncoder 生成矢量方块，不依赖任何第三方库。</li>
 * </ul>
 *
 * @author ruoyi
 * @date 2026-11-28
 */
@Service
public class MsdsLabelPdfServiceImpl implements IMsdsLabelPdfService
{
    private static final Logger log = LoggerFactory.getLogger(MsdsLabelPdfServiceImpl.class);

    /** 毫米 → 磅 */
    private static final float MM = 72f / 25.4f;

    /** 边框外留白（GB 15258-2009 5.3：≥3mm） */
    private static final float MARGIN_MM = 3f;
    /** 边框宽度（≥1mm） */
    private static final float BORDER_MM = 1f;
    /** 内容区内边距 */
    private static final float PAD_MM = 1.5f;
    /** 象形图边长（≥15mm） */
    private static final float PICTO_MM = 15f;
    /** 二维码边长 */
    private static final float QR_MM = 18f;

    private static final Color C_DANGER = new Color(0xC0, 0x00, 0x00);
    private static final Color C_WARNING = new Color(0xE3, 0x6C, 0x0A);
    private static final Color C_NOTICE = new Color(0x1B, 0x4F, 0x8C);
    private static final Color C_BLACK = Color.BLACK;
    private static final Color C_TEXT = new Color(0x0F, 0x17, 0x2A);
    private static final Color C_MUTED = new Color(0x8C, 0x86, 0x77);

    /** 正文字号候选（磅），按 PRD「正文字号不小于 5pt」 */
    private static final float[] BODY_SIZES = { 7.1f, 6.6f, 6.1f, 5.6f, 5.0f };

    @Autowired
    private IMsdsLabelService msdsLabelService;

    @Autowired
    private MsdsLabelPdfArchiveMapper archiveMapper;

    /* ------------------------------------------------------------------ 对外接口 */

    @Override
    public byte[] buildSinglePdf(Long msdsId, Long templateId, Map<String, Object> editable,
            boolean warnConfirmed)
    {
        MsdsLabelDTO dto = loadLabel(msdsId, templateId);
        checkCompliance(dto, warnConfirmed);
        try (PDDocument doc = new PDDocument())
        {
            PDFont cjk = loadFont(doc, "/fonts/NotoSansSC-VF.ttf");
            float wMm = size(dto.getLabelWidthMm(), 100f);
            float hMm = size(dto.getLabelHeightMm(), 100f);
            PDPage page = new PDPage(new PDRectangle(wMm * MM, hMm * MM));
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page))
            {
                drawLabel(doc, cs, dto, editable, cjk, 0f, 0f, wMm, hMm);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
        catch (IOException e)
        {
            throw new ServiceException("生成标签 PDF 失败：" + e.getMessage());
        }
    }

    @Override
    public byte[] buildBatchPdf(List<Long> msdsIds, Long templateId, Map<String, Object> editable, String mode,
            boolean warnConfirmed)
    {
        if (msdsIds == null || msdsIds.isEmpty())
        {
            throw new ServiceException("请至少选择一条 MSDS");
        }
        List<MsdsLabelDTO> dtos = new ArrayList<>();
        for (Long id : msdsIds)
        {
            MsdsLabelDTO dto = loadLabel(id, templateId);
            checkCompliance(dto, warnConfirmed);
            dtos.add(dto);
        }
        String m = StringUtils.isEmpty(mode) ? "a4" : mode.trim().toLowerCase();
        try (PDDocument doc = new PDDocument())
        {
            PDFont cjk = loadFont(doc, "/fonts/NotoSansSC-VF.ttf");
            MsdsLabelDTO first = dtos.get(0);
            float wMm = size(first.getLabelWidthMm(), 100f);
            float hMm = size(first.getLabelHeightMm(), 100f);

            if ("roll".equals(m))
            {
                // 卷标连续纸：每页一张标签，页宽=标签宽、页高=标签高，适配连续纸打印机逐张走纸
                for (int i = 0; i < dtos.size(); i++)
                {
                    PDPage page = new PDPage(new PDRectangle(wMm * MM, hMm * MM));
                    doc.addPage(page);
                    try (PDPageContentStream cs = new PDPageContentStream(doc, page))
                    {
                        drawLabel(doc, cs, dtos.get(i), editable, cjk, 0f, 0f, wMm, hMm);
                    }
                }
            }
            else
            {
                // A4 拼版：按标签尺寸自动排布
                float a4w = 210f;
                float a4h = 297f;
                float gap = 2f;
                int cols = Math.max(1, (int) Math.floor((a4w - 2 * MARGIN_MM + gap) / (wMm + gap)));
                int rows = Math.max(1, (int) Math.floor((a4h - 2 * MARGIN_MM + gap) / (hMm + gap)));
                int perPage = cols * rows;
                int idx = 0;
                while (idx < dtos.size())
                {
                    PDPage page = new PDPage(new PDRectangle(a4w * MM, a4h * MM));
                    doc.addPage(page);
                    try (PDPageContentStream cs = new PDPageContentStream(doc, page))
                    {
                        for (int cell = 0; cell < perPage && idx < dtos.size(); cell++, idx++)
                        {
                            int r = cell / cols;
                            int c = cell % cols;
                            float x = (MARGIN_MM + c * (wMm + gap)) * MM;
                            float y = (a4h - MARGIN_MM - (r + 1) * hMm - r * gap) * MM;
                            drawLabel(doc, cs, dtos.get(idx), editable, cjk, x, y, wMm, hMm);
                        }
                    }
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
        catch (IOException e)
        {
            throw new ServiceException("生成拼版 PDF 失败：" + e.getMessage());
        }
    }

    @Override
    public Map<String, Object> archive(Long msdsId, Long templateId, Map<String, Object> editable,
            boolean warnConfirmed)
    {
        byte[] pdf = buildSinglePdf(msdsId, templateId, editable, warnConfirmed);
        MsdsLabelDTO dto = loadLabel(msdsId, templateId);
        String stamp = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        String folder = new SimpleDateFormat("yyyyMM").format(new Date());
        File dir = new File(RuoYiConfig.getUploadPath() + "/msds/label/pdf/" + folder);
        if (!dir.exists() && !dir.mkdirs())
        {
            throw new ServiceException("创建归档目录失败：" + dir.getAbsolutePath());
        }
        String fileName = "MSDS" + msdsId + "_" + stamp + ".pdf";
        File target = new File(dir, fileName);
        try (FileOutputStream fos = new FileOutputStream(target))
        {
            fos.write(pdf);
        }
        catch (IOException e)
        {
            throw new ServiceException("写入归档文件失败：" + e.getMessage());
        }
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("msdsId", msdsId);
        record.put("productName", dto.getProductName());
        record.put("casNumber", dto.getCasNumber());
        record.put("templateCode", dto.getTemplateCode());
        record.put("labelSize", size(dto.getLabelWidthMm(), 100f) + " x " + size(dto.getLabelHeightMm(), 100f) + " mm");
        record.put("fileName", fileName);
        record.put("filePath", target.getAbsolutePath());
        record.put("fileSize", (long) pdf.length);
        record.put("fileHash", sha256(pdf));
        record.put("pageCount", 1);
        record.put("createBy", com.ruoyi.common.utils.SecurityUtils.getUsername());
        record.put("createTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        archiveMapper.insertMsdsLabelPdfArchive(record);
        return record;
    }

    @Override
    public List<Map<String, Object>> listArchive(Map<String, Object> query)
    {
        return archiveMapper.selectMsdsLabelPdfArchiveList(query);
    }

    @Override
    public String resolveArchivePath(Long id)
    {
        Map<String, Object> row = archiveMapper.selectMsdsLabelPdfArchiveById(id);
        if (row == null)
        {
            return null;
        }
        Object path = row.get("filePath");
        if (path == null)
        {
            return null;
        }
        File f = new File(String.valueOf(path));
        return f.exists() ? f.getAbsolutePath() : null;
    }

    /* ------------------------------------------------------------------ 内部方法 */

    private MsdsLabelDTO loadLabel(Long msdsId, Long templateId)
    {
        if (msdsId == null)
        {
            throw new ServiceException("MSDS 主键不能为空");
        }
        return msdsLabelService.buildLabel(msdsId, templateId);
    }

    /** 合规校验未通过且未确认带警示 → 阻断 */
    private void checkCompliance(MsdsLabelDTO dto, boolean warnConfirmed)
    {
        MsdsLabelDTO.Compliance c = dto.getCompliance();
        boolean pass = c != null && Boolean.TRUE.equals(c.getPass());
        if (!pass && !warnConfirmed)
        {
            StringBuilder sb = new StringBuilder("标签法定要素不齐备，已阻断生成：");
            if (c != null && c.getMissing() != null)
            {
                for (MsdsLabelDTO.Item item : c.getMissing())
                {
                    sb.append(item.getElement()).append("(").append(item.getClause()).append(") ");
                }
            }
            sb.append("。如确需带警示输出，请勾选「带警示继续」并承担相应责任。");
            throw new ServiceException(sb.toString());
        }
    }

    private float size(BigDecimal v, float def)
    {
        if (v == null || v.compareTo(BigDecimal.ZERO) <= 0)
        {
            return def;
        }
        return v.floatValue();
    }

    private PDFont loadFont(PDDocument doc, String path) throws IOException
    {
        try (InputStream in = MsdsLabelPdfServiceImpl.class.getResourceAsStream(path))
        {
            if (in == null)
            {
                throw new IOException("字体资源缺失：" + path);
            }
            return PDType0Font.load(doc, in, true);
        }
    }

    private PDImageXObject loadPictogram(PDDocument doc, String code)
    {
        try (InputStream in = MsdsLabelPdfServiceImpl.class.getResourceAsStream("/ghs/" + code + ".png"))
        {
            if (in == null)
            {
                return null;
            }
            byte[] bytes = in.readAllBytes();
            return PDImageXObject.createFromByteArray(doc, bytes, "png");
        }
        catch (IOException e)
        {
            log.warn("象形图资源读取失败 {}: {}", code, e.getMessage());
            return null;
        }
    }

    private String sha256(byte[] data)
    {
        try
        {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(data);
            StringBuilder sb = new StringBuilder();
            for (byte b : d)
            {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /* ------------------------------------------------------------------ 版式绘制 */

    /**
     * 绘制一张标签
     *
     * @param originX 纸张区域左下角 X（磅）
     * @param originY 纸张区域左下角 Y（磅）
     */
    private void drawLabel(PDDocument doc, PDPageContentStream cs, MsdsLabelDTO dto,
            Map<String, Object> editable, PDFont cjk,
            float originX, float originY, float wMm, float hMm) throws IOException
    {
        Layout layout = new Layout(cs, cjk);
        layout.originX = originX;
        layout.originY = originY;

        // 纸面
        float paperW = wMm * MM;
        float paperH = hMm * MM;
        cs.setNonStrokingColor(Color.WHITE);
        cs.addRect(originX, originY, paperW, paperH);
        cs.fill();

        // 边框（≥1mm，边框外留白 ≥3mm）
        float fx = originX + MARGIN_MM * MM;
        float fy = originY + MARGIN_MM * MM;
        float fw = paperW - 2 * MARGIN_MM * MM;
        float fh = paperH - 2 * MARGIN_MM * MM;
        cs.setStrokingColor(C_BLACK);
        cs.setNonStrokingColor(C_BLACK);
        cs.setLineWidth(BORDER_MM * MM);
        cs.addRect(fx, fy, fw, fh);
        cs.stroke();

        float cx = fx + (BORDER_MM / 2f + PAD_MM) * MM;
        float cw = fw - (BORDER_MM + 2 * PAD_MM) * MM;
        float cyTop = fy + fh - (BORDER_MM / 2f + PAD_MM) * MM;
        float frameBottom = fy + BORDER_MM / 2f * MM;

        // 象形图区（右上）
        List<MsdsLabelDTO.Pictogram> pics = dto.getPictograms();
        int picCount = Math.min(2, pics == null ? 0 : pics.size());
        float picAreaW = picCount > 0 ? picCount * PICTO_MM * MM + (picCount - 1) * MM : 0f;
        float textW = Math.max(cw * 0.4f, cw - picAreaW - 2 * MM);

        float footerH = footerHeight(dto, editable);
        float bodyTop = cyTop;
        float bodyBottom = frameBottom + footerH;

        // 先试排，选择能放下正文的字号
        float bodySize = BODY_SIZES[BODY_SIZES.length - 1];
        for (float s : BODY_SIZES)
        {
            Layout probe = new Layout(null, cjk);
            probe.originX = originX;
            probe.originY = originY;
            probe.left = cx;
            probe.width = cw;
            probe.cursor = bodyTop;
            drawBody(probe, dto, editable, s, picCount, textW);
            if (probe.cursor >= bodyBottom)
            {
                bodySize = s;
                break;
            }
        }

        layout.left = cx;
        layout.width = cw;
        layout.cursor = bodyTop;
        drawBody(layout, dto, editable, bodySize, picCount, textW);

        // 4.2.1.5 象形图：居标签右边（法规原图位图，≥15mm）
        drawPictograms(doc, cs, dto, cx, cw, bodyTop);

        // 页脚（固定贴底）
        drawFooter(doc, cs, layout, dto, editable, frameBottom, cx, cw);
    }

    /** 正文区 */
    private void drawBody(Layout L, MsdsLabelDTO dto, Map<String, Object> editable, float bodySize,
            int picCount, float textW)
    {
        float gap = 1f * MM;

        // 4.2.1.1 名称
        L.cursor -= 0f;
        L.drawText(dto.getProductName(), L.font, 4.4f * MM * 1.0f, C_BLACK, textW, L.left, true);
        if (StringUtils.isNotEmpty(dto.getProductEnglishName()))
        {
            L.cursor -= 0.6f * MM;
            L.drawText(dto.getProductEnglishName(), L.font, 2.4f * MM, C_TEXT, textW, L.left, false);
        }
        if (StringUtils.isNotEmpty(dto.getMolecularFormula()))
        {
            L.cursor -= 0.4f * MM;
            L.drawText(dto.getMolecularFormula(), L.font, 2.4f * MM, C_TEXT, textW, L.left, false);
        }

        // 4.2.2 警示词
        String signal = signalText(dto.getSignalWord());
        if (StringUtils.isNotEmpty(signal))
        {
            L.cursor -= 1.4f * MM;
            L.drawText(signal, L.font, 5f * MM, signalColor(dto.getSignalWord()), textW, L.left, true);
        }

        // 4.2.3 危险性概述
        L.cursor -= 1f * MM;
        L.block("危险性概述", join(dto.getHazardStatements(), "；"), bodySize, C_BLACK);

        // 4.2.4 防范措施
        MsdsLabelDTO.Precautionary p = dto.getPrecautionary();
        StringBuilder pre = new StringBuilder();
        if (p != null)
        {
            appendSeg(pre, "预防：", p.getPrevention());
            appendSeg(pre, "事故响应：", p.getResponse());
            appendSeg(pre, "安全储存：", p.getStorage());
            appendSeg(pre, "废弃处置：", p.getDisposal());
        }
        if (pre.length() > 0)
        {
            L.block("防范措施", pre.toString(), bodySize, C_BLACK);
        }

        // 4.2.5 灭火
        MsdsLabelDTO.FireFighting ff = dto.getFireFighting();
        if (ff != null && StringUtils.isNotEmpty(ff.getSuitable()))
        {
            L.block("灭火", ff.getSuitable(), bodySize, C_BLACK);
        }

        // 4.2.1.4 编号
        StringBuilder no = new StringBuilder();
        if (StringUtils.isNotEmpty(dto.getUnNumber()))
        {
            String un = dto.getUnNumber().trim();
            no.append(un.toUpperCase().startsWith("UN") ? un : "UN No. " + un);
        }
        if (StringUtils.isNotEmpty(dto.getCnNumber()))
        {
            if (no.length() > 0)
            {
                no.append("　");
            }
            no.append("CN No. ").append(dto.getCnNumber());
        }
        if (no.length() > 0)
        {
            L.block("编号", no.toString(), bodySize, C_BLACK);
        }

        // 4.2.6 批号等（可编辑区）
        String batch = str(editable, "batchNo");
        String prodDate = str(editable, "productionDate");
        String shift = str(editable, "shift");
        String container = str(editable, "containerNo");
        StringBuilder bn = new StringBuilder();
        bn.append(batch == null || batch.isEmpty() ? "—" : batch);
        bn.append("　生产日期：").append(prodDate == null || prodDate.isEmpty() ? "—" : prodDate);
        bn.append("　班次：").append(shift == null || shift.isEmpty() ? "—" : shift);
        if (container != null && !container.isEmpty())
        {
            bn.append("　容器编号：").append(container);
        }
        L.block("批号", bn.toString(), bodySize, C_TEXT);

        // 企业附加说明（可编辑区）
        String extra = str(editable, "extraNote");
        if (extra != null && !extra.isEmpty())
        {
            L.cursor -= 1f * MM;
            L.drawText("补充说明：" + extra, L.font, 2.2f * MM, new Color(0x33, 0x41, 0x55), L.width, L.left, false);
        }
    }

    /** 是否绘制二维码 */
    private boolean showQr(Map<String, Object> editable)
    {
        Object v = editable == null ? null : editable.get("showQrCode");
        return !"false".equals(String.valueOf(v));
    }

    /** 页脚高度（含二维码时按二维码边长 + 间距，否则按提示语单行） */
    private float footerHeight(MsdsLabelDTO dto, Map<String, Object> editable)
    {
        boolean hasQr = showQr(editable) && StringUtils.isNotEmpty(dto.getMsdsQrUrl());
        return hasQr ? (QR_MM + 2f) * MM : 6f * MM;
    }

    /** 页脚：生产企业信息 + 应急咨询电话 + 提示语 + 二维码 */
    private void drawFooter(PDDocument doc, PDPageContentStream cs, Layout L, MsdsLabelDTO dto,
            Map<String, Object> editable, float frameBottom, float cx, float cw) throws IOException
    {
        boolean hasQr = showQr(editable) && StringUtils.isNotEmpty(dto.getMsdsQrUrl());
        float qrSide = QR_MM * MM;
        float leftW = hasQr ? cw - qrSide - 2 * MM : cw;
        float footerTop = frameBottom + footerHeight(dto, editable);

        // 分隔线
        cs.setStrokingColor(C_BLACK);
        cs.setNonStrokingColor(C_BLACK);
        cs.setLineWidth(0.25f * MM);
        cs.addRect(cx, footerTop, cw, 0f);
        cs.stroke();

        // 左侧：生产企业与应急咨询
        L.left = cx;
        L.width = leftW;
        L.cursor = footerTop - 1.2f * MM;

        MsdsLabelDTO.Supplier sup = dto.getSupplier();
        if (sup != null)
        {
            if (StringUtils.isNotEmpty(sup.getName()))
            {
                L.drawText("生产企业：" + sup.getName(), L.font, 2.2f * MM, C_BLACK, leftW, cx, true);
            }
            else
            {
                // 企业档案待补录：印出缺项标记，不留空、不编造
                L.drawText("生产企业：（待补录）", L.font, 2.2f * MM, C_MUTED, leftW, cx, true);
            }
            StringBuilder addr = new StringBuilder();
            if (StringUtils.isNotEmpty(sup.getAddress()))
            {
                addr.append(sup.getAddress());
            }
            else
            {
                addr.append("地址：（待补录）");
            }
            if (StringUtils.isNotEmpty(sup.getZipCode()))
            {
                if (addr.length() > 0)
                {
                    addr.append("　");
                }
                addr.append("邮编：").append(sup.getZipCode());
            }
            else
            {
                if (addr.length() > 0)
                {
                    addr.append("　");
                }
                addr.append("邮编：（待补录）");
            }
            L.drawText(addr.toString(), L.font, 2.2f * MM, C_TEXT, leftW, cx, false);
            if (StringUtils.isNotEmpty(sup.getPhone()))
            {
                L.drawText("联系电话：" + sup.getPhone(), L.font, 2.2f * MM, C_TEXT, leftW, cx, false);
            }
            else
            {
                L.drawText("联系电话：（待补录）", L.font, 2.2f * MM, C_MUTED, leftW, cx, false);
            }
            if (StringUtils.isNotEmpty(sup.getEmergencyPhone()))
            {
                L.drawText("应急咨询电话：" + sup.getEmergencyPhone(), L.font, 2.2f * MM, C_DANGER, leftW, cx, false);
            }
            else
            {
                L.drawText("应急咨询电话：（待补录）", L.font, 2.2f * MM, C_MUTED, leftW, cx, false);
            }
        }

        // 4.2.7 提示语（固定文案，与二维码同区）
        String prompt = StringUtils.isNotEmpty(dto.getMsdsPrompt()) ? dto.getMsdsPrompt()
                : "请向供应商索取安全技术说明书";
        L.drawText(prompt, L.font, 1.8f * MM, C_MUTED, leftW, cx, false);

        // 二维码（右下角，完整落在边框内）
        if (hasQr)
        {
            float qrX = cx + cw - qrSide;
            float qrY = frameBottom + 1f * MM;
            try
            {
                QrCodeEncoder.Code code = QrCodeEncoder.encode(dto.getMsdsQrUrl(), QrCodeEncoder.Ecc.M);
                int n = code.size();
                int quiet = 2;
                float module = qrSide / (n + quiet * 2);
                cs.setNonStrokingColor(Color.WHITE);
                cs.addRect(qrX, qrY, qrSide, qrSide);
                cs.fill();
                cs.setNonStrokingColor(Color.BLACK);
                for (int y = 0; y < n; y++)
                {
                    for (int x = 0; x < n; x++)
                    {
                        if (code.isDark(x, y))
                        {
                            float px = qrX + (x + quiet) * module;
                            float py = qrY + (n - 1 - y + quiet) * module;
                            cs.addRect(px, py, module, module);
                            cs.fill();
                        }
                    }
                }
            }
            catch (Exception e)
            {
                log.warn("二维码生成失败：{}", e.getMessage());
            }
        }
    }

    /** 象形图单独绘制（右上角） */
    private void drawPictograms(PDDocument doc, PDPageContentStream cs, MsdsLabelDTO dto, float cx, float cw,
            float topY)
    {
        List<MsdsLabelDTO.Pictogram> pics = dto.getPictograms();
        if (pics == null || pics.isEmpty())
        {
            return;
        }
        int count = Math.min(2, pics.size());
        float side = PICTO_MM * MM;
        float gap = 1f * MM;
        float total = count * side + (count - 1) * gap;
        float x = cx + cw - total;
        for (int i = 0; i < count; i++)
        {
            MsdsLabelDTO.Pictogram pic = pics.get(i);
            PDImageXObject img = loadPictogram(doc, pic.getCode());
            if (img != null)
            {
                try
                {
                    cs.drawImage(img, x, topY - side, side, side);
                }
                catch (IOException e)
                {
                    log.warn("象形图绘制失败 {}: {}", pic.getCode(), e.getMessage());
                }
            }
            x += side + gap;
        }
    }

    private void appendSeg(StringBuilder sb, String label, List<String> list)
    {
        if (list == null || list.isEmpty())
        {
            return;
        }
        String s = join(list, "；");
        if (StringUtils.isEmpty(s))
        {
            return;
        }
        if (sb.length() > 0)
        {
            sb.append("　");
        }
        sb.append(label).append(s);
    }

    private String join(List<String> list, String sep)
    {
        if (list == null || list.isEmpty())
        {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (String s : list)
        {
            if (StringUtils.isEmpty(s))
            {
                continue;
            }
            if (sb.length() > 0)
            {
                sb.append(sep);
            }
            sb.append(s);
        }
        return sb.toString();
    }

    private String str(Map<String, Object> map, String key)
    {
        if (map == null)
        {
            return null;
        }
        Object v = map.get(key);
        return v == null ? null : String.valueOf(v);
    }

    private String signalText(String signalWord)
    {
        if ("danger".equals(signalWord))
        {
            return "危险";
        }
        if ("warning".equals(signalWord))
        {
            return "警告";
        }
        if ("notice".equals(signalWord))
        {
            return "注意";
        }
        return "";
    }

    private Color signalColor(String signalWord)
    {
        if ("danger".equals(signalWord))
        {
            return C_DANGER;
        }
        if ("warning".equals(signalWord))
        {
            return C_WARNING;
        }
        if ("notice".equals(signalWord))
        {
            return C_NOTICE;
        }
        return C_BLACK;
    }

    /** 文本宽度（PDFBox 2.x 的 getStringWidth 抛 IOException，统一兜底为 0） */
    private static float textWidth(PDFont font, String text, float size)
    {
        try
        {
            return font.getStringWidth(text) / 1000f * size;
        }
        catch (IOException e)
        {
            return 0f;
        }
    }

    /**
     * 版式游标（cs 为 null 时仅测算高度，不落笔）
     */
    private static class Layout
    {
        private final PDPageContentStream cs;
        final PDFont font;
        float originX;
        float originY;
        float left;
        float width;
        float cursor;

        Layout(PDPageContentStream cs, PDFont font)
        {
            this.cs = cs;
            this.font = font;
        }

        /** 画一行（自动换行），返回占用高度 */
        float drawText(String text, PDFont font, float size, Color color, float maxWidth, float x, boolean bold)
        {
            if (text == null || text.isEmpty())
            {
                return 0f;
            }
            List<String> lines = wrap(text, font, size, maxWidth);
            float lineHeight = size * 1.35f;
            for (String line : lines)
            {
                float y = cursor - size;
                if (cs != null)
                {
                    try
                    {
                        cs.beginText();
                        cs.setFont(font, size);
                        cs.setNonStrokingColor(color);
                        cs.setStrokingColor(color);
                        if (bold)
                        {
                            cs.setRenderingMode(RenderingMode.FILL_STROKE);
                            cs.setLineWidth(Math.max(0.15f, size * 0.035f));
                        }
                        else
                        {
                            cs.setRenderingMode(RenderingMode.FILL);
                        }
                        cs.newLineAtOffset(x, y);
                        cs.showText(line);
                        cs.endText();
                    }
                    catch (IOException e)
                    {
                        // 忽略单个文本块失败
                    }
                }
                cursor -= lineHeight;
            }
            return lines.size() * lineHeight;
        }

        /** 键值段落 */
        void block(String key, String value, float size, Color color)
        {
            float keyW = textWidth(font, key, size);
            float gap = 1f * MM;
            float valW = Math.max(20f * MM, width - keyW - gap);
            float x = left;
            float y = cursor - size;
            if (cs != null)
            {
                try
                {
                    cs.beginText();
                    cs.setFont(font, size);
                    cs.setNonStrokingColor(C_BLACK);
                    cs.setStrokingColor(C_BLACK);
                    cs.setRenderingMode(RenderingMode.FILL_STROKE);
                    cs.setLineWidth(Math.max(0.15f, size * 0.035f));
                    cs.newLineAtOffset(x, y);
                    cs.showText(key);
                    cs.endText();
                }
                catch (IOException e)
                {
                    // ignore
                }
            }
            // 值使用悬挂缩进
            float savedLeft = left;
            float savedWidth = width;
            left = left + keyW + gap;
            width = valW;
            drawText(value, font, size, color, valW, left, false);
            left = savedLeft;
            width = savedWidth;
        }

        static List<String> wrap(String text, PDFont font, float size, float maxWidth)
        {
            List<String> lines = new ArrayList<>();
            if (text == null || text.isEmpty())
            {
                return lines;
            }
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < text.length(); i++)
            {
                char c = text.charAt(i);
                if (c == '\n')
                {
                    lines.add(line.toString());
                    line.setLength(0);
                    continue;
                }
                String candidate = line.toString() + c;
                if (textWidth(font, candidate, size) > maxWidth && line.length() > 0)
                {
                    lines.add(line.toString());
                    line.setLength(0);
                    line.append(c);
                }
                else
                {
                    line.append(c);
                }
            }
            if (line.length() > 0)
            {
                lines.add(line.toString());
            }
            return lines;
        }
    }
}
