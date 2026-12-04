package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.MsdsPlaceholderUtil;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.MsdsComponent;
import com.ruoyi.system.domain.MsdsDisposal;
import com.ruoyi.system.domain.MsdsFireFighting;
import com.ruoyi.system.domain.MsdsHandlingStorage;
import com.ruoyi.system.domain.MsdsHazard;
import com.ruoyi.system.domain.MsdsLabelDesign;
import com.ruoyi.system.domain.MsdsLabelDTO;
import com.ruoyi.system.domain.MsdsLabelElement;
import com.ruoyi.system.domain.MsdsLabelPhrase;
import com.ruoyi.system.domain.MsdsLabelPrintLog;
import com.ruoyi.system.domain.MsdsLabelTemplate;
import com.ruoyi.system.domain.MsdsLeakResponse;
import com.ruoyi.system.domain.MsdsMain;
import com.ruoyi.system.domain.MsdsPhysicalChemical;
import com.ruoyi.system.domain.MsdsToxicological;
import com.ruoyi.system.domain.MsdsTransportation;
import com.ruoyi.system.mapper.MsdsComponentMapper;
import com.ruoyi.system.mapper.MsdsDisposalMapper;
import com.ruoyi.system.mapper.MsdsFireFightingMapper;
import com.ruoyi.system.mapper.MsdsHandlingStorageMapper;
import com.ruoyi.system.mapper.MsdsHazardMapper;
import com.ruoyi.system.mapper.MsdsLabelDesignMapper;
import com.ruoyi.system.mapper.MsdsLabelElementMapper;
import com.ruoyi.system.mapper.MsdsLabelPhraseMapper;
import com.ruoyi.system.mapper.MsdsLabelPrintLogMapper;
import com.ruoyi.system.mapper.MsdsLabelTemplateMapper;
import com.ruoyi.system.mapper.MsdsLeakResponseMapper;
import com.ruoyi.system.mapper.MsdsMainMapper;
import com.ruoyi.system.mapper.MsdsPhysicalChemicalMapper;
import com.ruoyi.system.mapper.MsdsToxicologicalMapper;
import com.ruoyi.system.mapper.MsdsTransportationMapper;
import com.ruoyi.system.service.IMsdsLabelService;
import com.ruoyi.system.service.IMsdsUserSubscriptionService;
import com.ruoyi.system.service.ISysConfigService;

/**
 * 危化品标签打印服务实现
 *
 * <p>严格双区锁定的实现方式：</p>
 * <ul>
 *   <li><b>锁定区</b>：名称、象形图、警示词、H/P 语句、供应商与应急电话
 *       全部由服务端从 MSDS 源数据与规则引擎装配，前端无法写入；</li>
 *   <li><b>可编辑区</b>：仅批号、生产日期、班次、容器编号、附加说明、Logo、二维码开关，
 *       存 msds_label_design.editable_json，保存时按白名单校验。</li>
 * </ul>
 *
 * @author ruoyi
 * @date 2026-11-26
 */
@Service
public class MsdsLabelServiceImpl implements IMsdsLabelService
{
    /**
     * 占位值识别统一收敛到 {@link MsdsPlaceholderUtil}：
     * 通用占位值（「无资料」等）＋ 上游脱敏占位值（虚构的企业名称 / 地址 / 电话）。
     */

    /**
     * 危险性类别书写不统一（「第6.1类毒害品」/「第6.1类 毒害品」），
     * 另有 223 条被「侵入途径：」污染、110 条为「无资料」，直接展示会撑爆列表。
     * 规则引擎仍使用原始值，此处只产出界面展示用的短标签。
     */
    private static final Pattern HAZARD_CLASS_PATTERN = Pattern.compile("第\\s*([0-9]+(?:\\.[0-9]+)?)\\s*类\\s*([^（(\\s，,；;]*)");

    /** 可编辑区字段白名单：除此以外的键一律拒绝，防止绕过前端篡改法规要素 */
    private static final Set<String> EDITABLE_KEYS = new LinkedHashSet<>(Arrays.asList(
            "batchNo", "productionDate", "shift", "containerNo", "extraNote", "logoUrl", "showQrCode"));

    @Autowired
    private MsdsMainMapper mainMapper;
    @Autowired
    private MsdsHazardMapper hazardMapper;
    @Autowired
    private MsdsComponentMapper componentMapper;
    @Autowired
    private MsdsTransportationMapper transportationMapper;
    @Autowired
    private MsdsPhysicalChemicalMapper physicalChemicalMapper;
    @Autowired
    private MsdsFireFightingMapper fireFightingMapper;
    @Autowired
    private MsdsHandlingStorageMapper handlingStorageMapper;
    @Autowired
    private MsdsLeakResponseMapper leakResponseMapper;
    @Autowired
    private MsdsDisposalMapper disposalMapper;
    @Autowired
    private MsdsToxicologicalMapper toxicologicalMapper;

    @Autowired
    private MsdsLabelElementMapper labelElementMapper;
    @Autowired
    private MsdsLabelTemplateMapper labelTemplateMapper;
    @Autowired
    private MsdsLabelPhraseMapper labelPhraseMapper;
    @Autowired
    private MsdsLabelDesignMapper labelDesignMapper;
    @Autowired
    private MsdsLabelPrintLogMapper labelPrintLogMapper;

    @Autowired
    private MsdsLabelRuleEngine ruleEngine;
    @Autowired
    private IMsdsUserSubscriptionService subscriptionService;
    @Autowired
    private ISysConfigService configService;
    @Autowired
    private ObjectMapper objectMapper;

    /**
     * 清洗源数据：把「无资料」这类占位值视为未登记，返回 null
     */
    private String clean(String value)
    {
        return MsdsPlaceholderUtil.scrubGeneric(value);
    }

    /**
     * 是否为「未登记」（空值或占位值）
     */
    private boolean isBlankValue(String value)
    {
        return clean(value) == null;
    }

    /**
     * 清洗企业档案字段（GB 15258 §4.2.8 名称/地址/邮编/电话、§4.2.9 应急咨询电话）。
     *
     * <p>与通用字段相比，额外把<b>上游数据集自带的脱敏占位值</b>（如「高纯省高纯市高纯区高纯路123号」
     * 「+86-123-45678910」）一并按未登记处理——这类值是虚构信息，<b>不得印到标签上</b>；
     * 缺项改由 pending「待补录」呈现，业务侧在「企业档案」页补录真实值后回填即自动恢复。</p>
     */
    private String cleanSupplier(String value)
    {
        return MsdsPlaceholderUtil.scrubSupplier(value);
    }

    @Override
    public MsdsLabelDTO buildLabel(Long msdsId, Long templateId)
    {
        return buildLabel(msdsId, templateId, true);
    }

    @Override
    public MsdsLabelDTO buildLabelReadOnly(Long msdsId, Long templateId)
    {
        return buildLabel(msdsId, templateId, false);
    }

    /**
     * 装配标签预览数据
     *
     * @param persist true=要素缺失或规则版本过期时推导并落库（PC 端工作台）；
     *                false=只推导不落库（移动端公开只读接口，避免匿名请求写库）
     */
    private MsdsLabelDTO buildLabel(Long msdsId, Long templateId, boolean persist)
    {
        if (msdsId == null)
        {
            throw new ServiceException("MSDS 主键不能为空");
        }
        MsdsMain main = mainMapper.selectMsdsMainById(msdsId);
        if (main == null)
        {
            throw new ServiceException("未找到对应的 MSDS 记录，ID=" + msdsId);
        }

        MsdsLabelElement element = resolveElement(msdsId, persist);
        MsdsLabelTemplate template = resolveTemplate(templateId);

        MsdsLabelDTO dto = new MsdsLabelDTO();
        dto.setMsdsId(main.getId());
        dto.setProductName(clean(main.getProductName()));
        dto.setProductEnglishName(clean(main.getProductEnglishName()));
        dto.setCasNumber(clean(main.getCasNumber()));
        dto.setMsdsCode(clean(main.getMsdsCode()));

        MsdsPhysicalChemical physical = physicalChemicalMapper.selectMsdsPhysicalChemicalByMsdsId(msdsId);
        if (physical != null)
        {
            dto.setMolecularFormula(clean(physical.getMolecularFormula()));
        }

        List<MsdsComponent> components = componentMapper.selectMsdsComponentByMsdsId(msdsId);
        if (components != null)
        {
            for (MsdsComponent c : components)
            {
                MsdsLabelDTO.Component comp = new MsdsLabelDTO.Component();
                comp.setName(clean(c.getComponentName()));
                comp.setCasNumber(clean(c.getCasNumber()));
                comp.setContent(clean(c.getComponentContent()));
                comp.setHazardous(Integer.valueOf(1).equals(c.getIsHazardous()));
                dto.getComponents().add(comp);
            }
        }

        MsdsTransportation transportation = transportationMapper.selectMsdsTransportationByMsdsId(msdsId);
        if (transportation != null)
        {
            dto.setUnNumber(clean(transportation.getUnNumber()));
            dto.setCnNumber(clean(transportation.getDangerousGoodsNumber()));
        }

        // 法规要素（锁定区）
        dto.setSignalWord(element.getSignalWord());
        if (StringUtils.isNotEmpty(element.getPictogramCodes()))
        {
            for (String code : element.getPictogramCodes().split(","))
            {
                String trimmed = code.trim();
                if (StringUtils.isEmpty(trimmed))
                {
                    continue;
                }
                dto.getPictograms().add(new MsdsLabelDTO.Pictogram(trimmed, ruleEngine.pictogramName(trimmed)));
            }
        }
        dto.setHazardStatements(parseStringList(element.getHazardStatements()));
        dto.setPrecautionary(parsePrecautionary(element.getPrecautionaryStatements()));
        dto.setElementSource(element.getElementSource());
        dto.setRuleVersion(element.getRuleVersion());
        dto.setConfidence(element.getConfidence());
        dto.setConfirmed(Integer.valueOf(1).equals(element.getConfirmed()));

        // 灭火
        MsdsFireFighting fire = fireFightingMapper.selectMsdsFireFightingByMsdsId(msdsId);
        MsdsLabelDTO.FireFighting fireFighting = new MsdsLabelDTO.FireFighting();
        if (fire != null)
        {
            fireFighting.setSuitable(clean(fire.getSuitableExtinguishingMedia()));
            fireFighting.setUnsuitable(clean(fire.getUnsuitableExtinguishingMedia()));
        }
        dto.setFireFighting(fireFighting);

        // 供应商与应急（锁定区）
        // 企业档案五项额外过滤「上游脱敏占位值」（虚构地址/电话），按未登记处理 → pending 待补录
        MsdsLabelDTO.Supplier supplier = new MsdsLabelDTO.Supplier();
        supplier.setName(cleanSupplier(main.getCompanyName()));
        supplier.setAddress(cleanSupplier(main.getCompanyAddress()));
        supplier.setZipCode(cleanSupplier(main.getZipCode()));
        supplier.setPhone(cleanSupplier(main.getContactPhone()));
        String hotline = configService.selectConfigByKey("msds.label.emergency.hotline");
        String mainEmergencyPhone = cleanSupplier(main.getEmergencyPhone());
        supplier.setEmergencyPhone(mainEmergencyPhone != null
                ? mainEmergencyPhone
                : (StringUtils.isNotEmpty(hotline) ? clean(hotline) : null));
        dto.setSupplier(supplier);

        // 二维码：需在后台配置访问基址，否则不显示（4.2.7 由固定文案满足）
        String qrBase = configService.selectConfigByKey("msds.label.qr.base");
        if (StringUtils.isNotEmpty(qrBase))
        {
            dto.setMsdsQrUrl(qrBase + (qrBase.endsWith("/") ? "" : "/") + msdsId);
        }

        // 模板
        if (template != null)
        {
            dto.setTemplateCode(template.getTemplateCode());
            dto.setTemplateName(template.getTemplateName());
            dto.setLabelWidthMm(template.getLabelWidthMm());
            dto.setLabelHeightMm(template.getLabelHeightMm());
            dto.setSimplified(Integer.valueOf(1).equals(template.getSimplified()));
        }

        dto.setCompliance(evaluateCompliance(dto, main));
        return dto;
    }

    /**
     * 取得法规要素：已人工确认的直接用；未确认且规则版本过期的重新推导后落库
     */
    private MsdsLabelElement resolveElement(Long msdsId, boolean persist)
    {
        MsdsLabelElement element = labelElementMapper.selectMsdsLabelElementByMsdsId(msdsId);
        if (element != null && Integer.valueOf(1).equals(element.getConfirmed()))
        {
            return element;
        }
        if (element != null && MsdsLabelRuleEngine.RULE_VERSION.equals(element.getRuleVersion()))
        {
            return element;
        }
        MsdsLabelElement derived = deriveElement(msdsId);
        derived.setId(element == null ? null : element.getId());
        if (persist)
        {
            labelElementMapper.upsertMsdsLabelElement(derived);
        }
        return derived;
    }

    /**
     * 执行规则引擎推导（不落库）
     */
    private MsdsLabelElement deriveElement(Long msdsId)
    {
        MsdsLabelRuleEngine.Context ctx = new MsdsLabelRuleEngine.Context();

        MsdsHazard hazard = hazardMapper.selectMsdsHazardByMsdsId(msdsId);
        if (hazard != null)
        {
            ctx.hazardCategory = clean(hazard.getHazardCategory());
            ctx.healthHazards = clean(hazard.getHealthHazards());
            ctx.environmentalHazards = clean(hazard.getEnvironmentalHazards());
            ctx.fireExplosionHazards = clean(hazard.getFireExplosionHazards());
        }

        MsdsHandlingStorage handling = handlingStorageMapper.selectMsdsHandlingStorageByMsdsId(msdsId);
        if (handling != null)
        {
            ctx.handlingPrecautions = clean(handling.getHandlingPrecautions());
            ctx.storagePrecautions = clean(handling.getStoragePrecautions());
        }

        MsdsLeakResponse leak = leakResponseMapper.selectMsdsLeakResponseByMsdsId(msdsId);
        if (leak != null)
        {
            ctx.emergencyProcedures = clean(leak.getEmergencyProcedures());
        }

        MsdsFireFighting fire = fireFightingMapper.selectMsdsFireFightingByMsdsId(msdsId);
        if (fire != null)
        {
            ctx.suitableExtinguishingMedia = clean(fire.getSuitableExtinguishingMedia());
            ctx.fireFlashPoint = clean(fire.getFlashPoint());
        }

        MsdsDisposal disposal = disposalMapper.selectMsdsDisposalByMsdsId(msdsId);
        if (disposal != null)
        {
            ctx.disposalMethod = clean(disposal.getDisposalMethod());
        }

        MsdsPhysicalChemical physical = physicalChemicalMapper.selectMsdsPhysicalChemicalByMsdsId(msdsId);
        if (physical != null)
        {
            ctx.flashPoint = clean(physical.getFlashPoint());
        }

        MsdsToxicological toxicological = toxicologicalMapper.selectMsdsToxicologicalByMsdsId(msdsId);
        if (toxicological != null)
        {
            ctx.ld50Oral = clean(toxicological.getLd50Oral());
            ctx.lc50Inhalation = clean(toxicological.getLc50Inhalation());
            // 规则 v7：多源危险性判定所需字段
            ctx.acuteToxicity = clean(toxicological.getAcuteToxicity());
            ctx.skinIrritation = clean(toxicological.getSkinIrritation());
            ctx.eyeIrritation = clean(toxicological.getEyeIrritation());
            ctx.carcinogenicity = clean(toxicological.getCarcinogenicity());
            ctx.reproductiveToxicity = clean(toxicological.getReproductiveToxicity());
            ctx.specificTargetOrgan = clean(toxicological.getSpecificTargetOrgan());
        }

        ctx.toxicCatalogHit = isToxicCatalogHit(msdsId);

        List<MsdsLabelPhrase> phrases = labelPhraseMapper.selectAllActivePhrases();
        ctx.phrases = phrases;

        MsdsLabelElement element = ruleEngine.infer(ctx);
        element.setMsdsId(msdsId);
        return element;
    }

    /**
     * 是否命中《危险化学品目录》剧毒条目
     */
    private boolean isToxicCatalogHit(Long msdsId)
    {
        List<Map<String, Object>> rows = labelElementMapper.selectRegulatoryTagCodes(Arrays.asList(msdsId));
        if (rows == null)
        {
            return false;
        }
        for (Map<String, Object> row : rows)
        {
            Object code = row.get("categoryCode");
            if (code != null && "TOXIC".equals(code.toString()))
            {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<MsdsLabelTemplate> selectTemplates()
    {
        return labelTemplateMapper.selectMsdsLabelTemplateList();
    }

    @Override
    public List<Map<String, Object>> selectChemicals(String keyword, int limit)
    {
        List<Map<String, Object>> rows = labelElementMapper.selectChemicalOptions(keyword,
                limit <= 0 ? 30 : Math.min(limit, 200));
        if (rows != null)
        {
            for (Map<String, Object> row : rows)
            {
                Object category = row.get("hazardCategory");
                if (category != null)
                {
                    row.put("hazardCategory", normalizeHazardCategory(category.toString()));
                }
            }
        }
        return rows;
    }

    /**
     * 危险性类别归一化（仅用于列表展示，不参与规则推导）
     */
    private String normalizeHazardCategory(String raw)
    {
        String value = clean(raw);
        if (value == null)
        {
            return null;
        }
        // 被「侵入途径：」污染的值不是危险性类别
        if (value.contains("侵入途径"))
        {
            return null;
        }
        Matcher matcher = HAZARD_CLASS_PATTERN.matcher(value);
        if (matcher.find())
        {
            String classNo = matcher.group(1);
            String name = matcher.group(2);
            return name.isEmpty() ? ("第" + classNo + "类") : ("第" + classNo + "类 " + name);
        }
        return value.length() > 20 ? value.substring(0, 20) : value;
    }

    @Override
    public MsdsLabelElement selectElement(Long msdsId)
    {
        MsdsLabelElement element = labelElementMapper.selectMsdsLabelElementByMsdsId(msdsId);
        // 规则引擎升版后旧要素自动重算；已人工确认的要素不覆盖
        boolean confirmed = element != null && Integer.valueOf(1).equals(element.getConfirmed());
        boolean stale = element == null
                || (!confirmed && !MsdsLabelRuleEngine.RULE_VERSION.equals(element.getRuleVersion()));
        if (stale)
        {
            // upsert 走 msds_id 唯一键，无需手工带 id
            MsdsLabelElement derived = deriveElement(msdsId);
            labelElementMapper.upsertMsdsLabelElement(derived);
            return derived;
        }
        return element;
    }

    @Override
    public int updateElement(MsdsLabelElement element)
    {
        return labelElementMapper.updateMsdsLabelElement(element);
    }

    @Override
    public MsdsLabelElement inferElement(Long msdsId, boolean force)
    {
        MsdsLabelElement existing = labelElementMapper.selectMsdsLabelElementByMsdsId(msdsId);
        if (existing != null && Integer.valueOf(1).equals(existing.getConfirmed()) && !force)
        {
            throw new ServiceException("该化学品的法规要素已人工确认，如需重新推导请强制覆盖");
        }
        MsdsLabelElement derived = deriveElement(msdsId);
        if (existing != null)
        {
            derived.setId(existing.getId());
        }
        labelElementMapper.upsertMsdsLabelElement(derived);
        return derived;
    }

    @Override
    public Map<String, Object> batchInfer(int limit, Long afterId)
    {
        // 游标式分批：每次只处理主键大于 afterId 的一批，避免一次请求跑满 2845 条超时
        int batchSize = limit <= 0 ? 200 : Math.min(limit, 500);
        Long cursor = afterId == null ? 0L : afterId;
        Map<String, Object> result = new HashMap<>();
        List<Long> ids = labelElementMapper.selectMsdsIdsAfter(cursor, batchSize);
        if (ids == null || ids.isEmpty())
        {
            result.put("total", labelElementMapper.countActiveChemicals());
            result.put("inferred", 0);
            result.put("skipped", 0);
            result.put("upToDate", 0);
            result.put("lastId", cursor);
            result.put("done", true);
            result.put("confirmed", labelElementMapper.countConfirmed());
            result.put("pending", labelElementMapper.countPending());
            return result;
        }
        List<MsdsLabelPhrase> phrases = labelPhraseMapper.selectAllActivePhrases();
        int inferred = 0;
        int skipped = 0;

        // 监管名录批量取，避免逐条查询
        Map<Long, Boolean> toxicMap = new HashMap<>();
        for (int i = 0; i < ids.size(); i += 500)
        {
            List<Long> chunk = ids.subList(i, Math.min(i + 500, ids.size()));
            List<Map<String, Object>> rows = labelElementMapper.selectRegulatoryTagCodes(chunk);
            if (rows == null)
            {
                continue;
            }
            for (Map<String, Object> row : rows)
            {
                Object id = row.get("msdsId");
                Object code = row.get("categoryCode");
                if (id != null && code != null && "TOXIC".equals(code.toString()))
                {
                    toxicMap.put(Long.valueOf(id.toString()), Boolean.TRUE);
                }
            }
        }

        int upToDate = 0;
        for (Long id : ids)
        {
            MsdsLabelElement existing = labelElementMapper.selectMsdsLabelElementByMsdsId(id);
            if (existing != null && Integer.valueOf(1).equals(existing.getConfirmed()))
            {
                // 已人工确认：规则引擎不得覆盖
                skipped++;
                continue;
            }
            if (existing != null && MsdsLabelRuleEngine.RULE_VERSION.equals(existing.getRuleVersion()))
            {
                // 已是当前规则版本的结果，重算无意义，直接跳过（规则升版后会自动失效重算）
                upToDate++;
                continue;
            }
            MsdsLabelElement derived = deriveElementWith(id, phrases, toxicMap.get(id));
            if (existing != null)
            {
                derived.setId(existing.getId());
            }
            labelElementMapper.upsertMsdsLabelElement(derived);
            inferred++;
        }

        result.put("total", labelElementMapper.countActiveChemicals());
        result.put("inferred", inferred);
        result.put("skipped", skipped);
        result.put("upToDate", upToDate);
        result.put("lastId", ids.get(ids.size() - 1));
        result.put("done", ids.size() < batchSize);
        result.put("confirmed", labelElementMapper.countConfirmed());
        result.put("pending", labelElementMapper.countPending());
        return result;
    }

    /**
     * 批量推导时复用的上下文装配（监管名录走批量结果）
     */
    private MsdsLabelElement deriveElementWith(Long msdsId, List<MsdsLabelPhrase> phrases, Boolean toxicHit)
    {
        MsdsLabelRuleEngine.Context ctx = new MsdsLabelRuleEngine.Context();

        MsdsHazard hazard = hazardMapper.selectMsdsHazardByMsdsId(msdsId);
        if (hazard != null)
        {
            ctx.hazardCategory = clean(hazard.getHazardCategory());
            ctx.healthHazards = clean(hazard.getHealthHazards());
            ctx.environmentalHazards = clean(hazard.getEnvironmentalHazards());
            // 规则 v7 修 bug：批量推导路径原先漏取燃爆危险，导致批量结果与单条推导不一致
            ctx.fireExplosionHazards = clean(hazard.getFireExplosionHazards());
        }
        MsdsHandlingStorage handling = handlingStorageMapper.selectMsdsHandlingStorageByMsdsId(msdsId);
        if (handling != null)
        {
            ctx.handlingPrecautions = clean(handling.getHandlingPrecautions());
            ctx.storagePrecautions = clean(handling.getStoragePrecautions());
        }
        MsdsLeakResponse leak = leakResponseMapper.selectMsdsLeakResponseByMsdsId(msdsId);
        if (leak != null)
        {
            ctx.emergencyProcedures = clean(leak.getEmergencyProcedures());
        }
        MsdsFireFighting fire = fireFightingMapper.selectMsdsFireFightingByMsdsId(msdsId);
        if (fire != null)
        {
            ctx.suitableExtinguishingMedia = clean(fire.getSuitableExtinguishingMedia());
            ctx.fireFlashPoint = clean(fire.getFlashPoint());
        }
        MsdsDisposal disposal = disposalMapper.selectMsdsDisposalByMsdsId(msdsId);
        if (disposal != null)
        {
            ctx.disposalMethod = clean(disposal.getDisposalMethod());
        }
        MsdsPhysicalChemical physical = physicalChemicalMapper.selectMsdsPhysicalChemicalByMsdsId(msdsId);
        if (physical != null)
        {
            ctx.flashPoint = clean(physical.getFlashPoint());
        }
        MsdsToxicological toxicological = toxicologicalMapper.selectMsdsToxicologicalByMsdsId(msdsId);
        if (toxicological != null)
        {
            ctx.ld50Oral = clean(toxicological.getLd50Oral());
            ctx.lc50Inhalation = clean(toxicological.getLc50Inhalation());
            // 规则 v7：多源危险性判定所需字段
            ctx.acuteToxicity = clean(toxicological.getAcuteToxicity());
            ctx.skinIrritation = clean(toxicological.getSkinIrritation());
            ctx.eyeIrritation = clean(toxicological.getEyeIrritation());
            ctx.carcinogenicity = clean(toxicological.getCarcinogenicity());
            ctx.reproductiveToxicity = clean(toxicological.getReproductiveToxicity());
            ctx.specificTargetOrgan = clean(toxicological.getSpecificTargetOrgan());
        }
        ctx.toxicCatalogHit = Boolean.TRUE.equals(toxicHit);
        ctx.phrases = phrases;

        MsdsLabelElement element = ruleEngine.infer(ctx);
        element.setMsdsId(msdsId);
        return element;
    }

    @Override
    public List<MsdsLabelElement> selectPendingElements(String confidence, String keyword)
    {
        return labelElementMapper.selectPendingElements(confidence, keyword);
    }

    @Override
    public int countPendingElements(String confidence, String keyword)
    {
        return labelElementMapper.countPendingElements(confidence, keyword);
    }

    @Override
    public Map<String, Object> selectElementStatistics()
    {
        Map<String, Object> stats = labelElementMapper.selectElementStatistics();
        return stats == null ? new HashMap<String, Object>() : stats;
    }

    @Override
    public MsdsLabelDTO.Compliance checkCompliance(Long msdsId)
    {
        return buildLabel(msdsId, null).getCompliance();
    }

    /**
     * 合规校验：按 GB 15258-2009 内容要素逐条核对
     */
    private MsdsLabelDTO.Compliance evaluateCompliance(MsdsLabelDTO dto, MsdsMain main)
    {
        MsdsLabelDTO.Compliance compliance = new MsdsLabelDTO.Compliance();
        List<MsdsLabelDTO.Item> missing = new ArrayList<>();
        List<MsdsLabelDTO.Item> warnings = new ArrayList<>();
        List<MsdsLabelDTO.Item> pending = new ArrayList<>();

        // 4.2.1.1 名称
        if (isBlankValue(dto.getProductName()))
        {
            missing.add(new MsdsLabelDTO.Item("化学品中文名", "GB 15258-2009 4.2.1.1", Boolean.TRUE, "必填项缺失"));
        }
        if (isBlankValue(dto.getProductEnglishName()))
        {
            warnings.add(new MsdsLabelDTO.Item("化学品英文名", "GB 15258-2009 4.2.1.1", Boolean.FALSE, "未登记英文名"));
        }
        // 4.2.1.2 分子式
        if (isBlankValue(dto.getMolecularFormula()))
        {
            warnings.add(new MsdsLabelDTO.Item("分子式", "GB 15258-2009 4.2.1.2", Boolean.FALSE, "未登记分子式（混合物可略）"));
        }
        // 4.2.1.3 化学成分及组成
        if (dto.getComponents().isEmpty())
        {
            warnings.add(new MsdsLabelDTO.Item("化学成分及组成", "GB 15258-2009 4.2.1.3", Boolean.FALSE, "未登记主要成分"));
        }
        // 4.2.1.4 编号
        if (isBlankValue(dto.getUnNumber()) && isBlankValue(dto.getCnNumber()))
        {
            warnings.add(new MsdsLabelDTO.Item("UN No. / CN No.", "GB 15258-2009 4.2.1.4", Boolean.FALSE, "未登记危险货物编号"));
        }
        // 4.2.1.5 象形图 / 4.2.2 警示词
        if (dto.getPictograms().isEmpty())
        {
            missing.add(new MsdsLabelDTO.Item("危险性象形图", "GB 15258-2009 4.2.1.5", Boolean.TRUE,
                    "未能确定象形图，源数据未登记有效的危险性类别"));
        }
        if (isBlankValue(dto.getSignalWord()))
        {
            missing.add(new MsdsLabelDTO.Item("警示词", "GB 15258-2009 4.2.2", Boolean.TRUE, "未能确定警示词"));
        }
        else if ("low".equals(dto.getConfidence()))
        {
            warnings.add(new MsdsLabelDTO.Item("法规要素置信度", "GB 15258-2009 4.2.2", Boolean.FALSE,
                    "法规要素由规则引擎推导且置信度低，需人工确认"));
        }
        // 4.2.3 危险性说明
        if (dto.getHazardStatements().isEmpty())
        {
            missing.add(new MsdsLabelDTO.Item("危险性说明", "GB 15258-2009 4.2.3", Boolean.TRUE, "未登记危险性说明"));
        }
        // 4.2.4 安全措施
        if (isPrecautionaryEmpty(dto.getPrecautionary()))
        {
            missing.add(new MsdsLabelDTO.Item("安全措施", "GB 15258-2009 4.2.4", Boolean.TRUE, "未登记安全措施"));
        }
        // 4.2.5 灭火
        MsdsLabelDTO.FireFighting ff = dto.getFireFighting();
        if (ff == null || isBlankValue(ff.getSuitable()))
        {
            warnings.add(new MsdsLabelDTO.Item("灭火方法", "GB 15258-2009 4.2.5", Boolean.FALSE, "未登记适用灭火介质"));
        }
        // 4.2.8 生产企业信息：名称、地址、邮编、电话
        //
        // 口径（2026-11-28）：这四项属**企业档案运维数据**，由运营侧在「企业档案」页集中补录后回填。
        // 缺失时**不阻断标签打印输出**（打印产出照常生成），但必须让使用者看见「尚待补录」——
        // 因此归入 pending（待补录）而非 missing（法定要素缺失），既不阻断、也不隐藏。
        if (isBlankValue(dto.getSupplier().getName()))
        {
            pending.add(new MsdsLabelDTO.Item("生产企业名称", "GB 15258-2009 4.2.8", Boolean.FALSE, "未登记生产企业名称，待企业档案补录"));
        }
        if (isBlankValue(dto.getSupplier().getAddress()))
        {
            pending.add(new MsdsLabelDTO.Item("生产企业地址", "GB 15258-2009 4.2.8", Boolean.FALSE, "未登记生产企业地址，待企业档案补录"));
        }
        if (isBlankValue(dto.getSupplier().getZipCode()))
        {
            pending.add(new MsdsLabelDTO.Item("生产企业邮编", "GB 15258-2009 4.2.8", Boolean.FALSE, "未登记生产企业邮政编码，待企业档案补录"));
        }
        if (isBlankValue(dto.getSupplier().getPhone()))
        {
            pending.add(new MsdsLabelDTO.Item("生产企业电话", "GB 15258-2009 4.2.8", Boolean.FALSE, "未登记生产企业联系电话，待企业档案补录"));
        }
        // 4.2.9 应急咨询电话（同上：待补录，不阻断打印）
        if (isBlankValue(dto.getSupplier().getEmergencyPhone()))
        {
            pending.add(new MsdsLabelDTO.Item("应急咨询电话", "GB 15258-2009 4.2.9", Boolean.FALSE, "未登记应急咨询电话，待企业档案补录"));
        }
        if (StringUtils.isNotEmpty(dto.getSupplier().getEmergencyPhone())
                && dto.getSupplier().getEmergencyPhone().equals(main.getEmergencyPhone()))
        {
            String hotline = configService.selectConfigByKey("msds.label.emergency.hotline");
            if (StringUtils.isEmpty(hotline))
            {
                warnings.add(new MsdsLabelDTO.Item("国家化学事故应急咨询电话", "GB 15258-2009 4.2.9", Boolean.FALSE,
                        "未在后台配置国家化学事故应急咨询电话"));
            }
        }

        compliance.setMissing(missing);
        compliance.setWarnings(warnings);
        compliance.setPending(pending);
        // pass 只由「法定要素缺失」决定：待补录项（企业档案）不参与判定，不阻断打印输出
        compliance.setPass(missing.isEmpty());
        return compliance;
    }

    private boolean isPrecautionaryEmpty(MsdsLabelDTO.Precautionary p)
    {
        if (p == null)
        {
            return true;
        }
        return p.getPrevention().isEmpty() && p.getResponse().isEmpty()
                && p.getStorage().isEmpty() && p.getDisposal().isEmpty();
    }

    @Override
    public List<MsdsLabelDesign> selectDesigns(Long userId, Long msdsId)
    {
        return labelDesignMapper.selectMsdsLabelDesignByUserAndMsds(userId, msdsId);
    }

    @Override
    public int saveDesign(MsdsLabelDesign design, Long userId)
    {
        if (design == null || design.getMsdsId() == null)
        {
            throw new ServiceException("MSDS 主键不能为空");
        }
        String editable = design.getEditableJson();
        if (StringUtils.isNotEmpty(editable))
        {
            validateEditableKeys(editable);
        }
        design.setUserId(userId);
        if (design.getIsDefault() == null)
        {
            design.setIsDefault(0);
        }
        if (design.getId() == null)
        {
            design.setCreateBy(String.valueOf(userId));
            return labelDesignMapper.insertMsdsLabelDesign(design);
        }
        design.setUpdateBy(String.valueOf(userId));
        return labelDesignMapper.updateMsdsLabelDesign(design);
    }

    /**
     * 可编辑区白名单校验：出现白名单外的键即拒绝，防止借保存接口篡改法规要素
     */
    @SuppressWarnings("unchecked")
    private void validateEditableKeys(String editableJson)
    {
        try
        {
            Map<String, Object> map = objectMapper.readValue(editableJson, Map.class);
            if (map == null)
            {
                return;
            }
            for (String key : map.keySet())
            {
                if (!EDITABLE_KEYS.contains(key))
                {
                    throw new ServiceException("字段 [" + key + "] 属于受法规约束的内容，不允许修改");
                }
            }
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("标签方案内容格式不正确");
        }
    }

    @Override
    public int removeDesign(Long designId, Long userId)
    {
        return labelDesignMapper.deleteMsdsLabelDesignByIdAndUser(designId, userId);
    }

    @Override
    public int recordPrint(MsdsLabelPrintLog log, Long userId, String operator)
    {
        if (log == null || log.getMsdsId() == null)
        {
            throw new ServiceException("MSDS 主键不能为空");
        }
        int count = log.getPrintCount() == null || log.getPrintCount() <= 0 ? 1 : log.getPrintCount();
        checkPrintQuota(userId, count);

        log.setPrintCount(count);
        log.setUserId(userId);
        log.setOperator(operator);
        log.setWarnConfirmed(log.getWarnConfirmed() == null ? 0 : log.getWarnConfirmed());
        if (StringUtils.isEmpty(log.getElementSnapshot()))
        {
            MsdsLabelElement element = labelElementMapper.selectMsdsLabelElementByMsdsId(log.getMsdsId());
            if (element != null)
            {
                Map<String, Object> snapshot = new HashMap<>();
                snapshot.put("signalWord", element.getSignalWord());
                snapshot.put("pictogramCodes", element.getPictogramCodes());
                snapshot.put("hazardStatements", element.getHazardStatements());
                snapshot.put("precautionaryStatements", element.getPrecautionaryStatements());
                snapshot.put("elementSource", element.getElementSource());
                snapshot.put("confirmed", element.getConfirmed());
                try
                {
                    log.setElementSnapshot(objectMapper.writeValueAsString(snapshot));
                }
                catch (Exception e)
                {
                    log.setElementSnapshot(null);
                }
            }
        }
        return labelPrintLogMapper.insertMsdsLabelPrintLog(log);
    }

    /**
     * 打印配额校验：订阅有效不限量；其余按每日免费额度控制
     */
    private void checkPrintQuota(Long userId, int count)
    {
        if (userId != null && subscriptionService.isMember(userId))
        {
            String limitText = configService.selectConfigByKey("msds.label.print.limit");
            Integer limit = parseInteger(limitText);
            if (limit == null || limit < 0)
            {
                return;
            }
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.DAY_OF_MONTH, 1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            int used = labelPrintLogMapper.countPrintByUserSince(userId, cal.getTime());
            if (used + count > limit)
            {
                throw new ServiceException("本月标签打印已达上限（" + limit + " 张），请升级套餐后继续");
            }
            return;
        }

        String freeQuotaText = configService.selectConfigByKey("msds.label.free.quota");
        Integer freeQuota = parseInteger(freeQuotaText);
        if (freeQuota == null || freeQuota <= 0)
        {
            throw new ServiceException("免费打印额度为 0，开通会员后即可打印危化品标签");
        }
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        int used = labelPrintLogMapper.countPrintByUserSince(userId, cal.getTime());
        if (used + count > freeQuota)
        {
            throw new ServiceException("今日免费打印额度已用完（每日 " + freeQuota + " 张），开通会员可无限打印");
        }
    }

    @Override
    public List<MsdsLabelPrintLog> selectPrintLogs(MsdsLabelPrintLog query)
    {
        return labelPrintLogMapper.selectMsdsLabelPrintLogList(query);
    }

    private MsdsLabelTemplate resolveTemplate(Long templateId)
    {
        if (templateId != null)
        {
            MsdsLabelTemplate template = labelTemplateMapper.selectMsdsLabelTemplateById(templateId);
            if (template != null)
            {
                return template;
            }
        }
        List<MsdsLabelTemplate> templates = labelTemplateMapper.selectMsdsLabelTemplateList();
        if (templates == null || templates.isEmpty())
        {
            return null;
        }
        for (MsdsLabelTemplate t : templates)
        {
            if ("GB15258_STD_100".equals(t.getTemplateCode()))
            {
                return t;
            }
        }
        return templates.get(0);
    }

    private List<String> parseStringList(String json)
    {
        List<String> result = new ArrayList<>();
        if (StringUtils.isEmpty(json))
        {
            return result;
        }
        try
        {
            List<String> list = objectMapper.readValue(json,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
            if (list != null)
            {
                for (String s : list)
                {
                    if (StringUtils.isNotEmpty(s))
                    {
                        result.add(s);
                    }
                }
            }
        }
        catch (Exception e)
        {
            // 兼容旧版纯文本格式
            if (!json.trim().startsWith("["))
            {
                result.add(json);
            }
        }
        return result;
    }

    private MsdsLabelDTO.Precautionary parsePrecautionary(String json)
    {
        MsdsLabelDTO.Precautionary p = new MsdsLabelDTO.Precautionary();
        if (StringUtils.isEmpty(json))
        {
            return p;
        }
        try
        {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = objectMapper.readValue(json, Map.class);
            if (map != null)
            {
                p.setPrevention(toStringList(map.get("prevention")));
                p.setResponse(toStringList(map.get("response")));
                p.setStorage(toStringList(map.get("storage")));
                p.setDisposal(toStringList(map.get("disposal")));
            }
        }
        catch (Exception e)
        {
            // 非 JSON 内容不填入，避免展示脏数据
        }
        return p;
    }

    private List<String> toStringList(Object value)
    {
        List<String> result = new ArrayList<>();
        if (value instanceof List)
        {
            for (Object o : (List<?>) value)
            {
                if (o != null && StringUtils.isNotEmpty(o.toString()))
                {
                    result.add(o.toString());
                }
            }
        }
        return result;
    }

    private Integer parseInteger(String text)
    {
        if (StringUtils.isEmpty(text))
        {
            return null;
        }
        try
        {
            return Integer.valueOf(text.trim());
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }
}
