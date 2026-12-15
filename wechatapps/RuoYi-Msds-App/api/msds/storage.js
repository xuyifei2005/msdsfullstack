import request from '@/utils/request'

/**
 * 危化品仓储台账查位（公开只读，匿名可查真实落位）
 * 仅提供查位/扫码/邻柜配伍，不含任何写操作。
 */

// 按化学品 MSDS ID 查真实存放位置
export function locateByMsds(msdsId) {
  return request({
    url: '/system/msds/storage/public/locate/' + msdsId,
    method: 'get'
  })
}

// 扫码/按编码查库位 + 同柜邻位配伍
export function getSlotDetail(params) {
  return request({
    url: '/system/msds/storage/public/slot',
    method: 'get',
    params
  })
}

export const LEVEL_META = {
  TABOO: { label: '禁忌', cls: 'lv-taboo' },
  SEPARATE: { label: '分离', cls: 'lv-separate' },
  CUT_OFF: { label: '隔开', cls: 'lv-cutoff' },
  SEGREGATED: { label: '可混存', cls: 'lv-segregated' },
  UNKNOWN: { label: '人工复核', cls: 'lv-unknown' }
}
