import { request } from '@umijs/max';
import { resolveBlob } from '@/utils/downloadfile';

/**
 * 危化品标签打印接口
 *
 * 法规依据：GB 15258-2009《化学品安全标签编写规定》
 * 锁定区（名称/象形图/警示词/H/P 语句/供应商与应急电话）全部由后端装配，
 * 前端仅渲染不可编辑；可编辑区仅限批号、生产日期、班次、容器编号、附加说明、Logo、二维码开关。
 */

export interface LabelPictogram { code: string; name: string; svgUrl: string; }

export interface LabelComponent { name?: string; casNumber?: string; content?: string; hazardous?: boolean; }

export interface LabelPrecautionary { prevention: string[]; response: string[]; storage: string[]; disposal: string[]; }

export interface LabelFireFighting { suitable?: string; unsuitable?: string; }

export interface LabelSupplier { name?: string; address?: string; zipCode?: string; phone?: string; emergencyPhone?: string; }

export interface LabelComplianceItem { element: string; clause: string; blocking: boolean; detail?: string; }

export interface LabelCompliance {
  pass: boolean;
  missing: LabelComplianceItem[];
  warnings: LabelComplianceItem[];
  /** 待补录项（企业档案等运维数据，不阻断打印输出） */
  pending?: LabelComplianceItem[];
}

export interface LabelDTO {
  msdsId: number;
  productName?: string;
  productEnglishName?: string;
  casNumber?: string;
  msdsCode?: string;
  molecularFormula?: string;
  components: LabelComponent[];
  unNumber?: string;
  cnNumber?: string;
  signalWord?: string;
  pictograms: LabelPictogram[];
  hazardStatements: string[];
  precautionary: LabelPrecautionary;
  fireFighting: LabelFireFighting;
  supplier: LabelSupplier;
  msdsPrompt?: string;
  msdsQrUrl?: string;
  elementSource?: string;
  ruleVersion?: string;
  confidence?: string;
  confirmed?: boolean;
  compliance: LabelCompliance;
  templateCode?: string;
  templateName?: string;
  labelWidthMm?: number;
  labelHeightMm?: number;
  simplified?: boolean;
  standardRef?: string;
}

export interface LabelTemplate {
  id: number;
  templateCode: string;
  templateName: string;
  standardRef?: string;
  labelWidthMm: number;
  labelHeightMm: number;
  simplified: number;
  isSystem: number;
  remark?: string;
}

export interface LabelEditable {
  batchNo?: string;
  productionDate?: string;
  shift?: string;
  containerNo?: string;
  extraNote?: string;
  logoUrl?: string;
  showQrCode?: boolean;
}

export interface LabelDesign {
  id?: number;
  userId?: number;
  designName?: string;
  msdsId?: number;
  templateId?: number;
  editableJson?: string;
  isDefault?: number;
}

export interface LabelPrintLog {
  id?: number;
  msdsId?: number;
  templateId?: number;
  batchNo?: string;
  printCount?: number;
  labelSize?: string;
  warnConfirmed?: number;
  printTime?: string;
  operator?: string;
  /** 化学品名称（联表带出） */
  productName?: string;
  casNumber?: string;
}

export interface ChemicalOption {
  id: number;
  productName: string;
  casNumber?: string;
  productEnglishName?: string;
  hazardCategory?: string;
}

const api = '/api/system/msds/label';

/** 标签预览数据（锁定区 + 可编辑区 schema + 合规校验） */
export async function getLabelPreview(msdsId: number, templateId?: number) {
  return request<{ code: number; msg: string; data: LabelDTO }>(api + '/preview/' + msdsId, {
    method: 'GET',
    params: { templateId },
  });
}

/** 标签模板列表 */
export async function getLabelTemplates() {
  return request<{ code: number; msg: string; data: LabelTemplate[] }>(api + '/templates', {
    method: 'GET',
  });
}

/** 法规要素 */
export async function getLabelElements(msdsId: number) {
  return request<{ code: number; msg: string; data: any }>(api + '/elements/' + msdsId, {
    method: 'GET',
  });
}

/** 合规校验 */
export async function getLabelCompliance(msdsId: number) {
  return request<{ code: number; msg: string; data: LabelCompliance }>(api + '/compliance/' + msdsId, {
    method: 'GET',
  });
}

/** 我的标签方案 */
export async function getLabelDesigns(msdsId: number) {
  return request<{ code: number; msg: string; data: LabelDesign[] }>(api + '/design/' + msdsId, {
    method: 'GET',
  });
}

/** 保存标签方案（只接受可编辑区字段） */
export async function saveLabelDesign(design: LabelDesign) {
  return request<{ code: number; msg: string; data: number }>(api + '/design', {
    method: 'POST',
    data: design,
  });
}

/** 删除标签方案 */
export async function removeLabelDesign(id: number) {
  return request<{ code: number; msg: string; data: number }>(api + '/design/' + id, {
    method: 'DELETE',
  });
}

/** 记录打印（后端校验配额） */
export async function recordLabelPrint(log: LabelPrintLog) {
  return request<{ code: number; msg: string; data: number }>(api + '/print-log', {
    method: 'POST',
    data: log,
  });
}

/**
 * 标签企业档案
 *
 * <p>库内 msds_main 的企业字段大量为「无资料」占位值，导致 4.2.8 / 4.2.9 要素缺失、
 * 标签无法通过合规校验。本模块集中维护单位 → 企业五字段的对应关系，
 * 再批量回填或单条补录；不在标签上编造任何未登记的企业信息。</p>
 */
export interface LabelSupplierRecord {
  id?: number;
  /** 单位名称（对应 msds_main.company_name） */
  supplierName?: string;
  /** 单位简称（用于名称包含匹配） */
  shortName?: string;
  /** 地址（4.2.8） */
  address?: string;
  /** 邮政编码（4.2.8） */
  zipCode?: string;
  /** 联系电话（4.2.8） */
  phone?: string;
  /** 应急咨询电话（4.2.9） */
  emergencyPhone?: string;
  /** 是否默认档案（未匹配时兜底） */
  isDefault?: number;
  isActive?: number;
  /** 关联化学品数量（统计） */
  msdsCount?: number;
  remark?: string;
}
/** 企业档案列表 */
export async function getLabelSuppliers(params?: { supplierName?: string }) {
  return request<{ code: number; msg: string; rows: LabelSupplierRecord[]; total: number }>(
    api + '/supplier/list',
    { method: 'GET', params },
  );
}
/** 新增企业档案 */
export async function addLabelSupplier(data: LabelSupplierRecord) {
  return request<{ code: number; msg: string }>(api + '/supplier', { method: 'POST', data });
}
/** 修改企业档案 */
export async function updateLabelSupplier(data: LabelSupplierRecord) {
  return request<{ code: number; msg: string }>(api + '/supplier', { method: 'PUT', data });
}
/** 删除企业档案 */
export async function removeLabelSupplier(id: number) {
  return request<{ code: number; msg: string }>(api + '/supplier/' + id, { method: 'DELETE' });
}
/** 批量回填：把企业档案写回 msds_main（只填占位值，不覆盖已有真实值） */
export async function backfillLabelSuppliers() {
  return request<{ code: number; msg: string; data: any }>(api + '/supplier/backfill', { method: 'POST' });
}
/** 单条补录某个化学品的企业信息 */
export async function updateMsdsSupplierInfo(msdsId: number, data: Partial<LabelSupplierRecord>) {
  return request<{ code: number; msg: string }>(api + '/supplier/msds/' + msdsId, { method: 'PUT', data });
}
/* ---------------- 管理侧：法规要素补录 / 批量推导 / 打印记录 ---------------- */

/** 法规要素（补录工作台行数据；H/P 语句以 JSON 字符串存储） */
export interface LabelElement {
  id?: number;
  msdsId?: number;
  signalWord?: string;
  pictogramCodes?: string;
  /** JSON 数组字符串，如 ["易燃","高腐蚀性"] */
  hazardStatements?: string;
  /** JSON 对象字符串，如 {"prevention":[],"response":[],"storage":[],"disposal":[]} */
  precautionaryStatements?: string;
  fireFightingNote?: string;
  elementSource?: string;
  ruleVersion?: string;
  confidence?: string;
  confirmed?: number;
  confirmedBy?: string;
  confirmedTime?: string;
  /** 化学品名称（联表带出） */
  productName?: string;
  casNumber?: string;
  hazardCategory?: string;
}

/** 补录工作台看板统计 */
export interface LabelElementStatistics {
  chemicalTotal?: number;
  elementTotal?: number;
  confirmed?: number;
  pending?: number;
  lowConfidence?: number;
  midConfidence?: number;
  highConfidence?: number;
  noPictogram?: number;
  noHazardStatement?: number;
}

/** 批量推导结果（游标式） */
export interface LabelBatchInferResult {
  total?: number;
  inferred?: number;
  skipped?: number;
  upToDate?: number;
  lastId?: number;
  done?: boolean;
  confirmed?: number;
  pending?: number;
}

/** 待人工确认队列（分页参数 current / pageSize） */
export async function getLabelPendingElements(params?: {
  current?: number;
  pageSize?: number;
  confidence?: string;
  keyword?: string;
}) {
  return request<{ code: number; msg: string; rows: LabelElement[]; total: number }>(
    api + '/elements/pending',
    { method: 'GET', params },
  );
}

/** 待确认条数（与队列同条件） */
export async function getLabelPendingCount(params?: { confidence?: string; keyword?: string }) {
  return request<{ code: number; msg: string; data: number }>(api + '/elements/pending-count', {
    method: 'GET',
    params,
  });
}

/** 补录工作台看板统计 */
export async function getLabelElementStatistics() {
  return request<{ code: number; msg: string; data: LabelElementStatistics }>(
    api + '/elements/statistics',
    { method: 'GET' },
  );
}

/** 批量规则推导（游标式，循环调用直到 done=true） */
export async function batchInferLabelElements(afterId?: number, limit = 200) {
  return request<{ code: number; msg: string; data: LabelBatchInferResult }>(
    api + '/elements/batch-infer',
    { method: 'POST', params: { afterId, limit } },
  );
}

/** 单条规则推导（force=true 时覆盖人工确认结果） */
export async function inferLabelElement(msdsId: number, force = false) {
  return request<{ code: number; msg: string; data: LabelElement }>(
    api + '/elements/infer',
    { method: 'POST', params: { msdsId, force } },
  );
}

/** 人工确认 / 修订法规要素（后端置 confirmed=1） */
export async function saveLabelElement(element: LabelElement) {
  return request<{ code: number; msg: string; data: number }>(api + '/elements', {
    method: 'POST',
    data: element,
  });
}

/** 打印记录列表（分页参数 current / pageSize） */
export async function getLabelPrintLogs(params?: {
  current?: number;
  pageSize?: number;
  operator?: string;
  batchNo?: string;
  msdsId?: number;
}) {
  return request<{ code: number; msg: string; rows: LabelPrintLog[]; total: number }>(
    api + '/log/list',
    { method: 'GET', params },
  );
}

/** 化学品选择（标签模块自有查询，权限 system:msds:label:query） */
export async function getLabelChemicals(keyword?: string, limit = 30) {
  return request<{ code: number; msg: string; rows: ChemicalOption[]; total: number }>(
    api + '/chemicals',
    { method: 'GET', params: { keyword, limit } },
  );
}

/* ---------------- P2：PDF 导出 / 批量拼版 / 归档 ---------------- */
/** 标签 PDF 归档记录 */
export interface LabelPdfArchive {
  id: number;
  msdsId: number;
  productName?: string;
  casNumber?: string;
  templateCode?: string;
  labelSize?: string;
  fileName?: string;
  filePath?: string;
  fileSize?: number;
  fileHash?: string;
  pageCount?: number;
  createBy?: string;
  createTime?: string;
}
/** PDF 归档列表 */
export async function getLabelPdfArchives(params?: { msdsId?: number; productName?: string }) {
  return request<{ code: number; msg: string; rows: LabelPdfArchive[]; total: number }>(
    api + '/pdf/archive/list',
    { method: 'GET', params },
  );
}
/** 生成并归档单张标签 PDF */
export async function archiveLabelPdf(data: {
  msdsId: number;
  templateId?: number;
  editable?: LabelEditable;
  warnConfirmed?: boolean;
}) {
  return request<{ code: number; msg: string; data: any }>(api + '/pdf/archive', { method: 'POST', data });
}
/** 导出单张标签 PDF（浏览器直接下载） */
export async function downloadLabelPdf(msdsId: number, templateId?: number, warnConfirmed?: boolean) {
  const res: any = await request(api + '/pdf/' + msdsId, {
    method: 'GET',
    params: { templateId, warnConfirmed },
    responseType: 'blob',
    getResponse: true,
  });
  resolveBlob(res, 'application/pdf');
}
/** 批量拼版 PDF（mode: a4=A4 拼版，roll=卷标连续纸） */
export async function downloadLabelBatchPdf(
  msdsIds: number[],
  templateId?: number,
  mode: 'a4' | 'roll' = 'a4',
  warnConfirmed?: boolean,
) {
  const res: any = await request(api + '/pdf/batch', {
    method: 'POST',
    data: { msdsIds, templateId, mode, warnConfirmed },
    responseType: 'blob',
    getResponse: true,
  });
  resolveBlob(res, 'application/pdf');
}
/** 下载已归档的 PDF 文件 */
export async function downloadLabelPdfArchive(id: number) {
  const res: any = await request(api + '/pdf/archive/' + id + '/download', {
    method: 'GET',
    responseType: 'blob',
    getResponse: true,
  });
  resolveBlob(res, 'application/pdf');
}
