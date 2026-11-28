import io
p = 'msdsPC/ruoyi-MsdsPc-react/react-ui/src/services/msds/label.ts'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(13) + chr(10)

supplier = '''/**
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

'''

pdf = '''/* ---------------- P2：PDF 导出 / 批量拼版 / 归档 ---------------- */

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
'''

def to_crlf(text):
    return text.replace(chr(10), NL).replace(NL + NL, NL)

if 'LabelSupplierRecord' not in s:
    anchor = '/* ---------------- 管理侧：法规要素补录 / 批量推导 / 打印记录 ---------------- */'
    assert anchor in s, 'anchor missing'
    s = s.replace(anchor, to_crlf(supplier) + anchor, 1)
if 'resolveBlob' not in s:
    s = s.replace("import { request } from '@umijs/max';",
                  "import { request } from '@umijs/max';" + NL + "import { resolveBlob } from '@/utils/downloadfile';", 1)
if 'LabelPdfArchive' not in s:
    s = s.rstrip(NL) + NL + NL + to_crlf(pdf)
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('FE_PATCHED supplier=', 'LabelSupplierRecord' in s, 'pdf=', 'LabelPdfArchive' in s, 'len=', len(s))
