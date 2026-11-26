import { request } from '@umijs/max';

/**
 * MSDS 会员订阅接口
 *
 * <p>会员体系决定移动端的检索配额：游客与未续费用户单次最多查看 3 条，
 * 订阅有效后解锁全部结果。相关数据来自 msds_user_subscription / msds_subscription_record。</p>
 */

/** 会员订阅记录 */
export interface MsdsSubscriptionItem {
  subscriptionId?: number;
  userId?: number;
  userName?: string;
  planCode?: string;
  planName?: string;
  status?: string;
  startTime?: string;
  expireTime?: string;
  quotaLimit?: number;
  renewCount?: number;
  lastRenewTime?: string;
  source?: string;
  remark?: string;
  /** 剩余天数（后端按到期时间实时计算） */
  remainDays?: number;
  createBy?: string;
  createTime?: string;
  updateBy?: string;
  updateTime?: string;
}

/** 订阅 / 续费流水 */
export interface MsdsSubscriptionRecord {
  recordId?: number;
  userId?: number;
  userName?: string;
  planCode?: string;
  planName?: string;
  actionType?: string;
  days?: number;
  amount?: number;
  operator?: string;
  remark?: string;
  createTime?: string;
}

/** 套餐字典 */
export const PLAN_OPTIONS = [
  { label: '免费版', value: 'FREE' },
  { label: '标准版', value: 'PRO' },
  { label: '企业版', value: 'ENTERPRISE' },
];

/** 状态字典 */
export const STATUS_OPTIONS = [
  { label: '有效', value: 'ACTIVE' },
  { label: '已过期', value: 'EXPIRED' },
  { label: '已取消', value: 'CANCELLED' },
];

/** 动作字典 */
export const ACTION_OPTIONS = [
  { label: '开通', value: 'NEW' },
  { label: '续费', value: 'RENEW' },
  { label: '升级', value: 'UPGRADE' },
  { label: '取消', value: 'CANCEL' },
];

/** 查询会员列表 */
export async function listSubscriptions(params?: {
  pageNum?: number;
  pageSize?: number;
  userName?: string;
  status?: string;
  planCode?: string;
}) {
  return request<API.Result & { rows: MsdsSubscriptionItem[]; total: number }>(
    '/api/system/msds/subscription/list',
    {
      method: 'GET',
      params,
    },
  );
}

/** 订阅详情 */
export async function getSubscription(subscriptionId: number) {
  return request<API.Result & { data: MsdsSubscriptionItem }>(
    `/api/system/msds/subscription/${subscriptionId}`,
    {
      method: 'GET',
    },
  );
}

/** 开通会员 */
export async function addSubscription(data: MsdsSubscriptionItem) {
  return request<API.Result>('/api/system/msds/subscription', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json;charset=UTF-8',
    },
    data,
  });
}

/** 修改订阅 */
export async function updateSubscription(data: MsdsSubscriptionItem) {
  return request<API.Result>('/api/system/msds/subscription', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json;charset=UTF-8',
    },
    data,
  });
}

/** 删除订阅 */
export async function removeSubscriptions(ids: number | number[]) {
  const idList = Array.isArray(ids) ? ids : [ids];
  return request<API.Result>(`/api/system/msds/subscription/${idList.join(',')}`, {
    method: 'DELETE',
  });
}

/** 续费（顺延到期时间并写入流水） */
export async function renewSubscription(data: {
  subscriptionId: number;
  days?: number;
  planCode?: string;
  planName?: string;
  amount?: number;
  remark?: string;
}) {
  return request<API.Result>('/api/system/msds/subscription/renew', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json;charset=UTF-8',
    },
    data,
  });
}

/** 续费流水 */
export async function listSubscriptionRecords(userId?: number) {
  return request<API.Result & { data: MsdsSubscriptionRecord[] }>(
    '/api/system/msds/subscription/records',
    {
      method: 'GET',
      params: { userId },
    },
  );
}
