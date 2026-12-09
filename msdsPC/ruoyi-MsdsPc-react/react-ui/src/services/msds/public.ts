import { request } from '@umijs/max';

/**
 * MSDS 公共只读接口（游客可读，与移动端 wechatapps 的 api/msds/msds.js 口径一致）。
 *
 * 背景：主表 msds_main 只存化学标识类字段（品名 / CAS / 分子式 / UN 号等），
 * 危险性概述、理化性质等章节数据都在各自的子表里。详情页若只拉主表，
 * 章节字段会全部取不到（历史上 PC 端「理化性质」Tab 就因此长期显示 N/A）。
 */
const publicApi = '/api/system/msds/public';

/** 理化特性（游客可读） */
export async function getPublicPhysicalChemical(msdsId: number) {
  return request<API.Result<API.Msds.MsdsPhysicalChemical>>(`${publicApi}/physicalchemical/msds/${msdsId}`, {
    method: 'GET',
  });
}

/** 危险性概述（游客可读） */
export async function getPublicHazard(msdsId: number) {
  return request<API.Result<API.Msds.MsdsHazard>>(`${publicApi}/hazard/msds/${msdsId}`, {
    method: 'GET',
  });
}

/** 成分信息（游客可读） */
export async function getPublicComponent(msdsId: number) {
  return request<API.Result<API.Msds.MsdsComponent[]>>(`${publicApi}/component/msds/${msdsId}`, {
    method: 'GET',
  });
}
