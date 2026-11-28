package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.MsdsLabelDesign;

/**
 * 用户标签方案 Mapper
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public interface MsdsLabelDesignMapper
{
    public List<MsdsLabelDesign> selectMsdsLabelDesignByUserAndMsds(@Param("userId") Long userId, @Param("msdsId") Long msdsId);
    public MsdsLabelDesign selectMsdsLabelDesignById(Long id);
    public int insertMsdsLabelDesign(MsdsLabelDesign design);
    public int updateMsdsLabelDesign(MsdsLabelDesign design);
    public int deleteMsdsLabelDesignByIdAndUser(@Param("id") Long id, @Param("userId") Long userId);
}
