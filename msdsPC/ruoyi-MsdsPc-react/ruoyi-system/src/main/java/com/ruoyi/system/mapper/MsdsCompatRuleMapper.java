package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.MsdsCompatRule;

/**
 * 配存规则库 Mapper
 *
 * @author ruoyi
 * @date 2026-12-11
 */
public interface MsdsCompatRuleMapper
{
    public List<MsdsCompatRule> selectAll();

    public List<MsdsCompatRule> selectList(MsdsCompatRule query);

    public MsdsCompatRule selectById(Long id);

    public int insert(MsdsCompatRule rule);

    public int update(MsdsCompatRule rule);

    public int deleteByIds(Long[] ids);
}
