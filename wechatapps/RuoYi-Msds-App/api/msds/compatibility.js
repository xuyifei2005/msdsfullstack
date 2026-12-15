import request from '@/utils/request'

/**
 * 配伍禁忌与储存建议（公开只读分析，依据 GB 15603-2022）
 * 匿名可算，不落库；保存/导出在 PC 端走权限体系。
 */

// 分析清单（只读，按免费配额裁剪）
export function analyzeCompatibility(items) {
  return request({
    url: '/system/msds/compat/public/analyze',
    method: 'post',
    data: { items, sourceType: 'MANUAL' }
  })
}

// 单品配伍反查
export function getCompatibilityForMsds(msdsId) {
  return request({
    url: '/system/msds/compat/public/forMsds/' + msdsId,
    method: 'get'
  })
}

export const LEVEL_META = {
  TABOO: { label: '禁忌', cls: 'lv-taboo' },
  SEPARATE: { label: '分离储存', cls: 'lv-separate' },
  CUT_OFF: { label: '隔开储存', cls: 'lv-cutoff' },
  SEGREGATED: { label: '隔离储存', cls: 'lv-segregated' },
  UNKNOWN: { label: '人工复核', cls: 'lv-unknown' }
}
