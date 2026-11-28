import io
BT = chr(96)

p = 'aboutproject/PRD/PRD_危化品标签打印模块.md'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(10)

def ins(s, anchor, block):
    assert anchor in s, 'anchor missing: ' + anchor[:40]
    return s.replace(anchor, block + NL + anchor, 1)

s = s.replace('| 版本 | v1.4（法规逐条核实完成；9 个法定象形图换为 UNECE 官方原图；规则引擎 v9） |',
              '| 版本 | v1.5（P1+-b 企业档案解除打印阻断；P2 PDF 归档 / 批量拼版 / 自实现二维码） |', 1)
s = s.replace('| 日期 | 2026-11-27 |', '| 日期 | 2026-11-28 |', 1)

old_status = '| 状态 | P0 打印工作台、P1 补录工作台均已上线并实测通过；'
new_status = ('| 状态 | **2026-11-28 完成 P1+-b 企业档案与 P2**：新增 @@msds_label_supplier@@ 企业档案与批量回填（解除 §4.2.8/§4.2.9 打印阻断）、'
              '@@msds_label_pdf_archive@@ PDF 归档与 A4/卷标拼版、自研二维码编码器（零第三方依赖，zxing 交叉校验 9/9 通过）、'
              'PDFBox 内嵌 Noto Sans SC（OFL）保证中文可读；P0 打印工作台、P1 补录工作台均已上线并实测通过；')
s = s.replace(old_status, new_status, 1)

block57 = '''### 5.7 @@msds_label_supplier@@ — 企业档案（P1+-b，2026-11-28）

库内 @@msds_main@@ 的生产企业字段大量为「无资料」占位值（2801 条），直接导致 GB 15258-2009 §4.2.8（名称/地址/邮编/电话）与 §4.2.9（应急咨询电话）要素缺失、标签无法打印。本表集中维护「单位 → 企业信息」的映射，再批量回填或单条补录。

| 字段 | 说明 |
|---|---|
| supplier_name | 单位名称（唯一），对应 @@msds_main.company_name@@，回填时按**精确匹配** |
| short_name | 单位简称，回填时按**名称包含匹配**（次级） |
| address / zip_code / phone | §4.2.8 地址 / 邮编 / 联系电话 |
| emergency_phone | §4.2.9 应急咨询电话 |
| is_default | 默认档案：未匹配到任何单位时兜底（按业务确认后启用） |
| is_active | 是否启用 |

**回填规则（硬约束）**：只补占位值（无资料/未登记/不详/暂无/待补充/未知/n-a/null/无/--/-），**已有真实值一律不覆盖**；不在标签上编造任何未登记的企业信息。匹配顺序：精确名 → 简称包含 → 默认档案兜底。

### 5.8 @@msds_label_pdf_archive@@ — PDF 归档（P2，2026-11-28）

| 字段 | 说明 |
|---|---|
| msds_id / product_name / cas_number | 关联化学品快照 |
| template_code / label_size | 模板与标签尺寸 |
| file_name / file_path | 归档文件名与绝对路径（落 @@ruoyi.profile@@ 下 @@msds/label/pdf/{yyyyMM}/@@） |
| file_size / file_hash | 字节数与 SHA-256（防篡改/校验） |
| page_count | 页数（单张=1，拼版另计） |
| create_by / create_time | 归档人与时间 |

'''
s = ins(s, '## 6. 法规锁定模型（严格双区，D3）', block57)

block84 = '''### 8.4 P2 接口（@@/system/msds/label/pdf@@）

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | @@/pdf/{msdsId}@@ | 导出单张标签 PDF（浏览器直接下载） | @@system:msds:label:export@@ |
| POST | @@/pdf/batch@@ | 批量拼版 PDF（@@mode=a4@@ / @@mode=roll@@） | @@system:msds:label:export@@ |
| POST | @@/pdf/archive@@ | 生成并归档（落盘 + 写归档记录） | @@system:msds:label:export@@ |
| GET | @@/pdf/archive/list@@ | 归档列表 | @@system:msds:label:export@@ |
| GET | @@/pdf/archive/{id}/download@@ | 下载归档文件 | @@system:msds:label:export@@ |

**阻断口径**：合规校验存在阻断项时，PDF 接口与前端打印按钮**同样阻断**；仅在显式传入 @@warnConfirmed=true@@ 时才允许带警示输出（留痕于打印记录与归档备注）。

'''
s = ins(s, '## 9. 前端交互规格（PC）', block84)

block_p = '''### P1+-d 企业档案：解除 §4.2.8/§4.2.9 打印阻断（2026-11-28）

**问题**：2801 条 MSDS 的生产企业四字段为「无资料」占位值 → 标签合规校验判定缺失 → 打印按钮禁用。

**方案（用户确认口径：档案集中维护 + 批量回填，未匹配项逐条补录）**

1. 新增 @@msds_label_supplier@@ 企业档案表（§5.7）与「企业档案」管理页（菜单 2310，路由 @@/label/supplier@@）。
2. 后端 @@MsdsLabelSupplierServiceImpl#backfillToMsds@@：游标式扫全表 → 精确名/简称/默认档案匹配 → **只填占位值** → 逐条动态 UPDATE。
3. 单条补录：@@PUT /system/msds/label/supplier/msds/{msdsId}@@（工作台或 MSDS 管理页逐条修正）。
4. 合规校验仍按 §4.2.8 四项 + §4.2.9 一项逐条核对（占位值按未登记处理），**不因回填而降低标准**。

**结果**：未匹配到任何档案的化学品仍然阻断（正确行为，须人工补录）；匹配到的恢复可打印。

### P2 PDF 归档 / 批量拼版 / 自实现二维码（2026-11-28）

| # | 交付 | 实现口径 |
|---|---|---|
| 1 | 中文字体 | 内嵌 **Noto Sans SC（OFL 1.1）** 静态 TTF（Regular + Bold，@@<resource>/fonts/@@），PDFBox 运行时子集内嵌；容器无 CJK 字体，不能依赖系统字体 |
| 2 | 象形图位图 | 由 **Commons 渲染的 UNECE 官方 SVG 位图**（1280px PNG，@@<resource>/ghs/GHSxx.png@@）生成 PDF，**非自绘**；出处沿用 @@public/ghs/README.md@@ 登记 |
| 3 | PDF 版式 | 与前端 @@LabelCanvas@@ 同构：边框外 ≥3mm、边框 1mm、象形图 ≥15mm 居右、警示词三色、正文 ≥5pt；正文超出可用高度时自动降级字号（7.1→5.0pt） |
| 4 | 批量拼版 | @@a4@@=A4 多标签自动排布（按标签尺寸算行列）；@@roll@@=卷标连续纸（页宽=标签宽，逐张输出） |
| 5 | 二维码 | **自研** @@QrCodeEncoder@@（ISO/IEC 18004：字节模式 + UTF-8 ECI、版本 1~40 自动选择、GF(256) Reed-Solomon、8 掩码择优、格式/版本 BCH），**零第三方依赖**；PDF 内以矢量方块绘制 |
| 6 | 归档 | @@msds_label_pdf_archive@@ 落盘 + SHA-256 + 页面「标签PDF归档」（菜单 2315） |

**二维码正确性验收**：以 @@zxing-cpp@@ 独立解码器对 9 组用例（ASCII/中文 UTF-8、版本 2~26、含两分组分块 v26、含版本信息 v7+、8 种掩码）逐张解码，**9/9 全部还原原文**；码字流与参考实现（python-qrcode RS 分块表）逐字节一致。

'''
s = ins(s, '## 14. 验收口径', block_p)

old143 = '### 14.3 PDF（P2）' + NL + NL + '必须**实际渲染后目视校验**，不能只看接口 200。中文不得为空白或乱码。'
new143 = old143 + NL + NL + '**2026-11-28 验收结果**：单张标签 PDF 已实际生成并渲染成位图目视校验——中文（名称/危险性说明/防范措施/生产企业信息）正常显示无乱码，警示词三色正确，象形图为法规原图位图，二维码可被 zxing 独立解码。'
assert old143 in s, '14.3 anchor missing'
s = s.replace(old143, new143, 1)

anchor_log = '| 2026-11-27 | v1.4 |'
i = s.find(anchor_log)
assert i > 0
end = s.find(NL, i)
row = ('| 2026-11-28 | v1.5 | **P1+-b 企业档案 + P2 PDF**：新增 @@msds_label_supplier@@ 企业档案与批量回填（只填占位值、不覆盖真实值），'
       '解除 GB 15258 §4.2.8/§4.2.9 打印阻断；新增 @@msds_label_pdf_archive@@ 归档、PDFBox + 内嵌 Noto Sans SC（OFL）出图、A4/卷标批量拼版；'
       '自研 ISO/IEC 18004 二维码编码器（零第三方依赖，zxing 交叉校验 9/9 通过）；新增「标签PDF归档」菜单与工作台「导出/归档 PDF」按钮 |')
s = s[:end] + NL + row + s[end:]

s = s.replace('@@', BT)
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('PRD_UPDATED v1.5 len=', len(s))

p2 = 'aboutproject/PRD/PRD.md'
s2 = io.open(p2, encoding='utf-8', newline='').read()
a2 = '| v1.12 | 2026-11-27 | AI PM | 危化品标签打印 PRD 升 v1.4'
i = s2.find(a2)
assert i > 0
j = s2.find(NL, i)
row2 = ('| v1.13 | 2026-11-28 | AI PM | 危化品标签打印 PRD 升 v1.5：**P1+-b 企业档案**（@@msds_label_supplier@@ + 批量回填，只填占位值，'
        '解除 §4.2.8/§4.2.9 打印阻断）+ **P2 PDF**（PDFBox + 内嵌 Noto Sans SC、Commons 渲染的 UNECE 官方象形图位图、A4/卷标拼版、'
        '@@msds_label_pdf_archive@@ 归档、自研 ISO/IEC 18004 二维码编码器，zxing 交叉校验 9/9 通过） |')
s2 = s2[:j] + NL + row2 + s2[j:]
old_idx = '- [危化品标签打印模块 (PRD_危化品标签打印模块.md)](PRD_危化品标签打印模块.md) — GB 15258-2009 标签要素装配、双区锁定与打印链路（菜单：一级目录「危化品标签」→ 工作台 / 模板 / 补录 / 记录；规则引擎 v9，法规原图象形图 + 危险/警告/注意三词体系；§4.4 法规逐条核实结论）'
new_idx = ('- [危化品标签打印模块 (PRD_危化品标签打印模块.md)](PRD_危化品标签打印模块.md) — GB 15258-2009 标签要素装配、双区锁定与打印链路'
           '（菜单：一级目录「危化品标签」→ 工作台 / 模板 / 补录 / 记录 / 企业档案 / PDF归档；规则引擎 v9，法规原图象形图 + 危险/警告/注意三词体系；'
           '§4.4 法规逐条核实结论；§5.7 企业档案表；§8.4 PDF 接口；P2 PDF 归档与拼版）')
assert old_idx in s2, 'index anchor missing'
s2 = s2.replace(old_idx, new_idx, 1)
s2 = s2.replace('@@', BT)
io.open(p2, 'w', encoding='utf-8', newline='').write(s2)
print('PRDMD_UPDATED v1.13 len=', len(s2))
