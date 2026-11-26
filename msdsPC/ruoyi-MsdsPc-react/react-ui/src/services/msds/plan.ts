import { request } from '@umijs/max';

/**
 * MSDS 会员套餐接口
 *
 * <p>支付金额一律以本表的 price 为准，移动端下单只传 planCode，价格由服务端查表计算，
 * 前端不参与定价。</p>
 */

/** 会员套餐 */
export interface MsdsPlanItem {
  planId?: number;
  planCode?: string;
  planName?: string;
  price?: number;
  days?: number;
  /** 单次检索可见条数，0 表示不限 */
  quotaLimit?: number;
  /** 0 上架 / 1 下架 */
  status?: string;
  sortOrder?: number;
  agreementUrl?: string;
  /** 微信虚拟支付道具 ID（个人主体走虚拟支付时必填，需与 MP 道具管理一致） */
  productId?: string;
  remark?: string;
  createBy?: string;
  createTime?: string;
  updateBy?: string;
  updateTime?: string;
}

/** 套餐上下架状态字典 */
export const PLAN_STATUS_OPTIONS = [
  { label: '上架', value: '0' },
  { label: '下架', value: '1' },
];

/** 查询套餐列表 */
export async function listPlans(params?: {
  pageNum?: number;
  pageSize?: number;
  planCode?: string;
  planName?: string;
  status?: string;
}) {
  return request<API.Result & { rows: MsdsPlanItem[]; total: number }>('/api/system/msds/plan/list', {
    method: 'GET',
    params,
  });
}

/** 套餐详情 */
export async function getPlan(planId: number) {
  return request<API.Result & { data: MsdsPlanItem }>(`/api/system/msds/plan/${planId}`, {
    method: 'GET',
  });
}

/** 新增套餐 */
export async function addPlan(data: MsdsPlanItem) {
  return request<API.Result>('/api/system/msds/plan', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json;charset=UTF-8',
    },
    data,
  });
}

/** 修改套餐 */
export async function updatePlan(data: MsdsPlanItem) {
  return request<API.Result>('/api/system/msds/plan', {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json;charset=UTF-8',
    },
    data,
  });
}

/** 删除套餐 */
export async function removePlans(ids: number | number[]) {
  const idList = Array.isArray(ids) ? ids : [ids];
  return request<API.Result>(`/api/system/msds/plan/${idList.join(',')}`, {
    method: 'DELETE',
  });
}
