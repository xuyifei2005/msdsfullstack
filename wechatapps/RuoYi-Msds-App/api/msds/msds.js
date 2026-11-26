import request from '@/utils/request'

// 查询MSDS主信息列表
export function listMsds(query) {
  return request({
    url: '/system/msds/list',
    method: 'get',
    params: query
  })
}

// 查询监管分类标签及真实数量（与PC端共用同一后端接口）
export function listRegulatoryCategories(query) {
  return request({
    url: '/system/msds/regulatoryCategories',
    method: 'get',
    params: query
  })
}

// 查询MSDS主信息详细
export function getMsds(id) {
  return request({
    url: '/system/msds/' + id,
    method: 'get'
  })
}

// 获取MSDS统计信息
export function getMsdsStatistics() {
  return request({
    url: '/system/msds/statistics',
    method: 'get'
  })
}

// 根据MSDS ID获取急救措施
export function getMsdsFirstAidByMsdsId(msdsId) {
  return request({
    url: '/system/msds/firstaid/msds/' + msdsId,
    method: 'get'
  })
}

// 根据MSDS ID获取成分信息
export function getMsdsComponentByMsdsId(msdsId) {
  return request({
    url: '/system/msds/component/msds/' + msdsId,
    method: 'get'
  })
}

// 根据MSDS ID获取泄漏应急处理
export function getMsdsLeakResponseByMsdsId(msdsId) {
  return request({
    url: '/system/msds/leakResponse/msds/' + msdsId,
    method: 'get'
  })
}

// 根据MSDS ID查询理化特性
export function getMsdsPhysicalChemicalByMsdsId(msdsId) {
  return request({
    url: '/system/msds/physicalchemical/msds/' + msdsId,
    method: 'get'
  })
}

// 根据MSDS ID查询危险性概述
export function getMsdsHazardByMsdsId(msdsId) {
  return request({
    url: '/system/msds/hazard/msds/' + msdsId,
    method: 'get'
  })
}

export function getMsdsExposureControlByMsdsId(msdsId) {
  return request({
    url: '/system/msds/exposure/msds/' + msdsId,
    method: 'get'
  })
}

export function getMsdsHandlingStorageByMsdsId(msdsId) {
  return request({
    url: '/system/msds/handling/msds/' + msdsId,
    method: 'get'
  })
}

// ==========================================================================
// 公共只读接口（游客可访问；带登录态时后端会识别用户身份并放开配额）
// ==========================================================================

// 公共检索列表：未续费用户单次最多返回 3 条，quota 字段返回真实配额与提示
export function publicListMsds(query) {
  return request({
    url: '/system/msds/public/list',
    method: 'get',
    params: query
  })
}

// 公共详情（游客可读）
export function publicGetMsds(id) {
  return request({
    url: '/system/msds/public/' + id,
    method: 'get'
  })
}

// 公共分类标签与真实数量：全部 / 易制毒 / 易制爆 / 剧毒 / 一般
export function publicListCategories(query) {
  return request({
    url: '/system/msds/public/categories',
    method: 'get',
    params: query
  })
}

// 公共统计：文档总量、已打标、未分类、分类数
export function publicStatistics() {
  return request({
    url: '/system/msds/public/statistics',
    method: 'get'
  })
}

// ==========================================================================
// 会员订阅
// ==========================================================================

// 当前登录用户的会员状态与检索配额
export function getMySubscription() {
  return request({
    url: '/system/msds/subscription/my',
    method: 'get'
  })
}

// ==========================================================================
// 公共章节接口（游客可读，详情页各章节）
// ==========================================================================

export function publicGetComponentByMsdsId(msdsId) {
  return request({
    url: '/system/msds/public/component/msds/' + msdsId,
    method: 'get'
  })
}

export function publicGetFirstAidByMsdsId(msdsId) {
  return request({
    url: '/system/msds/public/firstaid/msds/' + msdsId,
    method: 'get'
  })
}

export function publicGetLeakResponseByMsdsId(msdsId) {
  return request({
    url: '/system/msds/public/leakResponse/msds/' + msdsId,
    method: 'get'
  })
}

export function publicGetPhysicalChemicalByMsdsId(msdsId) {
  return request({
    url: '/system/msds/public/physicalchemical/msds/' + msdsId,
    method: 'get'
  })
}

export function publicGetHazardByMsdsId(msdsId) {
  return request({
    url: '/system/msds/public/hazard/msds/' + msdsId,
    method: 'get'
  })
}

export function publicGetExposureControlByMsdsId(msdsId) {
  return request({
    url: '/system/msds/public/exposure/msds/' + msdsId,
    method: 'get'
  })
}

export function publicGetHandlingStorageByMsdsId(msdsId) {
  return request({
    url: '/system/msds/public/handling/msds/' + msdsId,
    method: 'get'
  })
}

export function publicGetDisposalByMsdsId(msdsId) {
  return request({
    url: '/system/msds/public/disposal/msds/' + msdsId,
    method: 'get'
  })
}

