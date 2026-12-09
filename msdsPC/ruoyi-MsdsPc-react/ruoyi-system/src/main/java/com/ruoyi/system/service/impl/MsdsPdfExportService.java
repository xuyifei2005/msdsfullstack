package com.ruoyi.system.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.itextpdf.io.font.FontProgram;
import com.itextpdf.io.font.FontProgramFactory;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.AreaBreak;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.AreaBreakType;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.layout.properties.VerticalAlignment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.MsdsComponent;
import com.ruoyi.system.domain.MsdsDisposal;
import com.ruoyi.system.domain.MsdsEcological;
import com.ruoyi.system.domain.MsdsExposureControl;
import com.ruoyi.system.domain.MsdsFireFighting;
import com.ruoyi.system.domain.MsdsFirstAid;
import com.ruoyi.system.domain.MsdsHandlingStorage;
import com.ruoyi.system.domain.MsdsHazard;
import com.ruoyi.system.domain.MsdsLabelElement;
import com.ruoyi.system.domain.MsdsLeakResponse;
import com.ruoyi.system.domain.MsdsMain;
import com.ruoyi.system.domain.MsdsOtherInfo;
import com.ruoyi.system.domain.MsdsPhysicalChemical;
import com.ruoyi.system.domain.MsdsRegulatory;
import com.ruoyi.system.domain.MsdsStabilityReactivity;
import com.ruoyi.system.domain.MsdsToxicological;
import com.ruoyi.system.domain.MsdsTransportation;
import com.ruoyi.system.mapper.MsdsComponentMapper;
import com.ruoyi.system.mapper.MsdsDisposalMapper;
import com.ruoyi.system.mapper.MsdsEcologicalMapper;
import com.ruoyi.system.mapper.MsdsExposureControlMapper;
import com.ruoyi.system.mapper.MsdsFireFightingMapper;
import com.ruoyi.system.mapper.MsdsFirstAidMapper;
import com.ruoyi.system.mapper.MsdsHandlingStorageMapper;
import com.ruoyi.system.mapper.MsdsHazardMapper;
import com.ruoyi.system.mapper.MsdsLabelElementMapper;
import com.ruoyi.system.mapper.MsdsLeakResponseMapper;
import com.ruoyi.system.mapper.MsdsMainMapper;
import com.ruoyi.system.mapper.MsdsOtherInfoMapper;
import com.ruoyi.system.mapper.MsdsPhysicalChemicalMapper;
import com.ruoyi.system.mapper.MsdsRegulatoryMapper;
import com.ruoyi.system.mapper.MsdsStabilityReactivityMapper;
import com.ruoyi.system.mapper.MsdsToxicologicalMapper;
import com.ruoyi.system.mapper.MsdsTransportationMapper;

/**
 * MSDS 完整版 PDF 生成器
 * <p>
 * 按 GB/T 16483-2008《化学品安全技术说明书 内容和项目顺序》的 16 个部分输出，
 * 数据全部来自数据库真实记录（主表 + 15 张章节子表），不填任何占位内容。
 * <p>
 * 中文字体：优先使用内嵌的 Noto Sans SC 可变字体（ruoyi-system/src/main/resources/fonts/NotoSansSC-VF.ttf），
 * 保证在任何阅读器里都能正常显示中文；缺失时退回 iText 的 CJK 字体（font-asian）。
 *
 * @author ruoyi
 */
@Service
public class MsdsPdfExportService
{
    private static final Logger logger = LoggerFactory.getLogger(MsdsPdfExportService.class);

    /** 章节标题底色 */
    private static final Color SECTION_COLOR = new DeviceRgb(27, 79, 140);
    /** 表格标签列底色 */
    private static final Color LABEL_COLOR = new DeviceRgb(240, 243, 248);
    /** 表格线颜色 */
    private static final Color BORDER_COLOR = new DeviceRgb(170, 178, 190);

    /** JSON 解析器（解析 GHS 法规要素的 JSON 结构） */
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    /**
     * 库里用于表示「这一项没有数据」的占位文本。
     * <p>
     * 数据集里大量字段的值本身就是字符串「无资料」，跨表兜底时必须跳过这些占位值，
     * 否则兜底逻辑会被占位符顶掉。
     */
    private static final Set<String> PLACEHOLDERS = new HashSet<>(Arrays.asList(
            "无资料", "暂无", "未知", "不详", "待补充", "未填写", "没有", "无内容",
            "暂无数据", "无", "-", "—", "/", "NA", "N/A", "null", "NULL", "略", "不适用"));

    /** GHS 象形图代码 → 中文名 */
    private static final Map<String, String> PICTOGRAM_NAMES = new HashMap<>();

    /** 法规信息长文本里的危险性说明（H 代码） */
    private static final Pattern H_STATEMENT_PATTERN = Pattern.compile("H\\d{3}(?:\\+H\\d{3})*[（(][^）)]*[）)]");

    /** 法规信息长文本里的防范说明（P 代码） */
    private static final Pattern P_STATEMENT_PATTERN = Pattern.compile("P\\d{3}(?:\\+P\\d{3})*[（(][^）)]*[）)]");

    static
    {
        PICTOGRAM_NAMES.put("GHS01", "爆炸物");
        PICTOGRAM_NAMES.put("GHS02", "爆炸性气体");
        PICTOGRAM_NAMES.put("GHS03", "氧化性气体");
        PICTOGRAM_NAMES.put("GHS04", "燃烧气体");
        PICTOGRAM_NAMES.put("GHS05", "氧化剂");
        PICTOGRAM_NAMES.put("GHS06", "毒性");
        PICTOGRAM_NAMES.put("GHS07", "腐蚀");
        PICTOGRAM_NAMES.put("GHS08", "健康危害");
        PICTOGRAM_NAMES.put("GHS09", "环境危害");
    }

    /** 正文字体资源路径（静态 Noto Sans SC，iText 可直接内嵌） */
    private static final String FONT_RESOURCE_REGULAR = "/fonts/NotoSansSC-Regular.ttf";

    /** 标题字体资源路径 */
    private static final String FONT_RESOURCE_BOLD = "/fonts/NotoSansSC-Bold.ttf";

    /** 可变字体资源路径（iText 7.2.5 无法识别可变字体，仅作为备用） */
    private static final String FONT_RESOURCE_VARIABLE = "/fonts/NotoSansSC-VF.ttf";

    /**
     * 进程内缓存的字体程序（只解析一次）。
     * <p>
     * 注意：<b>PdfFont 不能跨 PdfDocument 复用</b>——iText 的字体子集状态挂在 PdfDocument 上，
     * 复用会导致第二个文档不再内嵌字体（PDF 体积只剩 1KB，中文在无中文字体的阅读器里变空白）。
     * 因此这里缓存解析后的 FontProgram，每次导出按文档新建 PdfFont。
     */
    private static volatile PdfFonts cachedFonts;

    @Autowired
    private MsdsMainMapper msdsMainMapper;

    @Autowired
    private MsdsHazardMapper msdsHazardMapper;

    /**
     * GHS 法规要素来源表（信号词 / 象形图 / 危险性说明 / 防范说明）。
     * <p>
     * 注意：{@code msds_hazard} 表<b>没有</b> GHS 相关列，实体里的 ghsClassification /
     * ghsLabel / ghsPictogram / hazardStatement / precautionaryStatement 等字段是无源字段，
     * 永远为 null。GHS 要素的真实数据在 {@code msds_label_element}（2845 行全覆盖）。
     */
    @Autowired
    private MsdsLabelElementMapper msdsLabelElementMapper;

    @Autowired
    private MsdsComponentMapper msdsComponentMapper;

    @Autowired
    private MsdsFirstAidMapper msdsFirstAidMapper;

    @Autowired
    private MsdsFireFightingMapper msdsFireFightingMapper;

    @Autowired
    private MsdsLeakResponseMapper msdsLeakResponseMapper;

    @Autowired
    private MsdsHandlingStorageMapper msdsHandlingStorageMapper;

    @Autowired
    private MsdsExposureControlMapper msdsExposureControlMapper;

    @Autowired
    private MsdsPhysicalChemicalMapper msdsPhysicalChemicalMapper;

    @Autowired
    private MsdsStabilityReactivityMapper msdsStabilityReactivityMapper;

    @Autowired
    private MsdsToxicologicalMapper msdsToxicologicalMapper;

    @Autowired
    private MsdsEcologicalMapper msdsEcologicalMapper;

    @Autowired
    private MsdsDisposalMapper msdsDisposalMapper;

    @Autowired
    private MsdsTransportationMapper msdsTransportationMapper;

    @Autowired
    private MsdsRegulatoryMapper msdsRegulatoryMapper;

    @Autowired
    private MsdsOtherInfoMapper msdsOtherInfoMapper;

    /**
     * 生成 MSDS 完整版 PDF 字节流
     *
     * @param msdsId MSDS 主键
     * @return PDF 字节
     */
    public byte[] buildPdf(Long msdsId)
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        writePdf(out, msdsId);
        return out.toByteArray();
    }

    /**
     * 写出 MSDS 完整版 PDF
     *
     * @param out     输出流
     * @param msdsId  MSDS 主键
     */
    public void writePdf(OutputStream out, Long msdsId)
    {
        MsdsMain main = msdsMainMapper.selectMsdsMainById(msdsId);
        if (main == null)
        {
            throw new IllegalArgumentException("未找到对应的MSDS记录，ID=" + msdsId);
        }

        PdfFonts fonts = loadChineseFonts();
        PdfFont font = fonts.newRegular();
        PdfFont bold = fonts.newBold();

        PdfWriter writer = new PdfWriter(out);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf, PageSize.A4);
        document.setMargins(38, 38, 42, 42);
        document.setFont(font);
        document.setFontSize(9.5f);

        try
        {
            writeCover(document, main, font, bold);
            writeSections(document, main, font, bold);
        }
        finally
        {
            document.close();
        }
    }

    /**
     * 封面
     */
    private void writeCover(Document document, MsdsMain main, PdfFont font, PdfFont bold)
    {
        Paragraph title = new Paragraph("化学品安全技术说明书")
                .setFontSize(22)
                .setFont(bold)
                .setTextAlignment(TextAlignment.CENTER);
        document.add(title);

        Paragraph subTitle = new Paragraph("SAFETY DATA SHEET")
                .setFontSize(12)
                .setTextAlignment(TextAlignment.CENTER)
                .setFontColor(new DeviceRgb(110, 118, 130));
        document.add(subTitle);

        document.add(new Paragraph(" "));

        Paragraph name = new Paragraph(text(main.getProductName(), font))
                .setFontSize(17)
                .setFont(bold)
                .setTextAlignment(TextAlignment.CENTER);
        document.add(name);

        String englishName = text(main.getProductEnglishName(), font);
        if (StringUtils.isNotEmpty(englishName))
        {
            document.add(new Paragraph(englishName)
                    .setFontSize(11)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontColor(new DeviceRgb(90, 98, 110)));
        }

        document.add(new Paragraph(" "));

        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
        String[][] coverRows = new String[][] {
            { "MSDS 编号", text(main.getMsdsCode(), font) },
            { "CAS 登记号", text(main.getCasNumber(), font) },
            { "分子式", text(main.getMolecularFormula(), font) },
            { "分子量", text(main.getMolecularWeight(), font) },
            { "版本号", text(main.getVersion(), font) },
            { "修订日期", main.getRevisionDate() != null ? df.format(main.getRevisionDate()) : "" },
            { "供应商 / 生产企业", text(main.getCompanyName(), font) },
            { "联系电话", text(main.getContactPhone(), font) },
            { "应急电话", text(main.getEmergencyPhone(), font) },
            { "本件生成时间", new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date()) }
        };
        addFieldTable(document, coverRows, font, bold);

        document.add(new Paragraph(" "));
        document.add(new Paragraph("本化学品安全技术说明书依据 GB/T 16483-2008《化学品安全技术说明书 内容和项目顺序》编制，"
                + "全部内容取自该化学品的原始档案记录，共 16 个部分。")
                .setFontSize(8.5f)
                .setFontColor(new DeviceRgb(110, 118, 130)));

        // 封面后强制分页
        document.add(new AreaBreak(AreaBreakType.NEXT_PAGE));
    }

    /**
     * 16 个部分正文
     */
    private void writeSections(Document document, MsdsMain main, PdfFont font, PdfFont bold)
    {
        MsdsHazard hazard = msdsHazardMapper.selectMsdsHazardByMsdsId(main.getId());
        List<MsdsComponent> components = msdsComponentMapper.selectMsdsComponentByMsdsId(main.getId());
        MsdsLabelElement labelElement = msdsLabelElementMapper.selectMsdsLabelElementByMsdsId(main.getId());
        MsdsFirstAid firstAid = msdsFirstAidMapper.selectMsdsFirstAidByMsdsId(main.getId());
        MsdsFireFighting fireFighting = msdsFireFightingMapper.selectMsdsFireFightingByMsdsId(main.getId());
        MsdsLeakResponse leak = msdsLeakResponseMapper.selectMsdsLeakResponseByMsdsId(main.getId());
        MsdsHandlingStorage handling = msdsHandlingStorageMapper.selectMsdsHandlingStorageByMsdsId(main.getId());
        MsdsExposureControl exposure = msdsExposureControlMapper.selectMsdsExposureControlByMsdsId(main.getId());
        MsdsPhysicalChemical physical = msdsPhysicalChemicalMapper.selectMsdsPhysicalChemicalByMsdsId(main.getId());
        MsdsStabilityReactivity stability = msdsStabilityReactivityMapper.selectMsdsStabilityReactivityByMsdsId(main.getId());
        MsdsToxicological toxicological = msdsToxicologicalMapper.selectMsdsToxicologicalByMsdsId(main.getId());
        MsdsEcological ecological = msdsEcologicalMapper.selectMsdsEcologicalByMsdsId(main.getId());
        MsdsDisposal disposal = msdsDisposalMapper.selectMsdsDisposalByMsdsId(main.getId());
        MsdsTransportation transportation = msdsTransportationMapper.selectMsdsTransportationByMsdsId(main.getId());
        MsdsRegulatory regulatory = msdsRegulatoryMapper.selectMsdsRegulatoryByMsdsId(main.getId());
        MsdsOtherInfo otherInfo = msdsOtherInfoMapper.selectMsdsOtherInfoByMsdsId(main.getId());

        // ---- GHS 法规要素（真实来源：msds_label_element）----
        String signalWord = signalWordText(labelElement == null ? null : labelElement.getSignalWord());
        String pictograms = pictogramText(labelElement == null ? null : labelElement.getPictogramCodes());
        String ghsStatements = joinLines(jsonArray(labelElement == null ? null : labelElement.getHazardStatements()));
        String precautionJson = labelElement == null ? null : labelElement.getPrecautionaryStatements();
        String ghsLabels = StringUtils.isNotEmpty(signalWord) && StringUtils.isNotEmpty(pictograms)
                ? signalWord + "；" + pictograms
                : firstNonEmpty(signalWord, pictograms);
        // 法规信息长文本中的 H / P 语句（GB/T 的「危险性说明」「防范说明」）
        String regulatoryText = regulatory == null ? null : regulatory.getRegulatoryInfo();
        String hazardStatements = matchStatements(regulatoryText, H_STATEMENT_PATTERN);
        String precautionaryStatements = matchStatements(regulatoryText, P_STATEMENT_PATTERN);
        // 危险性分类拆分：物理 / 健康 / 环境 / 其他
        String[] hazardGroups = splitHazardGroups(ghsStatements);

        // 第 1 部分：化学品及企业标识
        addSection(document, bold, "第一部分", "化学品及企业标识");
        addFieldTable(document, new String[][] {
            { "化学品中文名称", text(main.getProductName(), font) },
            { "化学品英文名称", text(main.getProductEnglishName(), font) },
            { "化学品别名", text(main.getProductAlias(), font) },
            { "分子式", text(main.getMolecularFormula(), font) },
            { "分子量", text(main.getMolecularWeight(), font) },
            { "CAS 登记号", text(main.getCasNumber(), font) },
            { "MSDS 编号", text(main.getMsdsCode(), font) },
            { "EINECS 号", text(regulatory == null ? null : regulatory.getEinecsNumber(), font) },
            { "RTECS 号", text(toxicological == null ? null : toxicological.getRtecs(), font) },
            { "UN 编号", text(main.getUnNumber() != null ? main.getUnNumber() : (transportation == null ? null : transportation.getUnNumber()), font) },
            { "危险货物编号", text(main.getDangerousGoodsNumber() != null ? main.getDangerousGoodsNumber() : (transportation == null ? null : transportation.getDangerousGoodsNumber()), font) },
            { "供应商 / 生产企业名称", text(main.getCompanyName(), font) },
            { "供应商地址", text(main.getCompanyAddress(), font) },
            { "邮政编码", text(main.getZipCode(), font) },
            { "联系电话", text(main.getContactPhone(), font) },
            { "传真号码", text(main.getFaxNumber(), font) },
            { "电子邮箱", text(main.getEmail(), font) },
            { "应急电话", text(main.getEmergencyPhone(), font) },
            { "推荐用途", text(main.getRecommendedUsage(), font) },
            { "限制用途", text(main.getRestrictedUsage(), font) },
            { "版本号", text(main.getVersion(), font) },
            { "修订日期", main.getRevisionDate() != null ? new SimpleDateFormat("yyyy-MM-dd").format(main.getRevisionDate()) : "" },
            { "生效日期", main.getEffectiveDate() != null ? new SimpleDateFormat("yyyy-MM-dd").format(main.getEffectiveDate()) : "" },
            { "编制部门", text(otherInfo == null ? null : otherInfo.getFormFillDepartment(), font) },
            { "编制人", text(otherInfo == null ? null : otherInfo.getFormFillPerson(), font) }
        }, font, bold);

        // 第 2 部分：危险性概述
        addSection(document, bold, "第二部分", "危险性概述");
        addFieldTable(document, new String[][] {
            { "紧急情况概述", text(hazard == null ? null : hazard.getEmergencyOverview(), font) },
            { "物理状态", text(hazard == null ? null : hazard.getPhysicalState(), font) },
            { "气味", text(hazard == null ? null : hazard.getOdor(), font) },
            { "颜色", text(hazard == null ? null : hazard.getColor(), font) },
            { "警示词", text(signalWord, font) },
            { "危险性类别", text(hazard == null ? null : hazard.getHazardCategory(), font) },
            { "GHS 危险性类别", text(ghsStatements, font) },
            { "GHS 标签要素", text(ghsLabels, font) },
            { "象形图", text(pictograms, font) },
            { "危险性说明", text(firstNonEmpty(hazardStatements, ghsStatements), font) },
            { "防范说明", text(firstNonEmpty(precautionaryStatements, precautionAll(precautionJson)), font) },
            { "危险性概述", text(hazard == null ? null : hazard.getHazardDescription(), font) },
            { "侵入途径", text(hazard == null ? null : hazard.getExposureRoutes(), font) },
            { "健康危害", text(hazard == null ? null : healthHazard(hazard), font) },
            { "环境危害", text(hazard == null ? null : environmentalHazard(hazard), font) },
            { "燃爆危险", text(hazard == null ? null : hazard.getFireExplosionHazards(), font) },
            { "物理危害", text(hazardGroups[0], font) },
            { "其他危害", text(hazardGroups[3], font) },
            { "预防措施", text(firstNonEmpty(hazard == null ? null : hazard.getPreventionMeasures(), joinLines(jsonSection(precautionJson, "prevention"))), font) },
            { "响应措施", text(firstNonEmpty(hazard == null ? null : hazard.getResponseMeasures(), joinLines(jsonSection(precautionJson, "response"))), font) },
            { "储存措施", text(firstNonEmpty(hazard == null ? null : hazard.getStorageMeasures(), joinLines(jsonSection(precautionJson, "storage"))), font) },
            { "处置措施", text(firstNonEmpty(hazard == null ? null : hazard.getDisposalMeasures(), joinLines(jsonSection(precautionJson, "disposal"))), font) }
        }, font, bold);

        // 第 3 部分：成分 / 组成信息
        addSection(document, bold, "第三部分", "成分 / 组成信息");
        addComponentTable(document, components, font, bold);

        // 第 4 部分：急救措施
        addSection(document, bold, "第四部分", "急救措施");
        addFieldTable(document, new String[][] {
            { "皮肤接触", text(firstAid == null ? null : firstAid.getSkinContact(), font) },
            { "眼睛接触", text(firstAid == null ? null : firstAid.getEyeContact(), font) },
            { "吸入", text(firstAid == null ? null : firstAid.getInhalation(), font) },
            { "食入", text(firstAid == null ? null : firstAid.getIngestion(), font) },
            { "急救注意事项", text(firstAid == null ? null : firstAid.getGeneralNotes(), font) },
            { "症状和体征", text(firstAid == null ? null : firstAid.getSymptomsEffects(), font) },
            { "及时就医", text(firstAid == null ? null : firstAid.getImmediateMedicalAttention(), font) },
            { "解毒剂", text(firstAid == null ? null : firstAid.getAntidoteTreatment(), font) }
        }, font, bold);

        // 第 5 部分：消防措施
        addSection(document, bold, "第五部分", "消防措施");
        addFieldTable(document, new String[][] {
            { "危险特性", text(fireFighting == null ? null : fireFighting.getHazardCharacteristics(), font) },
            { "有害燃烧产物", text(fireFighting == null ? null : fireFighting.getHarmfulCombustionProducts(), font) },
            { "适宜灭火剂", text(firstNonEmpty(fireFighting == null ? null : fireFighting.getSuitableExtinguishingMedia(), labelElement == null ? null : labelElement.getFireFightingNote()), font) },
            { "不适宜灭火剂", text(fireFighting == null ? null : fireFighting.getUnsuitableExtinguishingMedia(), font) },
            { "消防装备", text(fireFighting == null ? null : fireFighting.getFireFightingEquipment(), font) },
            { "灭火方法", text(fireFighting == null ? null : fireFighting.getFireFightingProcedures(), font) },
            { "闪点", text(firstNonEmpty(fireFighting == null ? null : fireFighting.getFlashPoint(), physical == null ? null : physical.getFlashPoint()), font) },
            { "自燃温度", text(firstNonEmpty(fireFighting == null ? null : fireFighting.getAutoignitionTemperature(), physical == null ? null : physical.getAutoignitionTemperature(), physical == null ? null : physical.getIgnitionTemperature()), font) },
            { "燃烧极限", text(firstNonEmpty(fireFighting == null ? null : fireFighting.getFlammabilityLimits(), explosionLimits(physical)), font) },
            { "火灾危险分级", text(fireFighting == null ? null : fireFighting.getFireRiskClassification(), font) }
        }, font, bold);

        // 第 6 部分：泄漏应急处理
        addSection(document, bold, "第六部分", "泄漏应急处理");
        addFieldTable(document, new String[][] {
            { "人员应急处理", text(leak == null ? null : leak.getPersonalPrecautions(), font) },
            { "环境应急处理", text(leak == null ? null : leak.getEnvironmentalPrecautions(), font) },
            { "泄漏物清理", text(leak == null ? null : leak.getContainmentCleanup(), font) },
            { "应急处理程序", text(leak == null ? null : leak.getEmergencyProcedures(), font) },
            { "消除方法", text(leak == null ? null : leak.getEliminationMethods(), font) },
            { "所需器材", text(leak == null ? null : leak.getEquipmentMaterials(), font) },
            { "防止二次污染", text(leak == null ? null : leak.getPreventSecondaryHazards(), font) }
        }, font, bold);

        // 第 7 部分：操作处置与储存
        addSection(document, bold, "第七部分", "操作处置与储存");
        addFieldTable(document, new String[][] {
            { "操作处置注意事项", text(handling == null ? null : handling.getHandlingPrecautions(), font) },
            { "储存注意事项", text(handling == null ? null : handling.getStoragePrecautions(), font) },
            { "适宜储存温度", text(handling == null ? null : handling.getOptimalTemperature(), font) },
            { "储存温度范围", text(handling == null ? null : handling.getTemperatureRange(), font) },
            { "湿度要求", text(handling == null ? null : handling.getHumidityRequirements(), font) },
            { "储存容器", text(handling == null ? null : handling.getStorageContainer(), font) },
            { "不相容物质", text(handling == null ? null : handling.getIncompatibleMaterials(), font) },
            { "储存区域要求", text(handling == null ? null : handling.getStorageAreaRequirements(), font) },
            { "保质期", text(handling == null ? null : handling.getShelfLife(), font) }
        }, font, bold);

        // 第 8 部分：接触控制 / 个体防护
        addSection(document, bold, "第八部分", "接触控制 / 个体防护");
        addFieldTable(document, new String[][] {
            { "职业接触限值（中国 MAC）", text(exposure == null ? null : exposure.getChinaMac(), font) },
            { "职业接触限值（美国 TLV-TWA）", text(exposure == null ? null : exposure.getUsaTlvTwa(), font) },
            { "职业接触限值（美国 TLV-STEL）", text(exposure == null ? null : exposure.getUsaTlvStel(), font) },
            { "职业接触限值（前苏联 MAC）", text(exposure == null ? null : exposure.getFormerSovietMac(), font) },
            { "最高容许浓度（TLV-TN）", text(exposure == null ? null : exposure.getTlvTn(), font) },
            { "最高容许浓度（TLV-WN）", text(exposure == null ? null : exposure.getTlvWn(), font) },
            { "监测方法", text(exposure == null ? null : exposure.getMonitoringMethod(), font) },
            { "工程控制", text(exposure == null ? null : exposure.getEngineeringControls(), font) },
            { "呼吸系统防护", text(exposure == null ? null : exposure.getRespiratoryProtection(), font) },
            { "眼睛防护", text(exposure == null ? null : exposure.getEyeProtection(), font) },
            { "身体防护", text(exposure == null ? null : exposure.getBodyProtection(), font) },
            { "手部防护", text(exposure == null ? null : exposure.getHandProtection(), font) },
            { "其他防护", text(exposure == null ? null : exposure.getOtherProtection(), font) },
            { "卫生措施", text(exposure == null ? null : exposure.getHygieneMeasures(), font) }
        }, font, bold);

        // 第 9 部分：理化特性
        addSection(document, bold, "第九部分", "理化特性");
        addFieldTable(document, new String[][] {
            { "外观与性状", text(physical == null ? null : physical.getAppearance(), font) },
            { "气味", text(physical == null ? null : physical.getOdor(), font) },
            { "嗅觉阈值", text(physical == null ? null : physical.getOdorThreshold(), font) },
            { "pH 值", text(physical == null ? null : physical.getPhValue(), font) },
            { "pH 值（浓度）", text(physical == null ? null : physical.getPhConcentration(), font) },
            { "熔点", text(physical == null ? null : physical.getMeltingPoint(), font) },
            { "沸点", text(physical == null ? null : physical.getBoilingPoint(), font) },
            { "相对密度", text(physical == null ? null : physical.getRelativeDensity(), font) },
            { "相对蒸气密度", text(physical == null ? null : physical.getVaporDensity(), font) },
            { "饱和蒸气压", text(physical == null ? null : physical.getVaporPressure(), font) },
            { "蒸气压力温度", text(physical == null ? null : physical.getVaporPressureTemp(), font) },
            { "溶解性", text(physical == null ? null : physical.getSolubility(), font) },
            { "水溶性", text(physical == null ? null : physical.getWaterSolubility(), font) },
            { "黏度", text(physical == null ? null : physical.getViscosity(), font) },
            { "分配系数", text(physical == null ? null : physical.getPartitionCoefficient(), font) },
            { "分解温度", text(physical == null ? null : physical.getDecompositionTemperature(), font) },
            { "分子式", text(physical == null ? null : physical.getMolecularFormula(), font) },
            { "主要成分", text(physical == null ? null : physical.getMainComponents(), font) },
            { "临界温度", text(physical == null ? null : physical.getCriticalTemperature(), font) },
            { "自燃温度", text(firstNonEmpty(physical == null ? null : physical.getAutoignitionTemperature(), physical == null ? null : physical.getIgnitionTemperature()), font) },
            { "可燃性", text(physical == null ? null : physical.getFlammability(), font) },
            { "分子量", text(physical == null ? null : physical.getMolecularWeight(), font) },
            { "燃烧热", text(physical == null ? null : physical.getHeatOfCombustion(), font) },
            { "临界压力", text(physical == null ? null : physical.getCriticalPressure(), font) },
            { "主要用途", text(physical == null ? null : physical.getMainUsage(), font) },
            { "其它理化特性", text(physical == null ? null : physical.getOtherProperties(), font) }
        }, font, bold);

        // 第 10 部分：稳定性和反应性
        addSection(document, bold, "第十部分", "稳定性和反应性");
        addFieldTable(document, new String[][] {
            { "稳定性", text(stability == null ? null : stability.getStability(), font) },
            { "反应性", text(stability == null ? null : stability.getReactivity(), font) },
            { "禁配物", text(stability == null ? null : stability.getIncompatibleSubstances(), font) },
            { "应避免接触的条件", text(stability == null ? null : stability.getConditionsToAvoid(), font) },
            { "危险反应", text(stability == null ? null : stability.getHazardousReactions(), font) },
            { "聚合危害", text(stability == null ? null : stability.getPolymerizationHazard(), font) },
            { "聚合反应条件", text(stability == null ? null : stability.getPolymerizationConditions(), font) },
            { "分解产物", text(stability == null ? null : stability.getDecompositionProducts(), font) },
            { "分解条件", text(stability == null ? null : stability.getDecompositionConditions(), font) }
        }, font, bold);

        // 第 11 部分：毒理学信息
        addSection(document, bold, "第十一部分", "毒理学信息");
        addFieldTable(document, new String[][] {
            { "急性毒性", text(toxicological == null ? null : toxicological.getAcuteToxicity(), font) },
            { "LD50 经口", text(toxicological == null ? null : toxicological.getLd50Oral(), font) },
            { "LD50 经皮", text(toxicological == null ? null : toxicological.getLd50Dermal(), font) },
            { "LC50 吸入", text(toxicological == null ? null : toxicological.getLc50Inhalation(), font) },
            { "亚急性 / 慢性毒性", text(toxicological == null ? null : toxicological.getSubacuteChronic(), font) },
            { "皮肤刺激 / 腐蚀", text(toxicological == null ? null : toxicological.getSkinIrritation(), font) },
            { "眼刺激 / 腐蚀", text(toxicological == null ? null : toxicological.getEyeIrritation(), font) },
            { "呼吸刺激 / 腐蚀", text(toxicological == null ? null : toxicological.getRespiratoryIrritation(), font) },
            { "致敏性", text(toxicological == null ? null : toxicological.getSensitization(), font) },
            { "致突变性", text(toxicological == null ? null : toxicological.getMutagenicity(), font) },
            { "致畸性", text(toxicological == null ? null : toxicological.getTeratogenicity(), font) },
            { "生殖毒性", text(toxicological == null ? null : toxicological.getReproductiveToxicity(), font) },
            { "致癌性", text(toxicological == null ? null : toxicological.getCarcinogenicity(), font) },
            { "致癌性分类", text(toxicological == null ? null : toxicological.getCarcinogenClassification(), font) },
            { "特定目标器官毒性", text(toxicological == null ? null : toxicological.getSpecificTargetOrgan(), font) },
            { "吸入危险", text(toxicological == null ? null : toxicological.getAspirationHazard(), font) },
            { "其他毒理信息", text(toxicological == null ? null : toxicological.getOtherToxicity(), font) },
            { "RTECS 号", text(toxicological == null ? null : toxicological.getRtecs(), font) }
        }, font, bold);

        // 第 12 部分：生态学资料
        addSection(document, bold, "第十二部分", "生态学资料");
        addFieldTable(document, new String[][] {
            { "生态毒性", text(ecological == null ? null : ecological.getEcologicalToxicity(), font) },
            { "鱼类毒性", text(ecological == null ? null : ecological.getFishToxicity(), font) },
            { "无脊椎动物毒性", text(ecological == null ? null : ecological.getInvertebrateToxicity(), font) },
            { "藻类毒性", text(ecological == null ? null : ecological.getAlgaeToxicity(), font) },
            { "细菌毒性", text(ecological == null ? null : ecological.getBacteriaToxicity(), font) },
            { "生物降解性", text(ecological == null ? null : ecological.getBiodegradability(), font) },
            { "生物降解速率", text(ecological == null ? null : ecological.getBiodegradationRate(), font) },
            { "非生物降解性", text(ecological == null ? null : ecological.getNonBiodegradability(), font) },
            { "光降解", text(ecological == null ? null : ecological.getPhotodegradation(), font) },
            { "水解", text(ecological == null ? null : ecological.getHydrolysis(), font) },
            { "生物富集性", text(ecological == null ? null : ecological.getBioaccumulation(), font) },
            { "生物浓缩系数", text(ecological == null ? null : ecological.getBioconcentrationFactor(), font) },
            { "土壤迁移性", text(ecological == null ? null : ecological.getMobilityInSoil(), font) },
            { "其它环境危害", text(ecological == null ? null : ecological.getOtherEnvironmentalEffects(), font) },
            { "消耗臭氧层潜能", text(ecological == null ? null : ecological.getOzoneDepletionPotential(), font) },
            { "全球变暖潜能", text(ecological == null ? null : ecological.getGlobalWarmingPotential(), font) }
        }, font, bold);

        // 第 13 部分：废弃处置
        addSection(document, bold, "第十三部分", "废弃处置");
        addFieldTable(document, new String[][] {
            { "废弃物性质", text(disposal == null ? null : disposal.getWasteProperties(), font) },
            { "废弃处置方法", text(disposal == null ? null : disposal.getDisposalMethod(), font) },
            { "废弃处置注意事项", text(disposal == null ? null : disposal.getDisposalPrecautions(), font) },
            { "相关法规", text(disposal == null ? null : disposal.getDisposalRegulations(), font) },
            { "容器处置", text(disposal == null ? null : disposal.getContainerDisposal(), font) },
            { "推荐处置方式", text(disposal == null ? null : disposal.getRecommendedDisposal(), font) },
            { "禁止处置方式", text(disposal == null ? null : disposal.getProhibitedDisposal(), font) },
            { "中和处置方法", text(disposal == null ? null : disposal.getNeutralizationMethod(), font) }
        }, font, bold);

        // 第 14 部分：运输信息
        addSection(document, bold, "第十四部分", "运输信息");
        addFieldTable(document, new String[][] {
            { "危险货物编号", text(transportation == null ? null : transportation.getDangerousGoodsNumber(), font) },
            { "UN 编号", text(transportation == null ? null : transportation.getUnNumber(), font) },
            { "正确运输名称", text(transportation == null ? null : transportation.getProperShippingName(), font) },
            { "运输危险类别", text(transportation == null ? null : transportation.getTransportHazardClass(), font) },
            { "包装类别", text(transportation == null ? null : transportation.getPackingGroup(), font) },
            { "包装标志", text(transportation == null ? null : transportation.getPackagingMarks(), font) },
            { "包装方法", text(transportation == null ? null : transportation.getPackagingMethod(), font) },
            { "海洋污染物", text(transportation == null ? null : yesNo(transportation.getMarinePollutant()), font) },
            { "运输批量", text(transportation == null ? null : transportation.getTransportInBulk(), font) },
            { "运输注意事项", text(transportation == null ? null : transportation.getTransportationPrecautions(), font) },
            { "应急响应指南", text(transportation == null ? null : transportation.getEmergencyResponseGuide(), font) },
            { "IMDG 规则页码", text(transportation == null ? null : transportation.getImdgRulePage(), font) }
        }, font, bold);

        // 第 15 部分：法规信息
        addSection(document, bold, "第十五部分", "法规信息");
        addFieldTable(document, new String[][] {
            { "法规信息", text(regulatory == null ? null : regulatory.getRegulatoryInfo(), font) },
            { "国内法规", text(regulatory == null ? null : regulatory.getDomesticRegulations(), font) },
            { "国际法规", text(regulatory == null ? null : regulatory.getInternationalRegulations(), font) },
            { "中国危险化学品", text(regulatory == null ? null : yesNo(regulatory.getChinaDangerousChemicals()), font) },
            { "中国管制化学品", text(regulatory == null ? null : yesNo(regulatory.getChinaControlledChemicals()), font) },
            { "REACH 注册情况", text(regulatory == null ? null : regulatory.getReachRegistration(), font) },
            { "TSCA 清单", text(regulatory == null ? null : yesNo(regulatory.getTscaInventory()), font) },
            { "EINECS 号", text(regulatory == null ? null : regulatory.getEinecsNumber(), font) },
            { "禁用 / 限用情况", text(regulatory == null ? null : regulatory.getProhibitedRestricted(), font) },
            { "特殊规定", text(regulatory == null ? null : regulatory.getSpecialProvisions(), font) }
        }, font, bold);

        // 第 16 部分：其他信息
        addSection(document, bold, "第十六部分", "其他信息");
        addFieldTable(document, new String[][] {
            { "参考文献", text(otherInfo == null ? null : otherInfo.getReferences(), font) },
            { "数据来源", text(otherInfo == null ? null : otherInfo.getDataSources(), font) },
            { "填表时间", otherInfo != null && otherInfo.getFormFillTime() != null ? new SimpleDateFormat("yyyy-MM-dd").format(otherInfo.getFormFillTime()) : "" },
            { "填表部门", text(otherInfo == null ? null : otherInfo.getFormFillDepartment(), font) },
            { "填表人", text(otherInfo == null ? null : otherInfo.getFormFillPerson(), font) },
            { "数据审核单位", text(otherInfo == null ? null : otherInfo.getDataAuditUnit(), font) },
            { "数据审核人", text(otherInfo == null ? null : otherInfo.getDataAuditPerson(), font) },
            { "技术审核人", text(otherInfo == null ? null : otherInfo.getTechnicalReviewPerson(), font) },
            { "修改说明", text(otherInfo == null ? null : otherInfo.getModificationNotes(), font) },
            { "培训要求", text(otherInfo == null ? null : otherInfo.getTrainingRequirements(), font) },
            { "补充信息", text(otherInfo == null ? null : otherInfo.getAdditionalInformation(), font) },
            { "免责声明", text(otherInfo == null ? null : otherInfo.getDisclaimer(), font) }
        }, font, bold);
    }

    /**
     * 章节标题条
     */
    private void addSection(Document document, PdfFont bold, String index, String title)
    {
        Paragraph heading = new Paragraph(index + "  " + title)
                .setFontSize(12.5f)
                .setFont(bold)
                .setFontColor(ColorConstants.WHITE);
        Cell cell = new Cell().add(heading).setBackgroundColor(SECTION_COLOR).setPadding(5f);
        Table table = new Table(UnitValue.createPercentArray(new float[]{100})).useAllAvailableWidth();
        table.addCell(cell);
        document.add(table);
        document.add(new Paragraph(" ").setFontSize(3f));
    }

    /**
     * 键值型字段表格（值为空时显示「无资料」）
     */
    private void addFieldTable(Document document, String[][] rows, PdfFont font, PdfFont bold)
    {
        Table table = new Table(UnitValue.createPercentArray(new float[]{28, 72}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 0.5f));
        for (String[] row : rows)
        {
            if (row == null || row.length < 2)
            {
                continue;
            }
            String label = row[0] == null ? "" : row[0];
            String value = (row[1] == null || row[1].trim().isEmpty()) ? "无资料" : row[1];
            Cell labelCell = new Cell().add(new Paragraph(label).setFont(bold))
                    .setBackgroundColor(LABEL_COLOR)
                    .setVerticalAlignment(VerticalAlignment.MIDDLE)
                    .setPadding(3.5f);
            Cell valueCell = new Cell().add(new Paragraph(value))
                    .setVerticalAlignment(VerticalAlignment.MIDDLE)
                    .setPadding(3.5f);
            table.addCell(labelCell);
            table.addCell(valueCell);
        }
        document.add(table);
        document.add(new Paragraph(" ").setFontSize(3f));
    }

    /**
     * 成分表
     */
    private void addComponentTable(Document document, List<MsdsComponent> components, PdfFont font, PdfFont bold)
    {
        if (components == null || components.isEmpty())
        {
            document.add(new Paragraph("本化学品未登记成分信息。"));
            document.add(new Paragraph(" ").setFontSize(3f));
            return;
        }

        Table table = new Table(UnitValue.createPercentArray(new float[]{19, 16, 13, 10, 13, 9, 20}))
                .useAllAvailableWidth()
                .setBorder(new SolidBorder(BORDER_COLOR, 0.5f));
        String[] headers = { "成分名称", "成分英文名称", "CAS 号", "含量", "分子式", "分子量", "危险性分类" };
        for (String header : headers)
        {
            table.addCell(new Cell().add(new Paragraph(header).setFont(bold))
                    .setBackgroundColor(LABEL_COLOR)
                    .setTextAlignment(TextAlignment.CENTER));
        }
        for (MsdsComponent component : components)
        {
            table.addCell(new Cell().add(new Paragraph(text(component.getComponentName(), font))));
            table.addCell(new Cell().add(new Paragraph(text(component.getComponentEnglishName(), font))));
            table.addCell(new Cell().add(new Paragraph(text(component.getCasNumber(), font))));
            table.addCell(new Cell().add(new Paragraph(text(contentRange(component), font))));
            table.addCell(new Cell().add(new Paragraph(text(component.getMolecularFormula(), font))));
            table.addCell(new Cell().add(new Paragraph(text(weightOf(component), font))));
            table.addCell(new Cell().add(new Paragraph(text(component.getHazardLevel(), font))));
        }
        document.add(table);
        document.add(new Paragraph(" ").setFontSize(3f));
    }

    /**
     * 成分含量范围
     */
    private String contentRange(MsdsComponent component)
    {
        if (StringUtils.isNotEmpty(component.getComponentContent()))
        {
            return component.getComponentContent();
        }
        BigDecimal min = component.getContentMin();
        BigDecimal max = component.getContentMax();
        if (min != null && max != null)
        {
            return min.toPlainString() + "% ~ " + max.toPlainString() + "%";
        }
        if (min != null)
        {
            return "≥ " + min.toPlainString() + "%";
        }
        if (max != null)
        {
            return "≤ " + max.toPlainString() + "%";
        }
        return "";
    }

    /**
     * 成分分子量
     */
    private String weightOf(MsdsComponent component)
    {
        BigDecimal weight = component.getMolecularWeight();
        return weight == null ? "" : weight.toPlainString();
    }

    /**
     * 健康危害（GHS 字段优先，回落到旧字段）
     */
    private String healthHazard(MsdsHazard hazard)
    {
        if (hazard == null)
        {
            return "";
        }
        return StringUtils.isNotEmpty(hazard.getHealthHazard()) ? hazard.getHealthHazard() : hazard.getHealthHazards();
    }

    /**
     * 环境危害（GHS 字段优先，回落到旧字段）
     */
    private String environmentalHazard(MsdsHazard hazard)
    {
        if (hazard == null)
        {
            return "";
        }
        return StringUtils.isNotEmpty(hazard.getEnvironmentalHazard()) ? hazard.getEnvironmentalHazard() : hazard.getEnvironmentalHazards();
    }

    /**
     * 0/1 字段转中文
     */
    private String yesNo(Integer value)
    {
        if (value == null)
        {
            return "";
        }
        return value == 1 ? "是" : "否";
    }

    /**
     * 取值并做字体字形过滤（避免个别生僻字导致 PDF 写出失败）
     */
    private String text(String raw, PdfFont font)
    {
        if (raw == null)
        {
            return "";
        }
        String value = raw.trim();
        if (value.isEmpty() || font == null)
        {
            return value;
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++)
        {
            char c = value.charAt(i);
            if (c == '\n' || c == '\r' || c == '\t')
            {
                sb.append(c);
                continue;
            }
            try
            {
                sb.append(font.containsGlyph(c) ? c : '?');
            }
            catch (Exception e)
            {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * 取第一个有实质内容的值（跳过库里的「无资料」等占位文本）
     *
     * @param values 候选值
     * @return 第一个有效值，全为空时返回空串
     */
    private String firstNonEmpty(String... values)
    {
        if (values == null)
        {
            return "";
        }
        for (String value : values)
        {
            if (!isPlaceholder(value))
            {
                return value.trim();
            }
        }
        return "";
    }

    /**
     * 判断是否占位文本（库里存的就是「无资料」这类字面量时按无数据处理）
     */
    private boolean isPlaceholder(String value)
    {
        if (value == null)
        {
            return true;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() || PLACEHOLDERS.contains(trimmed);
    }

    /**
     * 信号词代码转中文（danger / warning / notice / none）
     */
    private String signalWordText(String code)
    {
        if (code == null)
        {
            return "";
        }
        switch (code.trim().toLowerCase())
        {
            case "danger":
                return "危险";
            case "warning":
                return "警告";
            case "notice":
                return "注意";
            case "none":
                return "无";
            default:
                return code.trim();
        }
    }

    /**
     * GHS 象形图代码转中文说明
     */
    private String pictogramText(String codes)
    {
        if (codes == null)
        {
            return "";
        }
        List<String> names = new ArrayList<>();
        for (String code : codes.split("[,，;；\\s]+"))
        {
            String key = code.trim().toUpperCase();
            if (key.isEmpty())
            {
                continue;
            }
            String name = PICTOGRAM_NAMES.get(key);
            names.add(name == null ? key : key + "（" + name + "）");
        }
        return String.join("、", names);
    }

    /**
     * 解析 JSON 数组为文本行（忽略占位值）
     */
    private List<String> jsonArray(String json)
    {
        List<String> items = new ArrayList<>();
        if (json == null || json.trim().isEmpty())
        {
            return items;
        }
        try
        {
            JsonNode node = JSON_MAPPER.readTree(json);
            if (node != null && node.isArray())
            {
                for (JsonNode child : node)
                {
                    String value = child.isTextual() ? child.asText() : child.toString();
                    if (!isPlaceholder(value))
                    {
                        items.add(value.trim());
                    }
                }
            }
        }
        catch (Exception e)
        {
            logger.debug("解析 JSON 数组失败：{}", json);
        }
        return items;
    }

    /**
     * 解析 JSON 对象中某个键下的数组（忽略占位值）
     */
    private List<String> jsonSection(String json, String key)
    {
        List<String> items = new ArrayList<>();
        if (json == null || json.trim().isEmpty())
        {
            return items;
        }
        try
        {
            JsonNode node = JSON_MAPPER.readTree(json);
            if (node != null && node.isObject())
            {
                JsonNode child = node.get(key);
                if (child != null && child.isArray())
                {
                    for (JsonNode item : child)
                    {
                        String value = item.isTextual() ? item.asText() : item.toString();
                        if (!isPlaceholder(value))
                        {
                            items.add(value.trim());
                        }
                    }
                }
            }
        }
        catch (Exception e)
        {
            logger.debug("解析 JSON 段失败：{}", key);
        }
        return items;
    }

    /**
     * 多行文本拼接
     */
    private String joinLines(List<String> items)
    {
        return (items == null || items.isEmpty()) ? "" : String.join("\n", items);
    }

    /**
     * 防范说明全量：预防 / 响应 / 储存 / 处置 四段
     */
    private String precautionAll(String json)
    {
        List<String> items = new ArrayList<>();
        appendSection(items, json, "prevention", "预防措施");
        appendSection(items, json, "response", "应急响应");
        appendSection(items, json, "storage", "储存要求");
        appendSection(items, json, "disposal", "废弃处置");
        return joinLines(items);
    }

    /**
     * 追加一个带标题的 JSON 段
     */
    private void appendSection(List<String> target, String json, String key, String title)
    {
        List<String> values = jsonSection(json, key);
        if (values.isEmpty())
        {
            return;
        }
        target.add(title + "：" + String.join("；", values));
    }

    /**
     * 从法规信息长文本里抽取 H / P 语句
     */
    private String matchStatements(String text, Pattern pattern)
    {
        if (text == null || text.trim().isEmpty())
        {
            return "";
        }
        Matcher matcher = pattern.matcher(text);
        List<String> items = new ArrayList<>();
        while (matcher.find())
        {
            String value = matcher.group().trim();
            if (!isPlaceholder(value))
            {
                items.add(value);
            }
        }
        return String.join("；", items);
    }

    /**
     * 把 GHS 危险性分类拆成 物理 / 健康 / 环境 / 其他 四组
     */
    private String[] splitHazardGroups(String statements)
    {
        String[] groups = { "", "", "", "" };
        if (statements == null || statements.trim().isEmpty())
        {
            return groups;
        }
        List<String> physical = new ArrayList<>();
        List<String> health = new ArrayList<>();
        List<String> environment = new ArrayList<>();
        List<String> other = new ArrayList<>();
        for (String item : statements.split("[、,，;；\\n]"))
        {
            String value = item.trim();
            if (value.isEmpty())
            {
                continue;
            }
            if (value.contains("环境") || value.contains("水生"))
            {
                environment.add(value);
            }
            else if (value.contains("易燃") || value.contains("氧化") || value.contains("腐蚀")
                    || value.contains("爆炸") || value.contains("加压") || value.contains("自燃")
                    || value.contains("气体"))
            {
                physical.add(value);
            }
            else if (value.contains("毒") || value.contains("刺激") || value.contains("致癌")
                    || value.contains("致敏") || value.contains("有害") || value.contains("生育")
                    || value.contains("遗传") || value.contains("器官"))
            {
                health.add(value);
            }
            else
            {
                other.add(value);
            }
        }
        groups[0] = String.join("、", physical);
        groups[1] = String.join("、", health);
        groups[2] = String.join("、", environment);
        groups[3] = String.join("、", other);
        return groups;
    }

    /**
     * 爆炸极限（下限 ~ 上限）
     */
    private String explosionLimits(MsdsPhysicalChemical physical)
    {
        if (physical == null)
        {
            return "";
        }
        String lower = physical.getExplosiveLimitLower();
        String upper = physical.getExplosiveLimitUpper();
        boolean hasLower = !isPlaceholder(lower);
        boolean hasUpper = !isPlaceholder(upper);
        if (!hasLower && !hasUpper)
        {
            return "";
        }
        if (hasLower && hasUpper)
        {
            return lower.trim() + " ~ " + upper.trim();
        }
        return hasLower ? lower.trim() : upper.trim();
    }

    /**
     * 载入中文字体：内嵌静态 Noto Sans SC 优先，其次 iText CJK 字体，最后标准字体兜底
     * <p>
     * 注意：iText 7.2.5 无法识别**可变字体**（报 "Type of font is not recognized."），
     * 因此这里用静态 Regular / Bold 两份；PDFBox 侧（危化品标签模块）则必须用可变字体，
     * 两边资源不冲突，各取所需。
     */
    private PdfFonts loadChineseFonts()
    {
        PdfFonts fonts = cachedFonts;
        if (fonts != null)
        {
            return fonts;
        }
        synchronized (MsdsPdfExportService.class)
        {
            if (cachedFonts != null)
            {
                return cachedFonts;
            }

            FontProgram regularProgram = loadFontProgram(FONT_RESOURCE_REGULAR);
            if (regularProgram == null)
            {
                regularProgram = loadFontProgram(FONT_RESOURCE_VARIABLE);
            }
            FontProgram boldProgram = loadFontProgram(FONT_RESOURCE_BOLD);
            if (boldProgram == null)
            {
                boldProgram = regularProgram;
            }

            fonts = new PdfFonts(regularProgram, boldProgram);
            cachedFonts = fonts;
            return fonts;
        }
    }

    /**
     * 载入 classpath 内的字体资源并解析成 FontProgram（解析一次，可跨文档复用）
     */
    private FontProgram loadFontProgram(String resource)
    {
        try (InputStream in = MsdsPdfExportService.class.getResourceAsStream(resource))
        {
            if (in == null)
            {
                logger.warn("字体资源不存在：{}", resource);
                return null;
            }
            return FontProgramFactory.createFont(IOUtils.toByteArray(in));
        }
        catch (Exception e)
        {
            logger.warn("字体资源 {} 加载失败：{}", resource, e.getMessage());
            return null;
        }
    }

    /**
     * 字体组：正文 + 标题。
     * <p>
     * 这里只缓存解析后的 FontProgram，PdfFont 由每次导出按文档新建——
     * iText 的字体子集挂在 PdfDocument 上，复用同一个 PdfFont 会导致
     * 第二个文档不再内嵌字体（PDF 只剩 1KB 且中文变空白）。
     */
    private static class PdfFonts
    {
        private final FontProgram regularProgram;

        private final FontProgram boldProgram;

        PdfFonts(FontProgram regularProgram, FontProgram boldProgram)
        {
            this.regularProgram = regularProgram;
            this.boldProgram = boldProgram;
        }

        PdfFont newRegular()
        {
            return createFont(regularProgram);
        }

        PdfFont newBold()
        {
            return createFont(boldProgram);
        }

        private static PdfFont createFont(FontProgram program)
        {
            if (program != null)
            {
                return PdfFontFactory.createFont(program);
            }
            try
            {
                // 兜底：iText 内置 CJK 字体（不内嵌字形，依赖阅读器的中文字体）
                return PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H");
            }
            catch (Exception e)
            {
                logger.warn("iText CJK 字体加载失败：{}", e.getMessage());
                try
                {
                    return PdfFontFactory.createFont(StandardFonts.HELVETICA);
                }
                catch (IOException ex)
                {
                    throw new IllegalStateException("无法载入任何可用的 PDF 字体", ex);
                }
            }
        }
    }
}