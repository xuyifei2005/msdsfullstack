package com.ruoyi.system.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.utils.MsdsPlaceholderUtil;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.MsdsLabelSupplier;
import com.ruoyi.system.mapper.MsdsLabelSupplierMapper;
import com.ruoyi.system.service.IMsdsLabelSupplierService;

/**
 * 标签企业档案 Service 实现
 *
 * @author ruoyi
 * @date 2026-11-28
 */
@Service
public class MsdsLabelSupplierServiceImpl implements IMsdsLabelSupplierService
{
    /** 源数据用这些字面值表示「未登记」，回填时按空值处理 */
    private static final String[] PLACEHOLDERS = {
        "无资料", "未登记", "不详", "暂无", "待补充", "未知", "n/a", "na", "null", "无", "--", "-" };

    @Autowired
    private MsdsLabelSupplierMapper supplierMapper;

    @Override
    public List<MsdsLabelSupplier> selectMsdsLabelSupplierList(MsdsLabelSupplier query)
    {
        List<MsdsLabelSupplier> list = supplierMapper.selectMsdsLabelSupplierList(query);
        if (list != null)
        {
            for (MsdsLabelSupplier s : list)
            {
                Long cnt = supplierMapper.countMsdsBySupplierName(s.getSupplierName());
                s.setMsdsCount(cnt == null ? 0L : cnt);
            }
        }
        return list;
    }

    @Override
    public MsdsLabelSupplier selectMsdsLabelSupplierById(Long id)
    {
        return supplierMapper.selectMsdsLabelSupplierById(id);
    }

    @Override
    public int insertMsdsLabelSupplier(MsdsLabelSupplier supplier)
    {
        if (supplier.getIsActive() == null)
        {
            supplier.setIsActive(1);
        }
        if (supplier.getIsDefault() == null)
        {
            supplier.setIsDefault(0);
        }
        return supplierMapper.insertMsdsLabelSupplier(supplier);
    }

    @Override
    public int updateMsdsLabelSupplier(MsdsLabelSupplier supplier)
    {
        return supplierMapper.updateMsdsLabelSupplier(supplier);
    }

    @Override
    public int deleteMsdsLabelSupplierById(Long id)
    {
        return supplierMapper.deleteMsdsLabelSupplierById(id);
    }

    @Override
    @Transactional
    public Map<String, Object> backfillToMsds()
    {
        Map<String, Object> result = new LinkedHashMap<>();
        List<MsdsLabelSupplier> suppliers = supplierMapper.selectMsdsLabelSupplierList(new MsdsLabelSupplier());
        if (suppliers == null || suppliers.isEmpty())
        {
            result.put("total", 0);
            result.put("matched", 0);
            result.put("updated", 0);
            result.put("unmatched", 0);
            result.put("fieldsFilled", 0);
            result.put("message", "尚未维护任何企业档案，无法回填");
            return result;
        }

        Map<String, MsdsLabelSupplier> exactIndex = new LinkedHashMap<>();
        List<MsdsLabelSupplier> shortList = new ArrayList<>();
        MsdsLabelSupplier defaultSupplier = null;
        for (MsdsLabelSupplier s : suppliers)
        {
            if (s.getIsDefault() != null && s.getIsDefault() == 1 && defaultSupplier == null)
            {
                defaultSupplier = s;
            }
            if (StringUtils.isNotEmpty(s.getSupplierName()))
            {
                exactIndex.put(s.getSupplierName().trim(), s);
            }
            if (StringUtils.isNotEmpty(s.getShortName()))
            {
                shortList.add(s);
            }
        }

        int total = 0;
        int matched = 0;
        int updated = 0;
        int unmatched = 0;
        int fieldsFilled = 0;
        Long afterId = 0L;
        while (true)
        {
            List<Map<String, Object>> rows = supplierMapper.selectSupplierCandidates(afterId, 500);
            if (rows == null || rows.isEmpty())
            {
                break;
            }
            for (Map<String, Object> row : rows)
            {
                total++;
                Long id = toLong(row.get("id"));
                if (id != null)
                {
                    afterId = id;
                }
                String companyName = toStr(row.get("company_name"));

                MsdsLabelSupplier hit = null;
                if (isRealValue(companyName))
                {
                    hit = exactIndex.get(companyName.trim());
                    if (hit == null)
                    {
                        for (MsdsLabelSupplier s : shortList)
                        {
                            if (companyName.contains(s.getShortName().trim()))
                            {
                                hit = s;
                                break;
                            }
                        }
                    }
                }
                if (hit == null)
                {
                    hit = defaultSupplier;
                }
                if (hit == null)
                {
                    unmatched++;
                    continue;
                }
                matched++;

                Map<String, Object> upd = new LinkedHashMap<>();
                upd.put("id", id);
                int filled = 0;
                // 档案侧同样用严格口径：档案名若也是脱敏占位值，不得再写回文档（否则回填会做无意义的同值改写）
                if (!isRealValueStrict(companyName) && isRealValueStrict(hit.getSupplierName()))
                {
                    upd.put("companyName", hit.getSupplierName());
                    filled++;
                }
                if (!isRealValueStrict(toStr(row.get("company_address"))) && isRealValueStrict(hit.getAddress()))
                {
                    upd.put("companyAddress", hit.getAddress());
                    filled++;
                }
                if (!isRealValueStrict(toStr(row.get("zip_code"))) && isRealValueStrict(hit.getZipCode()))
                {
                    upd.put("zipCode", hit.getZipCode());
                    filled++;
                }
                if (!isRealValueStrict(toStr(row.get("contact_phone"))) && isRealValueStrict(hit.getPhone()))
                {
                    upd.put("contactPhone", hit.getPhone());
                    filled++;
                }
                if (!isRealValueStrict(toStr(row.get("emergency_phone"))) && isRealValueStrict(hit.getEmergencyPhone()))
                {
                    upd.put("emergencyPhone", hit.getEmergencyPhone());
                    filled++;
                }
                if (filled > 0)
                {
                    supplierMapper.updateMsdsSupplierInfo(upd);
                    updated++;
                    fieldsFilled += filled;
                }
            }
        }
        result.put("total", total);
        result.put("matched", matched);
        result.put("updated", updated);
        result.put("unmatched", unmatched);
        result.put("fieldsFilled", fieldsFilled);
        result.put("message", "回填完成");
        return result;
    }

    @Override
    public int updateMsdsSupplierInfo(Long msdsId, MsdsLabelSupplier info)
    {
        if (msdsId == null || info == null)
        {
            return 0;
        }
        Map<String, Object> upd = new LinkedHashMap<>();
        upd.put("id", msdsId);
        if (isRealValue(info.getSupplierName()))
        {
            upd.put("companyName", info.getSupplierName().trim());
        }
        if (isRealValueStrict(info.getAddress()))
        {
            upd.put("companyAddress", info.getAddress().trim());
        }
        if (isRealValueStrict(info.getZipCode()))
        {
            upd.put("zipCode", info.getZipCode().trim());
        }
        if (isRealValueStrict(info.getPhone()))
        {
            upd.put("contactPhone", info.getPhone().trim());
        }
        if (isRealValueStrict(info.getEmergencyPhone()))
        {
            upd.put("emergencyPhone", info.getEmergencyPhone().trim());
        }
        if (upd.size() <= 1)
        {
            return 0;
        }
        return supplierMapper.updateMsdsSupplierInfo(upd);
    }

    /** 是否为真实登记值（非空且非占位值） */
    private boolean isRealValue(String v)
    {
        if (v == null)
        {
            return false;
        }
        String t = v.trim();
        if (t.isEmpty())
        {
            return false;
        }
        for (String p : PLACEHOLDERS)
        {
            if (t.equalsIgnoreCase(p))
            {
                return false;
            }
        }
        return true;
    }

    /**
     * 是否为真实登记值（严格口径）：除通用占位值外，<b>上游数据集自带的脱敏占位值</b>
     * （如「高纯省高纯市高纯区高纯路123号」「+86-123-45678910」）同样算未登记。
     *
     * <p>用于地址 / 邮编 / 电话 / 应急电话 / 企业名称的回填判定：文档里留着虚构值时，
     * 必须允许企业档案里的真实值把它覆盖掉；档案侧若也是虚构值则不写回，避免把假信息扩散。</p>
     */
    private boolean isRealValueStrict(String v)
    {
        if (MsdsPlaceholderUtil.isDesensitizedPlaceholder(v))
        {
            return false;
        }
        return isRealValue(v);
    }

    private String toStr(Object o)
    {
        return o == null ? null : String.valueOf(o);
    }

    private Long toLong(Object o)
    {
        if (o == null)
        {
            return null;
        }
        try
        {
            return Long.valueOf(String.valueOf(o));
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }
}
