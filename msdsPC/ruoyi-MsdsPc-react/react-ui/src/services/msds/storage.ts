import { request } from '@umijs/max';

/**
 * 危化品仓储台账与真实落位接口
 * 四级模型：房间-柜-层-位；落位合规依据 GB 15603-2022 §3.3/3.4/3.5。
 */

const base = '/api/system/msds/storage';

// ---- 概览 / 树 ----
export async function getStorageOverview() {
  return request<API.Result>(`${base}/overview`, { method: 'GET' });
}
export async function getStorageTree(params?: any) {
  return request<API.Result>(`${base}/tree`, { method: 'GET', params });
}

// ---- 四级台账 ----
export async function listRooms(params?: any) {
  return request<API.Result>(`${base}/room/list`, { method: 'GET', params });
}
export async function addRoom(data: any) {
  return request<API.Result>(`${base}/room`, { method: 'POST', data });
}
export async function editRoom(data: any) {
  return request<API.Result>(`${base}/room`, { method: 'PUT', data });
}
export async function removeRoom(id: number) {
  return request<API.Result>(`${base}/room/${id}`, { method: 'DELETE' });
}

export async function listCabinets(params?: any) {
  return request<API.Result>(`${base}/cabinet/list`, { method: 'GET', params });
}
export async function addCabinet(data: any) {
  return request<API.Result>(`${base}/cabinet`, { method: 'POST', data });
}
export async function editCabinet(data: any) {
  return request<API.Result>(`${base}/cabinet`, { method: 'PUT', data });
}
export async function removeCabinet(id: number) {
  return request<API.Result>(`${base}/cabinet/${id}`, { method: 'DELETE' });
}

export async function listLayers(params?: any) {
  return request<API.Result>(`${base}/layer/list`, { method: 'GET', params });
}
export async function addLayer(data: any) {
  return request<API.Result>(`${base}/layer`, { method: 'POST', data });
}
export async function editLayer(data: any) {
  return request<API.Result>(`${base}/layer`, { method: 'PUT', data });
}
export async function removeLayer(id: number) {
  return request<API.Result>(`${base}/layer/${id}`, { method: 'DELETE' });
}

export async function listSlots(params?: any) {
  return request<API.Result>(`${base}/slot/list`, { method: 'GET', params });
}
export async function addSlot(data: any) {
  return request<API.Result>(`${base}/slot`, { method: 'POST', data });
}
export async function generateSlots(data: any) {
  return request<API.Result>(`${base}/slot/generate`, { method: 'POST', data });
}
export async function editSlot(data: any) {
  return request<API.Result>(`${base}/slot`, { method: 'PUT', data });
}
export async function removeSlot(id: number) {
  return request<API.Result>(`${base}/slot/${id}`, { method: 'DELETE' });
}

// ---- 落位业务 ----
export async function checkPlacement(data: any) {
  return request<API.Result>(`${base}/check`, { method: 'POST', data });
}
export async function placeChemical(data: any) {
  return request<API.Result>(`${base}/place`, { method: 'POST', data });
}
export async function moveChemical(data: any) {
  return request<API.Result>(`${base}/move`, { method: 'POST', data });
}
export async function outChemical(data: any) {
  return request<API.Result>(`${base}/out`, { method: 'POST', data });
}

// ---- 查询 / 巡检 / 推荐 ----
export async function locateByMsds(msdsId: number) {
  return request<API.Result>(`${base}/locate/${msdsId}`, { method: 'GET' });
}
export async function getSlotDetail(params: { slotCode?: string; slotId?: number }) {
  return request<API.Result>(`${base}/slotDetail`, { method: 'GET', params });
}
export async function runAudit() {
  return request<API.Result>(`${base}/audit`, { method: 'GET' });
}
export async function recommendSlots(data: any) {
  return request<API.Result>(`${base}/recommend`, { method: 'POST', data });
}
export async function listLogs(params?: any) {
  return request<API.Result>(`${base}/log/list`, { method: 'GET', params });
}
export async function importLedger(rows: any[]) {
  return request<API.Result>(`${base}/import`, { method: 'POST', data: rows });
}

/** 落位合规等级语义（与后端 storageMode 对应） */
export const MODE_META: Record<string, { label: string; color: string }> = {
  ISOLATED: { label: '隔离(同房间即可)', color: '#389e0d' },
  CUT_OFF: { label: '隔开(须不同柜)', color: '#d46b08' },
  DETACHED: { label: '分离(须不同房间)', color: '#cf1322' },
  VIOLATION: { label: '违规', color: '#cf1322' },
};

export const LEVEL_META: Record<string, { label: string; color: string }> = {
  TABOO: { label: '禁忌', color: '#cf1322' },
  SEPARATE: { label: '分离', color: '#d4380d' },
  CUT_OFF: { label: '隔开', color: '#d46b08' },
  SEGREGATED: { label: '可混存', color: '#389e0d' },
  UNKNOWN: { label: '人工复核', color: '#64748b' },
};

/** 柜类型选项 */
export const CABINET_TYPES = [
  '酸类柜', '碱类柜', '氧化剂柜', '易燃有机柜', '遇水反应品柜',
  '剧毒品柜', '腐蚀品柜', '爆炸品专库', '通风柜', '防爆柜', '一般试剂柜',
];
