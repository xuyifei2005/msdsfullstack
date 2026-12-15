import { request } from '@umijs/max';
import { resolveBlob } from '@/utils/downloadfile';

/**
 * 配伍禁忌与储存建议接口
 * 判定依据 GB 15603-2022 附录A + §5.9/5.10 + 实验室通行规则。
 */

const base = '/api/system/msds/compat';

export interface CompatInputItem {
  name: string;
  cas?: string;
  quantity?: string;
}

export interface CompatResultItem {
  lineNo: number;
  inputName: string;
  inputCas?: string;
  quantity?: string;
  msdsId?: number | null;
  productName?: string;
  matched: number;
  matchType?: string;
  hazardCategory?: string;
  sceneTags?: string;
  warning?: string;
}

export interface CompatPair {
  itemA: number;
  itemB: number;
  nameA: string;
  nameB: string;
  level: string;
  storageMode?: string;
  basis?: string;
  confidence?: string;
  remark?: string;
}

export interface CompatZone {
  zone: string;
  members: string[];
}

export interface CompatResult {
  items: CompatResultItem[];
  pairs: CompatPair[];
  layout: CompatZone[];
  summary: {
    itemCount: number;
    matchedCount: number;
    unmatchedCount: number;
    tabooCount: number;
  };
  ruleVersion: string;
  disclaimer: string;
}

/** 分析清单（实时预览，不落库） */
export async function analyzeCompat(data: { items: CompatInputItem[]; sourceType?: string }) {
  return request<API.Result<CompatResult>>(`${base}/analyze`, {
    method: 'POST',
    data,
  });
}

/** 保存分析单 */
export async function saveCompat(data: { result: CompatResult; analysisNo?: string; sourceType?: string }) {
  return request<API.Result<number>>(`${base}/save`, {
    method: 'POST',
    data,
  });
}

/** 分析记录列表 */
export async function listCompatAnalysis(params: any) {
  return request<API.TableDataInfo<any>>(`${base}/list`, { method: 'GET', params });
}

/** 分析单详情 */
export async function getCompatDetail(id: number) {
  return request<API.Result<any>>(`${base}/${id}`, { method: 'GET' });
}

/** 单品配伍反查 */
export async function getCompatForMsds(msdsId: number) {
  return request<API.Result<any>>(`${base}/forMsds/${msdsId}`, { method: 'GET' });
}

/** 导出分析单 PDF */
export async function exportCompatPdf(id: number) {
  const res: any = await request(`${base}/exportPdf/${id}`, {
    method: 'GET',
    responseType: 'blob',
    getResponse: true,
  });
  return resolveBlob(res, 'application/pdf');
}

// ---- 规则库 ----
export async function listCompatRules(params: any) {
  return request<API.TableDataInfo<any>>(`${base}/rule/list`, { method: 'GET', params });
}
export async function getCompatRule(id: number) {
  return request<API.Result<any>>(`${base}/rule/${id}`, { method: 'GET' });
}
export async function addCompatRule(data: any) {
  return request<API.Result<any>>(`${base}/rule`, { method: 'POST', data });
}
export async function editCompatRule(data: any) {
  return request<API.Result<any>>(`${base}/rule`, { method: 'PUT', data });
}
export async function removeCompatRule(ids: string) {
  return request<API.Result<any>>(`${base}/rule/${ids}`, { method: 'DELETE' });
}

/** 等级中文与颜色语义 */
export const LEVEL_META: Record<string, { label: string; color: string; mode: string }> = {
  TABOO: { label: '禁忌', color: '#cf1322', mode: '隔开/分离' },
  SEPARATE: { label: '分离储存', color: '#d4380d', mode: '分离' },
  CUT_OFF: { label: '隔开储存', color: '#d46b08', mode: '隔开' },
  SEGREGATED: { label: '隔离储存', color: '#389e0d', mode: '隔离' },
  UNKNOWN: { label: '人工复核', color: '#64748b', mode: '-' },
};
