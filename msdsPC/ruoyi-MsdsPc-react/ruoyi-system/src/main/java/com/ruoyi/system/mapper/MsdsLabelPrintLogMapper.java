package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.MsdsLabelPrintLog;

/**
 * 标签打印记录 Mapper
 *
 * @author ruoyi
 * @date 2026-11-26
 */
public interface MsdsLabelPrintLogMapper
{
    public int insertMsdsLabelPrintLog(MsdsLabelPrintLog log);
    public List<MsdsLabelPrintLog> selectMsdsLabelPrintLogList(MsdsLabelPrintLog query);
    public int countPrintByUserSince(@Param("userId") Long userId, @Param("since") Date since);
}
