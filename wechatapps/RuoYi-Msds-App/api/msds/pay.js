import request from '@/utils/request'

// ==========================================================================
// 会员自助续费 · 支付接口
// 说明：下单只传 planCode，金额由服务端按套餐表计算，前端不传金额。
// ==========================================================================

// 上架套餐列表（游客可读，用于展示价格与时长）
export function listPayPlans() {
  return request({
    url: '/system/msds/pay/plans',
    method: 'get'
  })
}

// 支付配置：功能开关 / 模拟模式 / 回调地址 / iOS 提示文案
export function getPayConfig() {
  return request({
    url: '/system/msds/pay/config',
    method: 'get'
  })
}

// 下单（需登录）：返回订单号与小程序调起支付参数
export function prepayOrder(data) {
  return request({
    url: '/system/msds/pay/prepay',
    method: 'post',
    data: data
  })
}

// 查单（前端轮询支付结果，不能只等异步回调）
export function getPayOrder(outTradeNo) {
  return request({
    url: '/system/msds/pay/order/' + outTradeNo,
    method: 'get'
  })
}
