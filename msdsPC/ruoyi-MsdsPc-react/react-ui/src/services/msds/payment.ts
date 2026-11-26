import { request } from '@umijs/max';

/**
 * MSDS 支付订单与退款接口
 *
 * <p>订单由移动端自助下单产生；退款成功后后端会自动回收会员时长并写 CANCEL 流水。</p>
 */

/** 支付订单 */
export interface MsdsPaymentOrderItem {
  orderId?: number;
  outTradeNo?: string;
  transactionId?: string;
  userId?: number;
  userName?: string;
  planCode?: string;
  planName?: string;
  amount?: number;
  days?: number;
  /** WECHAT / MOCK / ADMIN */
  channel?: string;
  /** PENDING / PROCESSING / SUCCESS / CLOSED / REFUNDED / FAILED */
  status?: string;
  prepayId?: string;
  openid?: string;
  expireTime?: string;
  paidTime?: string;
  closeTime?: string;
  remark?: string;
  createTime?: string;
  updateTime?: string;
}

/** 退款单 */
export interface MsdsPaymentRefundItem {
  refundId?: number;
  refundNo?: string;
  outTradeNo?: string;
  transactionId?: string;
  userId?: number;
  userName?: string;
  refundAmount?: number;
  refundReason?: string;
  /** PENDING / SUCCESS / FAILED */
  status?: string;
  channelRefundNo?: string;
  operator?: string;
  refundTime?: string;
  remark?: string;
  createTime?: string;
}

/** 订单状态字典 */
export const ORDER_STATUS_OPTIONS = [
  { label: '待支付', value: 'PENDING' },
  { label: '处理中', value: 'PROCESSING' },
  { label: '支付成功', value: 'SUCCESS' },
  { label: '已关闭', value: 'CLOSED' },
  { label: '已退款', value: 'REFUNDED' },
  { label: '失败', value: 'FAILED' },
];

/** 支付渠道字典 */
export const CHANNEL_OPTIONS = [
  { label: '微信支付', value: 'WECHAT' },
  { label: '模拟支付', value: 'MOCK' },
  { label: '管理员办理', value: 'ADMIN' },
];

/** 退款状态字典 */
export const REFUND_STATUS_OPTIONS = [
  { label: '处理中', value: 'PENDING' },
  { label: '退款成功', value: 'SUCCESS' },
  { label: '退款失败', value: 'FAILED' },
];

/** 查询支付订单列表 */
export async function listPayOrders(params?: {
  pageNum?: number;
  pageSize?: number;
  outTradeNo?: string;
  userName?: string;
  planCode?: string;
  channel?: string;
  status?: string;
}) {
  return request<API.Result & { rows: MsdsPaymentOrderItem[]; total: number }>(
    '/api/system/msds/payment/order/list',
    {
      method: 'GET',
      params,
    },
  );
}

/** 支付订单详情 */
export async function getPayOrder(orderId: number) {
  return request<API.Result & { data: MsdsPaymentOrderItem }>(
    `/api/system/msds/payment/order/${orderId}`,
    {
      method: 'GET',
    },
  );
}

/** 查询退款单列表 */
export async function listPayRefunds(params?: {
  pageNum?: number;
  pageSize?: number;
  refundNo?: string;
  outTradeNo?: string;
  userName?: string;
  status?: string;
}) {
  return request<API.Result & { rows: MsdsPaymentRefundItem[]; total: number }>(
    '/api/system/msds/payment/refund/list',
    {
      method: 'GET',
      params,
    },
  );
}

/** 发起退款（成功后自动回收会员时长） */
export async function refundPayOrder(data: {
  orderId: number;
  amount?: number;
  reason?: string;
}) {
  return request<API.Result>('/api/system/msds/payment/refund', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json;charset=UTF-8',
    },
    data,
  });
}

/** 关闭未支付订单 */
export async function closePayOrder(orderId: number) {
  return request<API.Result>('/api/system/msds/payment/order/close', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json;charset=UTF-8',
    },
    data: { orderId },
  });
}

/** 对账：向微信查单/查退款，同步本地订单状态 */
export async function reconcilePay() {
  return request<API.Result & { data: { orderFixed: number; refundFixed: number } }>(
    '/api/system/msds/payment/reconcile',
    {
      method: 'POST',
    },
  );
}
