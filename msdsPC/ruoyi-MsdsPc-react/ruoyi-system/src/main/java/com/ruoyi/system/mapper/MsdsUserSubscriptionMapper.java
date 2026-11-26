package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.MsdsSubscriptionRecord;
import com.ruoyi.system.domain.MsdsUserSubscription;

/**
 * MSDS 会员订阅 Mapper
 *
 * @author ruoyi
 * @date 2026-11-22
 */
public interface MsdsUserSubscriptionMapper
{
    /** 查询会员订阅列表 */
    public List<MsdsUserSubscription> selectMsdsUserSubscriptionList(MsdsUserSubscription query);

    /** 按主键查询订阅 */
    public MsdsUserSubscription selectMsdsUserSubscriptionById(Long subscriptionId);

    /** 按用户查询订阅（一个用户一条） */
    public MsdsUserSubscription selectMsdsUserSubscriptionByUserId(Long userId);

    /** 新增订阅 */
    public int insertMsdsUserSubscription(MsdsUserSubscription subscription);

    /** 修改订阅 */
    public int updateMsdsUserSubscription(MsdsUserSubscription subscription);

    /** 删除订阅 */
    public int deleteMsdsUserSubscriptionByIds(Long[] ids);

    /** 写入订阅/续费流水 */
    public int insertMsdsSubscriptionRecord(MsdsSubscriptionRecord record);

    /** 查询续费流水 */
    public List<MsdsSubscriptionRecord> selectMsdsSubscriptionRecordList(@Param("userId") Long userId);
}
