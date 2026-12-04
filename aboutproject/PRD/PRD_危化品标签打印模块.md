# PRD · 危化品标签打印模块

| 项 | 值 |
|---|---|
| 版本 | v1.8（新增：上游脱敏占位值识别 —— 企业档案五项命中脱敏值即按未登记处理，印「（待补录）」而非假值） |
| 日期 | 2026-12-01 |
| 状态 | **2026-11-28 完成 P1+-b 企业档案与 P2**：新增 `msds_label_supplier` 企业档案与批量回填（解除 §4.2.8/§4.2.9 打印阻断）、`msds_label_pdf_archive` PDF 归档与 A4/卷标拼版、自研二维码编码器（零第三方依赖，zxing 交叉校验 9/9 通过）、PDFBox 内嵌 Noto Sans SC（OFL）保证中文可读；P0 打印工作台、P1 补录工作台均已上线并实测通过；菜单已重组为一级目录「危化品标签」；**2026-11-27 完成法规逐条核实**：9 个法定象形图换为 UNECE 官方原图（禁止自绘替代）、警示词改为 GB 15258-2009 §4.2.2 的「危险/警告/注意」三词体系、撤销水生毒性误升危险、毒理阈值改用 GB 30000.18-2013 法定值、象形图与信号词配套性违例归零；规则引擎现为 GB15258-2009.v9，全量 2845 条推导完成；**2026-12-01 企业档案改为「待补录」不阻断打印**：企业名称/地址/邮编/联系电话/应急咨询电话五项由 `missing`（阻断）移入新增的 `pending`（不阻断），标签缺项处显式印「（待补录）」，真正的法规要素（象形图、危险性说明、警示词等）缺失仍照常阻断；**2026-12-01 追加上游脱敏占位值识别**：上游数据集自带的 37 条脱敏企业信息（假地址 / 假应急电话）经识别后一律按未登记处理，落 `pending` 印「（待补录）」，不再印上实物标签；回填侧同步走严格口径，脱敏值可被企业档案里的真实值覆盖 |
| 关联文档 | [PRD_移动端MSDS仓库与会员体系.md](PRD_移动端MSDS仓库与会员体系.md) · [PRD_会员自助续费支付接入方案.md](PRD_会员自助续费支付接入方案.md) · [标签法规要素评测报告_2026-11-26.md](标签法规要素评测报告_2026-11-26.md) · [PRD.md](PRD.md) |
| 法规依据 | GB 15258-2009《化学品安全标签编写规定》（现行有效，修订中，项目号 20243079-Q-339） |

---

## 1. 目标

给系统增加**危化品标签打印**模块，形成「查 MSDS → 生成合规标签 → 编辑补充 → 预览 → 打印/归档 → 移动端分享」的闭环：

> 选化学品 → 系统按法规自动装配标签法定要素 → 用户只编辑非法规字段（批号/日期/班次/附加说明）→ 实时预览 → 浏览器打印（所见即所得）或导出 PDF 归档 → 手机端可查看预览图并分享。

**商业落点**：标签打印纳入会员配额与计费体系，成为订阅制之外的增值付费点。

**设计底线**：法规要求的内容**不允许用户设计**——不是靠前端置灰，而是后端装配 + 后端二次校验，前端被绕过也改不了。

---

## 2. 现状实测盘点（2026-11-26，线上库 `msds_dev`）

### 2.1 已经具备的（可直接作为标签原料）

| 数据 | 表 | 有值条数 | 说明 |
|---|---|---|---|
| 化学品名称/英文名/CAS | `msds_main` | 2845 / 2845 | 全覆盖 |
| 企业名称/地址/电话/应急电话 | `msds_main` | **2801 条是字面量「无资料」** | 仅 44 条有真实值，见 §2.2 占位值 |
| 危险性类别 | `msds_hazard.hazard_category` | 2843 | 形如「第6.1类毒害品」 |
| 健康危害 | `msds_hazard.health_hazards` | 2439 | |
| 侵入途径 | `msds_hazard.exposure_routes` | 2642 | |
| 环境危害 | `msds_hazard.environmental_hazards` | 2592 | |
| 燃爆危险 | `msds_hazard.fire_explosion_hazards` | 2701 | |
| 操作处置注意事项 | `msds_handling_storage.handling_precautions` | 2845 | |
| 储存注意事项 | `msds_handling_storage.storage_precautions` | 2842 | |
| 适用灭火介质 | `msds_fire_fighting.suitable_extinguishing_media` | 2818 | |
| 泄漏应急程序 | `msds_leak_response.emergency_procedures` | 2836 | 其余列全空 |
| 呼吸/眼/手防护 | `msds_exposure_control` | 2362 / 2821 / 2534 | |
| 危险货物编号 CN No. | `msds_transportation.dangerous_goods_number` | 2759 | |
| UN 编号 | `msds_transportation.un_number` | 2777 | |
| 包装类别 | `msds_transportation.packing_group` | 2468 | |
| 法规信息 | `msds_regulatory.regulatory_info` | 2519 | |
| 剧毒/易制毒/易制爆名录 | `msds_chemical_category_tag` | 213 个文档 | |
| 组分表 | `msds_component` | 2814 | |

> 上述「原料」已足够装配出 GB 15258-2009 要求的 9 项内容要素中的大部分。

### 2.2 占位值污染：字段「非空」不等于「有值」（2026-11-26 实测追加）

数据源用字面量 `无资料` 表示未登记。这类值**非空**，按普通填充率统计会得出「全覆盖」的错误结论，
但印到标签上就是合规事故。实测分布：

| 字段 | 「无资料」条数 |
|---|---|
| `msds_main.company_name` / `company_address` / `contact_phone` / `emergency_phone` | **2801 / 2845（98.4%）** |
| `msds_transportation.un_number` | 703 |
| `msds_disposal.disposal_method` | 581 |
| `msds_handling_storage.handling_precautions` | 443 |
| `msds_transportation.dangerous_goods_number` | 426 |
| `msds_physical_chemical.molecular_formula` | 24 |
| `msds_hazard.hazard_category` | 110 |
| `msds_main.product_name` / `product_english_name` | 0（真实完整） |

**处理口径**：`MsdsLabelServiceImpl#clean` 把 `无资料/未登记/不详/暂无/待补充/-/N/A` 等占位值一律视为未登记 →
① DTO 中返回 null，标签显示「本档未登记生产企业信息」而非印出「无资料」；
② 合规校验把这类字段判为**缺失（阻断）**，而不是「已填」。

### 2.3 阻断性缺口（本模块必须自己解决）

| 缺口 | 实测 | 后果 |
|---|---|---|
| 危险性说明（H 语句） | `msds_hazard.hazard_description` = **0 条有值** | 标签 4.2.3 无内容 |
| 防范措施（P 语句） | `msds_hazard.prevention_measures` = **0 条有值** | 标签 4.2.4 无内容 |
| 警示词 | `msds_hazard.warning_word` = **0 条有值** | 标签 4.2.2 无内容 |
| GHS 象形图关联 | `msds_ghs_hazard` = **0 行**；`ghs_hazard_class` 仅 12 条 | 标签 4.2.1.5 无内容 |
| 运输危险类别 | `msds_transportation.transport_hazard_class` = 0 | 主次危险性排序无法判定 |
| 正确运输名称 | `msds_transportation.proper_shipping_name` = 0 | 4.2.1.4 只能给编号 |

**结论**：库里**没有现成的法规要素**，必须新建「法规要素层」并实现推导 + 人工确认，否则标签印出来是空壳。这是本模块真正的技术门槛，不是 UI。

### 2.4 工程侧已知坑（必须规避）

1. **现有 MSDS 导出 PDF 中文渲染是坏的**：`MsdsExportServiceImpl.java:283` 用 `StandardFonts.HELVETICA`（注释写着"中文字体：使用标准字体"），Helvetica 无中文字形。依赖里已有 `com.itextpdf:font-asian`，可改用 CID 字体或嵌入 TTF。→ 标签 PDF **不复用**这条路径；老路径问题列 P5 单独修。
2. **小程序不支持内联 SVG**（CLAUDE.md 已记录）→ GHS 象形图必须做成 PNG 静态资源供小程序使用。
3. **配额查询必须放在 `PageHelper.startPage()` 之前**（CLAUDE.md 记）→ 本模块不走分页，无此坑，但新增列表接口时注意。
4. Windows 挂载盘 `mvn package` 需 40+ 分钟 → 后端构建走「tar 进容器本地盘 → 容器内编译 → 拷回 jar」。

---

## 3. 已确认的四项架构决策

| # | 决策 | 口径 |
|---|---|---|
| D1 | 打印通道 | **浏览器打印为主 + 后端 PDF 归档**：DOM 所见即所得、支持标签机自定义纸张；PDF 用于批量、归档、分享 |
| D2 | 法规要素补齐 | **规则引擎推导 + 人工确认入库**：自动给建议值，人工复核后落库并锁定，规则不再覆盖 |
| D3 | 编辑边界 | **严格双区锁定**：法规区只读，仅开放批号/生产日期/班次/附加说明/尺寸/Logo/二维码 |
| D4 | 商业化 | **纳入会员配额，超出计费**：游客与未续费用户有免费额度，超出引导续费 |

### 3.1 为什么选「后端装配 + 前端版式」

| 方案 | 做法 | 否决理由 |
|---|---|---|
| 纯前端组装 | 前端拉各章数据本地拼标签 | 规则引擎无法批量跑 2845 条；手机端要重写一遍 |
| 纯后端渲染 | 后端直接出图/出 PDF | 编辑交互做不了；标签机自定义纸张受限 |
| **后端装配 + 前端版式** | 后端输出标准化 `LabelDTO`（含锁定区、象形图、已装配法规短语），前端只做版式渲染与编辑 | **采用**：法规规则唯一来源，移动端天然复用同一份 DTO |

---

## 4. 法规依据与锁定清单

### 4.1 GB 15258-2009 内容要素（9 项，全部进入标签）

| 条款 | 要素 | 本模块取数来源 |
|---|---|---|
| 4.2.1.1 | 名称（中文 + 英文，醒目居正上方） | `msds_main.product_name / product_english_name` |
| 4.2.1.2 | 分子式（居名称下方，混合物可略） | `msds_physical_chemical.molecular_formula` |
| 4.2.1.3 | 化学成分及组成 | `msds_component` |
| 4.2.1.4 | UN No. / CN No. | `msds_transportation.un_number / dangerous_goods_number` |
| 4.2.1.5 | 标志＝GB 30000 危险象形图（最多 2 个，居标签右边） | `msds_label_element.pictogram_codes` |
| 4.2.2 | 警示词（危险 / 警告 / 注意 三词，位于名称下方） | `msds_label_element.signal_word` |
| 4.2.3 | 危险性概述（居警示词下方） | `msds_label_element.hazard_statements` |
| 4.2.4 | 安全措施（处置/搬运/储存/使用 + 救护） | `msds_label_element.precautionary_statements` |
| 4.2.5 | 灭火（有效灭火剂 / 禁用灭火剂 / 注意事项） | `msds_fire_fighting` |
| 4.2.6 | 批号（生产日期 ××××年××月××日 + 班次 ××） | **可编辑区** |
| 4.2.7 | 提示索取安全技术说明书 | 固定文案 + MSDS 二维码 |
| 4.2.8 | 生产企业名称、地址、邮编、电话 | `msds_main.company_*` |
| 4.2.9 | 应急咨询电话（企业 + 国家化学事故应急咨询电话） | `msds_main.emergency_phone` + 配置项 |

### 4.2 制作与使用要求（写进渲染规则，不可违背）

- **5.3 印刷**：标签边缘加**黑色边框**，**边框宽度 ≥1mm**，**边框外留 ≥3mm 空白**；印刷清晰，材料耐用防水。
- **5.2 颜色**：象形图按 GB 13690（白底、黑符号、红框）；正文用与底色反差明显的颜色，一般黑白。
- **6.1 使用**：粘贴/挂拴/喷印在包装或容器**明显位置**；多层包装原则上内外都贴（外包装为透明衬里等例外）。
- **6.2 位置**：桶瓶 → 侧身；箱状 → 端面或侧面明显处；袋捆 → 明显处；集装箱 → 四个侧面。
- **4.3 简化标签**：容积 ≤100mL 的小包装允许简化（化学品标识、象形图、信号词、危险性说明、应急咨询电话、供应商名称及联系电话等）。
- **象形图互斥规则**：用骷髅交叉骨则不出现感叹号；用腐蚀则不以感叹号表示皮肤/眼刺激；物理危险象形图顺序按 GB 12268 主次危险性确定；**每种化学品最多 2 个标志**。
- **象形图必须使用法规原图**：采用 GB 30000 系列（即 GB 13690）规定的 9 个法定象形图，图形取联合国 UNECE 官方发布的原始矢量，**禁止自绘替代**（自绘图形在形状比例与细节上均不合规）。出处与授权见 §5.6。
- **信号词与象形图配套**：出现象形图即必须有信号词；唯一例外是纯环境危害（仅 GHS09，GB 30000.28 不设信号词）。
- **危险性说明顺序**：多种危险性全部出现，按 理化危险 → 健康危险 → 环境危害 排列。

### 4.3 附录 A / B 短语库（自动装配的核心资产）

GB 15258-2009 附录 A 提供 **A01–A246 危险性概述常用短语**，附录 B 提供 **B01–B95 安全措施常用短语**。标准要求「相同含义应用相同文字和图形表示」。

本模块将其落表 `msds_label_phrase`，作为规则引擎的**受控输出词表**——保证自动生成的标签用词与国标一致，而不是自由发挥。种子脚本内置常用子集（覆盖 §7.4 引用的全部编号区间），全量短语以独立导入脚本 `msds_ext_label_phrase_full.sql` 补充。

---

### 4.4 法规核实结论（2026-11-27 逐条核实）

**核实方式**：抓取 GB 15258-2009 全文逐条比对；用山东省应急管理厅公开的 **GB 30000.18-2013 官方 PDF** 核对 GB 30000 系列的分部结构与急性毒性表 1；用 UNECE 官方 GHS 象形图页核对象形图出处。

#### 4.4.1 GB 15258-2009 原文要点（实现依据）

| 条款 | 原文要点 |
|---|---|
| 前言 | 本标准 4.1、4.2、4.3、5.1、5.2、5.4.1、5.4.2 为**强制性**，其余为推荐性；附录 A/B/C 均为**资料性附录**；对应 GHS 第二修订版，一致性程度「非等效」 |
| 3.1 / 3.2 / 3.3 | 剧毒品 / 有毒品 / 有害品的 LD50、LC50 法定阈值（经口 ≤5 / 5~50 / 50~2000 mg/kg；吸入 1h ≤0.5 / 0.5~2 / 2~10 mg/L） |
| 4.2.1.5 标志 | 采用联合国《关于危险货物运输的建议书》和 GB 13690 规定的符号，**每种化学品最多选用二个标志，标志符号居标签右边** |
| 4.2.2 警示词 | 用「**危险**」「**警告**」「**注意**」三个词，**具体规定见表 1**；存在两种及以上危险性时用**危险性最大的**警示词；位于化学品名称下方 |
| 5.2 颜色 | 标签内标志的颜色按 GB 13690 规定执行，正文用与底色反差明显的颜色，一般黑白 |
| 5.3 印刷 | 标签的边缘要加一个边框，**边框外应留 ≥3mm 的空白**；印刷清晰，材料耐用防水 |

#### 4.4.2 表 1 警示词与化学品危险性类别的对应关系（原文照录）

| 警示词 | 化学品危险性类别 |
|---|---|
| 危险 | 爆炸品、易燃气体、有毒气体、低闪点液体、一级自燃物品、一级遇湿易燃物品、一级氧化剂、有机过氧化物、剧毒品、一级酸性腐蚀品 |
| 警告 | 不燃气体、中闪点液体、一级易燃固体、二级自燃物品、二级遇湿易燃物品、二级氧化剂、有毒品、二级酸性腐蚀品、一级碱性腐蚀品 |
| 注意 | 高闪点液体、二级易燃固体、有害品、二级碱性腐蚀品、其它腐蚀品 |

> ⚠ 第三档是「**注意**」，不是「无警示词」。PRD v1.3 曾把「急性毒性类别 4」写进「无警示词」组，与 GB 15258 表 1（有害品 → 注意）和 GB 30000.18 §6.3（类别 4、5 → 警告）**都不一致**，v9 已修正。

#### 4.4.3 GB 30000 系列结构（30 部分，据 GB 30000.18-2013 官方 PDF 前言）

第 1 部分通则（代替 GB 13690-2009）／2 爆炸物／3 易燃气体／4 气溶胶／5 氧化性气体／6 加压气体／7 易燃液体／8 易燃固体／9 自反应物质和混合物／10 自燃液体／11 自燃固体／12 自热物质和混合物／13 遇水放出易燃气体的物质和混合物／14 氧化性液体／15 氧化性固体／16 有机过氧化物／17 金属腐蚀物／**18 急性毒性**／19 皮肤腐蚀/刺激／20 严重眼损伤/眼刺激／21 呼吸道或皮肤致敏／22 生殖细胞致突变性／23 致癌性／24 生殖毒性／25 特异性靶器官毒性一次接触／26 特异性靶器官毒性反复接触／27 吸入危害／**28 对水生环境的危害**／29 对臭氧层的危害／30 化学品作业场所警示性标志。

#### 4.4.4 两套信号词体系的差异与本模块口径

| 体系 | 来源 | 信号词取值 |
|---|---|---|
| 国标标签口径 | GB 15258-2009 §4.2.2 + 表 1（GB 12268 危险性类别） | 危险 / 警告 / **注意** |
| GHS 分类口径 | GB 30000.X-2013 各部分 §6.3（GHS 危险性类别） | 危险 / 警告 / 无 |

两套口径多处冲突（如急性毒性类别 3：GB 15258 表 1 = 有毒 → 警告；GB 30000.18 §6.3 = 危险）。本模块口径：

1. **按「每条危险性类别各自定级 → 命中类别之间取危险性最大者」**，与 GB 15258 §4.2.2「用危险性最大的警示词」一致。
2. **同一物理量（急性毒性）的两套法定分档取严**：GB 30000.18 §6.3 与 GB 15258 §3.1~3.3 落在同一 LD50/LC50 上时取更严者。
3. **环境危害不贡献信号词**：GB 30000.28《对水生环境的危害》不设信号词，GB 15258 表 1 亦无水生毒性行 → 水生毒性只贡献象形图 GHS09，**不得**改变警示词。（v8 曾误把急性水生毒性类别 1 升为「危险」，v9 已撤销。）
4. **标签上显示的警示词取值集合 = {危险, 警告, 注意}**；不构成危险类别时标签上不出现警示词。

#### 4.4.5 象形图出处（法规原图）

- GB 15258-2009 §4.2.1.5 所称「标志」＝ GB 30000 系列（即 GB 13690）规定的**危险象形图**，共 9 个。
- 原始图形由联合国 UNECE 以 EPS 发布（<https://www.unece.org/trans/danger/publi/ghs/pictograms.html>），属公有领域（Public domain）。
- 本模块直接采用该官方原始图形的矢量转版，**不再使用自绘 SVG**；对应关系与授权逐个登记在 `react-ui/public/ghs/README.md`。

---

## 5. 数据模型

### 5.1 `msds_label_element` — 法规要素（权威值）

```sql
CREATE TABLE `msds_label_element` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `msds_id` bigint NOT NULL COMMENT '关联MSDS主表ID',
  `signal_word` varchar(20) DEFAULT NULL COMMENT '警示词(danger:危险,warning:警告,none:无)',
  `pictogram_codes` varchar(100) DEFAULT NULL COMMENT '象形图代码,逗号分隔(GHS02,GHS05)',
  `hazard_statements` text COMMENT '危险性说明(H语句)',
  `precautionary_statements` text COMMENT '防范措施(P语句,四段以换行分隔)',
  `fire_fighting_note` varchar(500) DEFAULT NULL COMMENT '灭火剂说明',
  `element_source` varchar(20) DEFAULT NULL COMMENT '来源(AUTO_RULE/MANUAL/IMPORT)',
  `rule_version` varchar(20) DEFAULT NULL COMMENT '规则引擎版本',
  `confidence` varchar(10) DEFAULT NULL COMMENT '置信度(high/mid/low)',
  `confirmed` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否人工确认(1:已确认,规则不再覆盖)',
  `confirmed_by` varchar(64) DEFAULT NULL COMMENT '确认人',
  `confirmed_time` datetime DEFAULT NULL COMMENT '确认时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_msds_id` (`msds_id`),
  KEY `idx_confirmed` (`confirmed`),
  CONSTRAINT `fk_label_element_msds` FOREIGN KEY (`msds_id`) REFERENCES `msds_main` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MSDS标签法规要素表';
```

### 5.2 `msds_label_template` — 模板

```sql
CREATE TABLE `msds_label_template` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `template_code` varchar(50) NOT NULL COMMENT '模板编码',
  `template_name` varchar(100) NOT NULL COMMENT '模板名称',
  `standard_ref` varchar(100) DEFAULT NULL COMMENT '法规依据',
  `label_width_mm` decimal(6,2) NOT NULL DEFAULT 100.00 COMMENT '标签宽(mm)',
  `label_height_mm` decimal(6,2) NOT NULL DEFAULT 100.00 COMMENT '标签高(mm)',
  `simplified` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否简化标签(GB15258-2009 4.3)',
  `layout_json` text COMMENT '版式配置JSON',
  `is_system` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否系统预置',
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  `create_by` varchar(64) DEFAULT '', `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(64) DEFAULT '', `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `remark` varchar(500) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_template_code` (`template_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签模板表';
```

### 5.3 `msds_label_phrase` — 附录 A/B 短语库

```sql
CREATE TABLE `msds_label_phrase` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `phrase_type` char(1) NOT NULL COMMENT 'A:危险性概述短语 B:安全措施短语',
  `phrase_code` varchar(10) NOT NULL COMMENT '短语编号(A01/B01)',
  `content` varchar(500) NOT NULL COMMENT '短语内容',
  `scene_tags` varchar(255) DEFAULT NULL COMMENT '场景标签,逗号分隔(FLAMMABLE/CORROSIVE/TOXIC/AQUATIC/STORAGE/...)',
  `standard_ref` varchar(100) DEFAULT NULL COMMENT '来源(GB15258-2009 附录A/B)',
  `is_active` tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_phrase` (`phrase_type`,`phrase_code`),
  KEY `idx_type` (`phrase_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='GB15258标签标准短语库';
```

### 5.4 `msds_label_design` — 用户标签方案（只存可编辑区）

```sql
CREATE TABLE `msds_label_design` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '所属用户',
  `design_name` varchar(100) NOT NULL COMMENT '方案名称',
  `msds_id` bigint NOT NULL COMMENT '关联MSDS',
  `template_id` bigint NOT NULL COMMENT '关联模板',
  `editable_json` text COMMENT '可编辑区内容JSON(批号/日期/班次/附加说明)',
  `is_default` tinyint(1) NOT NULL DEFAULT 0,
  `create_by` varchar(64) DEFAULT '', `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(64) DEFAULT '', `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`), KEY `idx_msds` (`msds_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户标签方案表';
```

### 5.5 `msds_label_print_log` — 打印审计与用量

```sql
CREATE TABLE `msds_label_print_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `msds_id` bigint NOT NULL,
  `template_id` bigint DEFAULT NULL,
  `batch_no` varchar(50) DEFAULT NULL COMMENT '批量批次号',
  `print_count` int NOT NULL DEFAULT 1 COMMENT '打印张数',
  `label_size` varchar(50) DEFAULT NULL COMMENT '标签尺寸',
  `element_snapshot` text COMMENT '打印时刻的法规要素快照JSON',
  `warn_confirmed` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否带合规警示强行打印',
  `user_id` bigint DEFAULT NULL, `operator` varchar(64) DEFAULT NULL,
  `client` varchar(100) DEFAULT NULL COMMENT '客户端',
  `print_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_msds` (`msds_id`), KEY `idx_print_time` (`print_time`), KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标签打印记录表';
```

### 5.6 GHS 象形图资源（**法规原图，禁止自绘**）

9 种：GHS01 爆炸物 / GHS02 火焰 / GHS03 氧化性火焰圆圈 / GHS04 气体 / GHS05 腐蚀 / GHS06 骷髅交叉骨 / GHS07 感叹号 / GHS08 健康危害 / GHS09 环境危害。

- **图形来源**：联合国 UNECE 官方 GHS 象形图（EPS 原始文件，Public domain）。本项目采用其矢量转版（Wikimedia Commons 载体，每个文件页 Credit 字段均标注 “EPS file … from UNECE web site”）。
- **规格**：黑色符号 + 白色背景 + 红色菱形边框（GB 15258-2009 §5.2「标签内标志的颜色按 GB 13690 规定执行」）。
- **落盘**：前端 `react-ui/public/ghs/`（同目录 `README.md` 逐个文件登记出处与授权）、小程序 `static/images/ghs/`、后端 `ruoyi-admin/src/main/resources/ghs/`
- **红线**：任何情况下不得用自绘图形替代法规原图；若需 PNG/PDF 派生，只能由上述原图转换生成。

---

### 5.7 `msds_label_supplier` — 企业档案（P1+-b，2026-11-28）

库内 `msds_main` 的生产企业字段大量为「无资料」占位值（2801 条），直接导致 GB 15258-2009 §4.2.8（名称/地址/邮编/电话）与 §4.2.9（应急咨询电话）要素缺失、标签无法打印。本表集中维护「单位 → 企业信息」的映射，再批量回填或单条补录。

| 字段 | 说明 |
|---|---|
| supplier_name | 单位名称（唯一），对应 `msds_main.company_name`，回填时按**精确匹配** |
| short_name | 单位简称，回填时按**名称包含匹配**（次级） |
| address / zip_code / phone | §4.2.8 地址 / 邮编 / 联系电话 |
| emergency_phone | §4.2.9 应急咨询电话 |
| is_default | 默认档案：未匹配到任何单位时兜底（按业务确认后启用） |
| is_active | 是否启用 |

**回填规则（硬约束）**：只补占位值（无资料/未登记/不详/暂无/待补充/未知/n-a/null/无/--/-），**已有真实值一律不覆盖**；不在标签上编造任何未登记的企业信息。匹配顺序：精确名 → 简称包含 → 默认档案兜底。

#### 5.7.1 「待补录」口径（2026-12-01 新增，v1.7）

企业档案五项（生产企业名称、地址、邮编、联系电话、应急咨询电话）本质是**运维数据**而非法规推导要素——系统无法凭空生成真实企业信息，也不该仅因「还没录」就拒绝出标签。故合规校验由两态改为**三态**：

| 集合 | 含义 | 阻断打印 | 标签呈现 |
|---|---|---|---|
| `missing` | 法规要素缺失（危险性象形图、危险性说明、警示词等） | ✅ 阻断 | 不生成标签 |
| `warnings` | 提示项（禁用灭火剂等） | ❌ 不阻断 | 正常输出 |
| `pending` | **待企业档案补录**（企业档案五项） | ❌ 不阻断 | 缺项处印灰色「（待补录）」 |

- `pass` 仍**只由 `missing.isEmpty()` 决定**，`pending` 不参与判定。
- 三态在 PC 属性面板、移动端合规条、PDF 渲染三处分别以「待补录」区块 / 三态样式 / 灰色标记呈现。
- 口径要点：**既不阻断、也不隐藏、更不编造**——缺什么就明写「（待补录）」，业务侧补录真实值后该标记自动消失。
- 「带警示继续」（`warnConfirmed`）机制不变：仅对 `missing` / `warnings` 有意义。

#### 5.7.2 企业档案数据现状（2026-12-01 实测，全库 2845 条）

| 数据形态 | 条数 | 标签呈现 |
|---|---|---|
| 四字段均为字面量「无资料」 | 2801 | 五项全部落 `pending`，印「（待补录）」 |
| 真实企业数据 | 7 | 正常印出 |
| **上游数据集自带的脱敏占位值** | **37** | **v1.8 起识别为占位 → 五项全落 @BT@pending@BT@，印「（待补录）」** |

37 条占位值形态：`高纯化工有限公司` / `高纯省高纯市高纯区高纯路123号` / `+86-123-45678910` / `+86-123-45678911`（27 条）与 `江苏省南京市化工园区创新路168号` / `025-88888888` / `025-99999999`（10 条）。

**已核验为上游自带、非本模块写入**：与原始数据集 `aboutproject/msdsdatabases/jfkjmsds20260310/msds_dev.sql` 的 `msds_main` INSERT 逐行比对，**37/37 行五字段完全一致（mismatch=0）**；库内 `update_time` 集中在 `2026-11-28 03:56:17`，是 P1+-b 批量回填**幂等重写**同样值所致（回填只补占位值，这 37 条本就有值，故原样写回），并非数据污染。

> ⚠️ 业务风险：这些是**脱敏占位**而非真实联系方式，印到实物标签上等于印了假地址与假应急电话。**v1.8 起已由代码识别并拦截**（见 §5.7.3），标签改印「（待补录）」；整改路径：企业档案页维护真实企业信息后，走 @BT@POST /system/msds/label/supplier/backfill@BT@（批量）或 @BT@PUT /system/msds/label/supplier/msds/{msdsId}@BT@（单条）覆盖，覆盖后标签自动印出真实值。

#### 5.7.3 上游脱敏占位值的识别（v1.8，2026-12-01）

§5.7.2 的 37 条上游脱敏占位值**不得印到实物标签上**——假地址 + 假应急电话会误导现场处置。
v1.8 起新增 `MsdsPlaceholderUtil`（`ruoyi-common`），在**企业档案五项**的取值链路上统一识别：

| 识别方式 | 规则 | 命中示例 |
|---|---|---|
| 精确清单 | 已逐行核验的上游脱敏值 | `高纯化工有限公司`、`高纯省高纯市高纯区高纯路123号`、`江苏省南京市化工园区创新路168号`、`+86-123-45678910`、`+86-123-45678911`、`025-88888888`、`025-99999999` |
| 同形地址 | 同一行政区划词连续重复 | `高纯省高纯市高纯区…` |
| 同形号码 | 连续 ≥8 位数字全相同 / 严格递增 / 严格递减 | `025-88888888`、`021-12345678`、`021-87654321` |

- 命中即按**未登记**处理 → 落 `pending` → 标签印灰色「（待补录）」，**既不阻断打印、也不印假值**。
- **只作用于企业档案五项**：化学品名称、危险性说明等法规要素字段仍只按通用占位值（「无资料」等）判定，避免误伤。
- **回填侧同步收紧**：`MsdsLabelSupplierServiceImpl` 新增 `isRealValueStrict()`，地址 / 邮编 / 电话 / 应急电话 / 企业名称的回填判定两侧都走严格口径 →
  文档里的脱敏值**会被企业档案里的真实值覆盖**；档案侧若也是脱敏值则不写回（不扩散假值）。
- **单条补录 fail-closed**：提交结构性假号码（如 `000-00000000`）会被拒绝（code=500），不写库。
- 业务侧整改：企业档案页填入真实名称 / 地址 / 邮编 / 电话 → 走 `POST /system/msds/label/supplier/backfill`（批量）或
  `PUT /system/msds/label/supplier/msds/{msdsId}`（单条）→ 标签自动印出真值。
  若档案名称与文档里的脱敏名不同，需同时维护 `short_name`（回填按「简称包含」匹配）。

### 5.8 `msds_label_pdf_archive` — PDF 归档（P2，2026-11-28）

| 字段 | 说明 |
|---|---|
| msds_id / product_name / cas_number | 关联化学品快照 |
| template_code / label_size | 模板与标签尺寸 |
| file_name / file_path | 归档文件名与绝对路径（落 `ruoyi.profile` 下 `msds/label/pdf/{yyyyMM}/`） |
| file_size / file_hash | 字节数与 SHA-256（防篡改/校验） |
| page_count | 页数（单张=1，拼版另计） |
| create_by / create_time | 归档人与时间 |


## 6. 法规锁定模型（严格双区，D3）

### 6.1 锁定区

前端**只读**渲染；后端在保存方案与出 PDF 时**二次校验**，若请求体中出现与装配结果不同的锁定区字段，直接拒绝。

| 元素 | 锁定 | 可否被用户覆盖 |
|---|---|---|
| 化学品中文名 / 英文名 | ✅ | ❌ |
| 分子式 / 组分 | ✅ | ❌ |
| UN No. / CN No. | ✅ | ❌ |
| 象形图（≤2 个） | ✅ | ❌ |
| 警示词 | ✅ | ❌ |
| 危险性说明 H | ✅ | ❌ |
| 防范措施 P | ✅ | ❌ |
| 灭火剂 / 禁用灭火剂 | ✅ | ❌ |
| 供应商名称 / 地址 / 邮编 / 电话 | ✅ | ❌ |
| 应急咨询电话 | ✅ | ❌ |
| 索取安全技术说明书提示 | ✅ | ❌ |

### 6.2 可编辑区

| 项 | 说明 |
|---|---|
| 批号 | 自由文本 |
| 生产日期 | 日期选择器，格式强制 `××××年××月××日`（4.2.6） |
| 班次 | `××`（4.2.6） |
| 容器/库存编号 | 自由文本，企业自定义 |
| 企业附加说明 | **独立分区显示**，不得混入法规正文区（防止用自由文本稀释法定内容） |
| 企业 Logo | 图片上传 |
| 是否显示二维码 | 开关（4.2.7） |
| 标签尺寸 | 预设 + 自定义 |

### 6.3 版式限制（锁定在版式层的延伸）

- 字号、边框粗细、象形图大小：**可调**（在法规允许范围内）
- 区块位置：**不可自由拖动**。名称居正上方、象形图居标签右边、危险性概述居警示词下方——这些是 GB 15258 的版面规定，不属于"用户可设计"范围
- 边框外留白 ≥3mm：**强制**，不可关闭

---

## 7. 规则推导引擎（D2）

### 7.1 输入

`hazard_category`、`health_hazards`、`environmental_hazards`、`fire_explosion_hazards`、`exposure_routes`、`msds_first_aid`、`msds_exposure_control`、`msds_handling_storage`、`msds_fire_fighting`、`msds_leak_response`、`msds_chemical_category_tag`、`msds_transportation`。

### 7.2 警示词映射（v9：GB 15258-2009 表 1 × GB 30000.X-2013 §6.3 双源定级）

**标签上显示的警示词取值集合**：`danger` 危险 / `warning` 警告 / `notice` 注意 / `none` 不标。

| 危险性类别（GB 12268 口径，库内 `hazard_category` 实际取值） | 警示词 | 依据 |
|---|---|---|
| 第 1 类爆炸品 / 爆炸物 | 危险 | GB 15258 表 1 |
| 第 2.1 类易燃气体 | 危险 | GB 15258 表 1 |
| 第 2.2 类不燃气体 | 警告 | GB 15258 表 1 |
| 第 2.3 类有毒气体 | 危险 | GB 15258 表 1 |
| 第 3.1 类低闪点易燃液体 | 危险 | GB 15258 表 1（实测闪点 <23℃ 优先） |
| 第 3.2 类中闪点易燃液体 | 警告 | GB 15258 表 1（实测闪点 23~60℃ 优先） |
| 第 3.3 类高闪点易燃液体 | **注意** | GB 15258 表 1（实测闪点 60~93℃ 优先；>93℃ 不构成易燃液体类别 → 不标） |
| 第 4.1 类易燃固体 | 警告 | GB 30000.8 §6.3 类别 2（库内未区分一级/二级 → 人工复核） |
| 第 4.2 类自燃物品 | 警告 | GB 15258 表 1 二级自燃物品 |
| 第 4.3 类遇湿易燃物品 | 警告 | GB 15258 表 1 二级遇湿易燃物品 |
| 第 5.1 类氧化剂 | 危险 | GB 15258 表 1 一级氧化剂 |
| 第 5.2 类有机过氧化物 | 危险 | GB 15258 表 1 |
| 第 6.1 类毒害品 | 按 LD50/LC50 定级 | GB 15258 §3.1~3.3 × GB 30000.18 §6.3（见下表） |
| 第 8.1 类酸性腐蚀品 | 危险 | GB 15258 表 1 一级酸性腐蚀品 |
| 第 8.2 类碱性腐蚀品 | 警告 | GB 15258 表 1 一级碱性腐蚀品 |
| 第 8.3 类其它腐蚀品 | **注意** | GB 15258 表 1 |
| 急性水生毒性（GB 30000.28） | **不贡献信号词** | GB 30000.28 不设信号词；GB 15258 表 1 无水生毒性行 |

**急性毒性定级（两套法定分档取严）**

| 数据 | GB 15258-2009 §3.1~3.3（1h 口径） | GB 30000.18-2013 表 1 / §6.3（4h 口径） | 取严结果 |
|---|---|---|---|
| 经口 LD50 ≤5 mg/kg | 剧毒品 → 危险 | 类别 1 → 危险 | 危险 |
| 5 < LD50 ≤50 | 有毒品 → 警告 | 类别 2 → 危险 | 危险 |
| 50 < LD50 ≤300 | 有害品 → 注意 | 类别 3 → 危险 | 危险 |
| 300 < LD50 ≤2000 | 有害品 → 注意 | 类别 4 → 警告 | 警告 |
| 吸入 LC50 ≤0.5 mg/L | 剧毒品 → 危险 | 类别 1 → 危险 | 危险 |
| 0.5 < LC50 ≤2 | 有毒品 → 警告 | 类别 2 → 危险 | 危险 |
| 2 < LC50 ≤10 | 有害品 → 注意 | 类别 3 → 危险 | 危险 |
| 10 < LC50 ≤20 | —（1h 口径已超出） | 类别 4 → 警告 | 警告 |

> 映射以**具体危险性类别**为准（库中 `hazard_category` 形如「第6.1类毒害品」），不使用关键词猜测；多种危险性时取危险性最大者（GB 15258 §4.2.2）。
> 腐蚀品等库内未区分一级/二级的类别 → 级别判为未知，落 `confidence=mid` 进人工复核，不臆造级别。
> 吸入数据原文标注暴露时长时按各自基准取阈值（1h → GB 15258 §3.1~3.3；4h/未标注 → GB 30000.18 表 1）。

### 7.3 象形图映射

| 危险性类别 | 象形图 |
|---|---|
| 第1类爆炸品 | GHS01 |
| 第2类 气体 | GHS04 |
| 第3类 易燃液体 / 第4类 易燃固体 / 第5类 自燃 / 第5.2类 遇湿易燃 | GHS02 |
| 第5.1类 氧化剂 / 第5.2类 有机过氧化物 | GHS03 |
| 第6类 毒害品（剧毒/有毒） | GHS06 |
| 第8类 腐蚀品 | GHS05 |
| 第6.2类 严重眼刺激/刺激 | GHS07 |
| 急性毒性类别1A/1B、致癌性1A/1B、致突变、致畸 | GHS08 |
| 急性水生危害类别1/2 | GHS09 |

**强制约束**：
1. 最多 2 个标志
2. 物理危险优先，顺序按 GB 12268 主次危险性
3. 骷髅（GHS06）与感叹号（GHS07）互斥
4. 腐蚀（GHS05）与「表示皮肤/眼刺激的感叹号」互斥
5. 象形图居标签右边

### 7.4 H / P 语句装配

- **H 语句**：按 §7.3 命中的危险性类别 → 查附录 A 短语库（`scene_tags` 命中）→ 组装为「易燃、强腐蚀性」式短语；同时用 `health_hazards` 首句摘要补充
- **P 语句**：四段结构
  - 预防：`handling_storage.handling_precautions` + 附录 B（`B01–B10` 远离热源/火种类）
  - 事故响应：`leak_response.emergency_procedures` + 附录 B（`B70–B95` 个体防护与急救类）
  - 安全储存：`handling_storage.storage_precautions` + 附录 B（`B20–B30` 储存类）
  - 废弃处置：`disposal.disposal_method` + 附录 B（`B40–B56` 禁配类）
- **同段措辞去冗余（v3 规则）**：附录 B 里同一措施存在多种措辞（如「远离热源、火种，避免撞击、摩擦」与「远离热源、火种，严禁撞击、摩擦」；「误食，饮温水，催吐，就医」与「误食，饮温水，催吐，洗胃，就医」；「贮于低温通风处，远离火种、热源」与「贮于低温干燥处，远离火种、热源」），
  同时印在标签上属重复陈述。**同一段落内按「主题词（首个逗号前）+ 落脚点（末个逗号后）」双键分组，任一键重复即视为同一条措施的另一种措辞，只保留最先命中的一条**
  （`误食` 组 14 条、`密闭包装` 组 5 条、`远离热源、火种` 组 3 条均适用）。
- **已知残留**：库短语与 MSDS 源数据自有句子（如 `storage_precautions` 的「储存于阴凉、通风的库房」）语义相近但文字不同，双键法无法判定，
  会同时出现在标签上。彻底解决需要语义级判定，列入 P1 补录工作台的人工复核项。

### 7.5 置信度与人工确认

每条推导结果带 `confidence`：

| 置信度 | 判定 | 处理 |
|---|---|---|
| high | 危险性类别精确命中映射表 + 对应原料字段有值 | 可直接使用 |
| mid | 靠文本关键词或部分原料缺失 | 补录工作台标黄，人工复核 |
| low | 多处缺失 | 补录工作台标红，必须人工确认 |

**人工确认后 `confirmed=1`，规则引擎不再覆盖该条要素。**

规则引擎升版（`rule_version` 变化）时：**未人工确认的要素自动重算**（`selectElement` 比对 `rule_version`）；
已 `confirmed=1` 的要素不覆盖，需在补录工作台显式重置确认状态才会重新推导。

---

## 8. 接口清单

### 8.1 用户侧（`/system/msds/label`）

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | `/preview/{msdsId}` | 返回 `LabelDTO`（锁定区 + 可编辑区 schema + 象形图 + 合规校验摘要） | 登录即可 |
| GET | `/templates` | 模板列表 | 登录即可 |
| GET | `/elements/{msdsId}` | 法规要素（含来源、置信度、是否已确认） | 登录即可 |
| GET | `/compliance/{msdsId}` | 合规校验结果（缺失项清单 + 是否阻断） | 登录即可 |
| GET | `/design/{msdsId}` | 用户保存的标签方案 | 登录即可 |
| POST | `/design` | 保存标签方案（只接受可编辑区字段） | 登录即可 |
| DELETE | `/design/{id}` | 删除方案 | 登录即可 |
| POST | `/print-log` | 写打印记录（消耗配额） | 登录即可 |

### 8.2 管理侧

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | `/elements` | 人工确认/修订法规要素 | `system:msds:label:element` |
| POST | `/elements/batch-infer` | 批量推导（2845 条） | `system:msds:label:element` |
| GET | `/elements/pending` | 待确认队列（按置信度排序） | `system:msds:label:element` |
| GET/POST/PUT/DELETE | `/template/**` | 模板管理 | `system:msds:label:template` |
| GET | `/log/list` | 打印记录 | `system:msds:label:log` |
| POST | `/pdf` | 导出 PDF（归档/批量） | `system:msds:label:export` |

### 8.3 LabelDTO 结构

```json
{
  "msdsId": 3021,
  "productName": "...",
  "productEnglishName": "...",
  "casNumber": "...",
  "molecularFormula": "...",
  "components": [{"name":"...", "cas":"...", "content":"..."}],
  "unNumber": "UN1234",
  "cnNumber": "31022",
  "signalWord": "danger",
  "pictograms": [{"code":"GHS06","name":"急性毒性","svgUrl":"/ghs/GHS06.svg"}],
  "hazardStatements": ["易燃","高毒"],
  "precautionaryStatements": {
    "prevention": ["..."], "response": ["..."],
    "storage": ["..."], "disposal": ["..."]
  },
  "fireFighting": {"suitable": "...", "unsuitable": "..."},
  "supplier": {"name":"...","address":"...","zip":"...","phone":"...","emergencyPhone":"..."},
  "msdsQrUrl": "...",
  "locked": true,
  "elementSource": "AUTO_RULE",
  "confidence": "mid",
  "confirmed": false,
  "compliance": {
    "pass": false,
    "missing": [{"element":"危险性说明","clause":"4.2.3","blocking":true,"detail":"..."}],
    "warnings": [{"element":"禁用灭火剂","clause":"4.2.5","blocking":false}],
    "pending": [{"element":"生产企业地址","clause":"4.2.8","blocking":false,"detail":"待企业档案补录"}]
  }
}
```

---

### 8.4 P2 接口（`/system/msds/label/pdf`）

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | `/pdf/{msdsId}` | 导出单张标签 PDF（浏览器直接下载） | `system:msds:label:export` |
| POST | `/pdf/batch` | 批量拼版 PDF（`mode=a4` / `mode=roll`） | `system:msds:label:export` |
| POST | `/pdf/archive` | 生成并归档（落盘 + 写归档记录） | `system:msds:label:export` |
| GET | `/pdf/archive/list` | 归档列表 | `system:msds:label:export` |
| GET | `/pdf/archive/{id}/download` | 下载归档文件 | `system:msds:label:export` |

**阻断口径**：合规校验存在阻断项时，PDF 接口与前端打印按钮**同样阻断**；仅在显式传入 `warnConfirmed=true` 时才允许带警示输出（留痕于打印记录与归档备注）。


## 9. 前端交互规格（PC）

### 9.1 页面结构 `/msds/label`

```
┌────────────┬──────────────────────────────┬────────────────────┐
│ 化学品选择  │        标签画布                │  属性面板           │
│ (多选批量)  │   (按 mm 比例缩放, 所见即所得)  │  模板 / 可编辑字段   │
│ 搜索+列表   │   标尺 / 安全区 / 打印按钮      │  合规校验 / 导出     │
└────────────┴──────────────────────────────┴────────────────────┘
```

### 9.2 交互规则

- **点锁定元素** → 提示「该内容受法规约束，不可编辑」+ 提供「去补录」跳转（有权限时）
- **可编辑元素** → 就地编辑，右侧面板同步；批号/日期/班次/附加说明
- **尺寸切换** → 画布实时重排（100×100 / 150×150 / 200×200 / A4 横）
- **合规校验** → 面板列出缺失项，标注条款号；缺阻断项时「打印」按钮禁用，提供「带警示继续打印」（写 `warn_confirmed=1` 留痕）或「去补录」
- **拼版** → 一页 A4 排 N 个标签 / 卷标连续纸

### 9.3 打印实现

- `window.print()` + `@media print` 隐藏工具栏
- `@page { size: <w>mm <h>mm; margin: 0 }`，尺寸随所选模板动态注入
- 边框外 3mm 留白由 CSS `padding` 实现（打印时保留）
- 象形图/二维码用内联 SVG（PC）或 base64 PNG（打印时内联，避免加载失败）

---

## 10. 移动端规格（v1.6 细化：手机端「查看标签」只读闭环）

### 10.1 定位与边界

手机端是**标签的查看与核验端**，与 PC 端分工：

| | PC 端（现有） | 手机端（本期新增） |
|---|---|---|
| 角色 | 打印工作台：编辑可编辑区、打印、导出 PDF、归档 | 只读预览：核对标签法定要素是否齐备 |
| 编辑 | 批号/日期/班次/容器编号/附加说明 | 一律只读 |
| 打印/导出 | 浏览器打印 + PDF + 归档 | 不提供（小程序无打印能力，也避免与 PC 抢职责） |
| 权限 | 需 system:msds:label:* BS 权限 | 匿名可读（公开只读接口） |

**关键约束**：移动端**不新建**标签数据源、不落库、不改法规要素，全部走后端同一套装配服务
（IMsdsLabelService），保证「手机看到的 = PC 打印的」。移动端只是把同一份 LabelDTO 用小程序版式渲染出来。

### 10.2 后端：新增移动端公开只读接口

现有 /system/msds/label/** 全部带 @PreAuthorize('system:msds:label:*')，小程序注册用户**没有 BS 菜单权限**，
直接调会 403。因此新增**独立控制器**，类上 @Anonymous，只暴露只读能力：

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /system/msds/label/public/preview/{msdsId} | 标签预览 DTO（锁定区 + 合规校验），不含可编辑区 |
| GET | /system/msds/label/public/qr/{msdsId}.png | MSDS 二维码 PNG（小程序 image 组件直接渲染） |

- 控制器：MsdsLabelPublicController（ruoyi-admin），类上 @Anonymous，**方法上不加任何 @PreAuthorize**
  （只读接口；写接口不在此处，避免绕过 PC 端的权限与配额体系）。
- **不落库**：移动端调用不得触发规则引擎写库。buildLabel 内部 resolveElement 在要素缺失或规则版本过期时会
  upsertMsdsLabelElement 落库 —— 移动端接口必须走**不落库的装配路径**（见 10.2.1）。
- 二维码 PNG：复用自研 QrCodeEncoder（零第三方依赖），用 BufferedImage + ImageIO 输出 PNG
  （容器内 java.desktop 模块可用，已确认 java.desktop@17.0.15）。内容与 PDF 中的一致：
  sys_config.msds.label.qr.base + msdsId。
- 响应加短缓存（Cache-Control: max-age=300），标签要素随人工修订会变，不做强缓存。

#### 10.2.1 只读装配（不落库）

IMsdsLabelService 增加只读方法，避免匿名请求写库：

    MsdsLabelDTO buildLabelReadOnly(Long msdsId, Long templateId);

实现口径：复用 buildLabel 的全部装配逻辑，唯一差异是 resolveElement 命中「要素缺失或规则版本过期」时
**只推导不 upsert**（结果照样返回给前端，仅不落库）。人工确认过的要素照常优先使用。

### 10.3 象形图资源（PNG，法规原图）

小程序**不支持内联 SVG**（uni-app/微信小程序均不渲染内联 svg 标记），因此象形图必须用 **PNG 静态资源**：

- 路径：wechatapps/RuoYi-Msds-App/static/images/ghs/GHS01.png … GHS09.png
- 来源：**与 PC 端完全同源** —— ruoyi-system/src/main/resources/ghs/GHSxx.png（Commons 渲染的 UNECE 官方位图，
  1280×1280，白底 + 红色菱形边框 + 黑色符号），由 UNECE 官方 EPS 经 Wikimedia Commons 镜像渲染。
- **禁止自绘**：不得用 CSS 画菱形、不得用 uni-icons 代替象形图。来源登记见 react-ui/public/ghs/README.md。
- 体积：单张 33–83 KB，合计约 464 KB；小程序主包限 2 MB。**处理办法**：按需缩放到 256×256
  （Pillow LANCZOS 重采样，仍是同一张官方位图，非重绘），单张降到 10–25 KB，合计约 150 KB。
  小程序 image 组件用 mode="aspectFit" 渲染，视觉无差别。
- 详情页现有的**自绘图标**（ghsIcons computed 用 uni-icons 猜 GHS01/02/05/06/08/09）**不是法定象形图**，
  标签页不得沿用这套猜法 —— 标签页的象形图**只认后端返回的 pictograms[]**（规则引擎 v9 产出，已做配套性保护）。

### 10.4 移动端页面

| 页面 | 路径 | 作用 |
|---|---|---|
| 标签预览 | pages/label/preview | 只读渲染 GB 15258 标签 + 合规提示；支持 ?id=<msdsId> |

- **不新增「标签列表」页**：入口化学品的挑选复用既有检索链路，移动端只做一个「预览」页，职责单一。
- 版式：按 GB 15258-2009 标签要素分区渲染（名称/英文名/分子式 → 象形图（右上，最多 2 个）→ 警示词 →
  危险性说明 → 防范措施 → 灭火 → 编号 → 供应商与应急 → 二维码 + 提示语）。
- **法规区保持 GB 黑白红框**，不套 L2 主题色；页面外壳（导航栏、合规提示条、说明块）沿用 L2「实验室准入证」口径。
- **合规提示必须显式**：
  - compliance.pass === true → 学术蓝「法定要素齐备，可打印」；
  - 否则逐条列出 missing[]（要素名 + 条款号 + 是否阻断）与 warnings[]，明确告知手机端**不可打印**，
    请到 PC 端打印工作台处理。
- **缺项文案**：后端 clean() 已把「无资料/未登记/-」等占位值转 null，前端对 null 显示
  「本档未登记」而不是空白或编造值。

### 10.5 入口

| 入口 | 位置 | 行为 |
|---|---|---|
| 详情页 | pages/detail/index 快捷操作区新增「标签」 | navigateTo('/pages/label/preview?id=' + id) |
| 工作台 | pages/work/index 常用服务新增「标签预览」 | 进入标签预览页（页内选化学品） |

工作台入口的「选化学品」在标签预览页内嵌搜索框实现（复用公共检索接口），路径最短。

### 10.6 二维码在小程序内的展示

- 预览页的二维码用 image 组件，src = <baseUrl>/system/msds/label/public/qr/{id}.png；
- baseUrl 取 @/config 的 baseUrl。**注意**：config.baseUrl 初始为空，由 utils/request.js 的
  ensureBaseUrl() 探测后回填 → 预览页必须**先请求一次接口**再取 baseUrl 拼二维码 URL，
  不能假设它一开始就有值。
- 域名白名单：微信小程序正式发布要求 request 与 downloadFile 域名备案；当前 baseUrlList 已是
  http://192.168.1.215:18081 等内网地址，属**开发/局域网调试**形态，正式上线前需换 HTTPS 正式域名
  并在小程序后台配置 **request + downloadFile** 合法域名（二维码图片走 downloadFile）。

### 10.7 分享与保存

- onShareAppMessage：分享标签预览落地页（/pages/label/preview?id=xxx），标题带化学品名。
- onShareTimeline：同上。
- 「保存到相册」：**本期不做**。小程序 canvas 生成标签长图需要另写一套 canvas 渲染（含中文排版），
  与本期的「只读预览」目标不匹配；且保存相册需 scope.writePhotosAlbum 授权与隐私协议声明。二期再评估。

### 10.8 本期不做（明确边界）

- 不做移动端编辑可编辑区（批号/日期等）→ 编辑在 PC 端。
- 不做移动端打印 / 导出 PDF / 归档 → 在 PC 端。
- 不做移动端保存标签图片到相册。
- 不做移动端保存标签方案（msds_label_design）。
- 不新增任何数据表，不改规则引擎版本，不改 PC 端接口。

### 10.9 验收标准

1. GET /system/msds/label/public/preview/{msdsId} 匿名可访问，返回 LabelDTO，且**不新增** msds_label_element 行。
2. GET /system/msds/label/public/qr/{msdsId}.png 返回合法 PNG，用 zxing-cpp 独立解码得到
   sys_config.msds.label.qr.base + msdsId 的 URL。
3. 9 张象形图 PNG 均在 static/images/ghs/，可被 PIL 打开且含红色边框（红像素占比 > 5%），
   体积合计 < 200 KB。
4. pages/label/preview 页面在 pages.json 注册；详情页与工作台入口可达。
5. 移动端显示的象形图**集合与顺序**与 PC 端同一 msdsId 的标签预览一致（直接比对 pictograms[].code）。
6. 合规不通过时，移动端显式列出缺失项且标注「不可打印」。

---

---

## 11. 会员配额与计费（D4）

- `sys_config` 新增：
  - `msds.label.free.quota`：游客/未续费用户每日免费打印张数（默认 0，需后台可调）
  - `msds.label.print.limit`：订阅有效用户每月上限（默认 -1 = 不限）
- 消费时机：**打印前**调 `MsdsLabelQuotaService.checkAndConsume(userId, count)`，超额返回引导续费
- 实现参照 `MsdsPublicController#list` 的配额裁剪模式（订阅有效 → 不限量）
- 每次打印写 `msds_label_print_log`，进后台用量统计

---

## 12. 菜单与权限（2026-11-26 重组：一级目录「危化品标签」）

号段 2300+，幂等补丁三件套：
`msds_ext_label_patch.sql`（P0 建菜单）→ `msds_ext_label_p1_patch.sql`（P1 管理页）→
`msds_ext_label_menu_patch.sql`（**菜单重组为一级目录**，最新）。

| menu_id | 名称 | 类型 | parent | path | perms |
|---|---|---|---|---|---|
| 2300 | 危化品标签 | **M（一级目录）** | 0 | label | — |
| 2309 | 标签打印工作台 | C | 2300 | workbench | `system:msds:label` |
| 2301 | 标签模板 | C | 2300 | template | `system:msds:label:template` |
| 2302 | 法规要素补录 | C | 2300 | element | `system:msds:label:element` |
| 2303 | 打印记录 | C | 2300 | log | `system:msds:label:log` |
| 2304 | 标签预览 | F | 2309 | # | `system:msds:label:query` |
| 2305 | 方案保存 | F | 2309 | # | `system:msds:label:add` |
| 2306 | 方案修改 | F | 2309 | # | `system:msds:label:edit` |
| 2307 | 方案删除 | F | 2309 | # | `system:msds:label:remove` |
| 2308 | 标签导出 | F | 2309 | # | `system:msds:label:export` |

角色授权：role_id=1 超管全给；role_id=2 普通角色给 2300 + 2309 + 2304~2307
（原 2300 语义即工作台，现由 2309 承接；补录 / 模板 / 记录属运营职能，不下放）。

**路由路径口径（重组后静态路由必须同步）**

- 侧边栏菜单树来自**后端** `GET /getRouters`（`src/app.tsx` 的 `menu.request`），
  不是来自 `config/routes.ts`；但**子页面能否打开取决于静态路由是否同路径**。
- 顶级目录 `is_frame=1` + `menu_type='M'` + `parent_id=0` → 后端下发 `path="/label"`（带前导斜杠）；
  子菜单 `path` 为相对值 → 前端 `patchRouteItems` 拼成 `/label/<子路径>`。
- 侧边栏链接由 `@umijs/route-utils` 的 `mergePath(path, parentPath)` 拼成同一路径。
- 因此 `config/routes.ts` 必须同时注册 `/label/workbench`、`/label/template`、`/label/element`、`/label/log`，
  **一条都不能少**，少一条该子菜单点击即 404。
- **菜单铁律**：RuoYi 中「有子菜单的节点会被当目录渲染」——叶子菜单一旦挂上子菜单，
  其原有页面路由立刻 404。正确做法是**把叶子升级为目录（M），再新建一个 C 子菜单承载原页面**
  （本次 2300 → 2309 的做法），而不是在叶子上直接挂子菜单。

---

## 13. 分期实施

| 期 | 内容 | 出口标准 |
|---|---|---|
| **P0** | 建表补丁 + 短语库种子 + 象形图资源 + 领域/Mapper/服务 + 规则引擎 + 装配服务 + `/system/msds/label` 接口 + PC 标签工作台（预览/编辑/浏览器打印） | 能选化学品 → 看到含法规要素的标签 → 改批号 → 浏览器打印出合规版式 |
| **P1** | 批量推导任务 + 补录工作台 + 合规校验器 | 2845 条推导完成，低置信度有队列可人工确认 |

**P1 实施口径（2026-11-26 落地）**

- **批量推导用游标，不用一次性长请求**：2845 条 × 每条 8 次查表，一次性跑会撞代理超时。
  接口 `POST /elements/batch-infer?limit=300&afterId=xxx` 每次只处理主键大于游标的一批，
  返回 `{total, inferred, upToDate, skipped, lastId, done}`，前端循环调用直到 `done=true`。
  `upToDate` = 已是当前 `rule_version` 的要素（跳过，规则升版后自动失效重算）。
- **待确认队列联表**：队列要显示化学品名 / CAS / 危险性类别，`msds_label_element` LEFT JOIN `msds_main`，
  危险性类别取 `msds_hazard.hazard_category`；分页参数是 `current` / `pageSize`（`TableSupport.PAGE_NUM`）。
- **看板统计**：`GET /elements/statistics` 返回在册化学品 / 已推导 / 已确认 / 待确认 / 置信度分布 / 缺象形图 / 缺 H 语句。
- **管理页面三个**（菜单 2301/2302/2303）：标签模板（只读系统模板与尺寸对照）、
  法规要素补录（批量推导 + 队列复核 + 要素编辑抽屉）、打印记录（审计留痕）。
- **菜单铁律（已在菜单重组中修正）**：RuoYi 中「有子菜单的节点会被当目录渲染」，
  叶子菜单一旦挂上子菜单，其原有页面路由立刻 404。P1 阶段只能把三个管理页平级挂到 2000 下；
  2026-11-26 重组时改为「2300 升级为一级目录 M + 新建 2309 承载工作台 C」，
  并同步注册 `/label/*` 静态路由，详见 §12。
### P1+ 实施口径（2026-11-27 启动）

P1+ 的目标是让标签**真正合规可打印**。实测（2026-11-27，线上 `msds_dev`）发现阻断项有**两个来源**，
都不是「人工补 2845 条」能覆盖的规模，必须先靠工程手段削掉大头。

**阻断来源一：危险性类别字段不可用（346 条）→ 4.2.1.5 象形图 / 4.2.2 警示词 / 4.2.3 H 阻断**

`msds_hazard.hazard_category` 实测 234 种取值，其中：

| 形态 | 条数 | 性质 |
|---|---|---|
| `侵入途径： 吸入，皮肤及眼睛接触` 等 | **235** | **字段污染**：导出时把「侵入途径：」标签连同值写进了危险性类别列 |
| `无资料` / `无` / `未登记` | 110 | 真缺失 |
| `第7类 放射性物品`、`非危险化学品`、`一般化学品` 等长尾 | 52 | 合法但无危险 / 词表未覆盖 |

这 346 条的类别串里**没有危险性类别信息**，规则引擎无从匹配 → 无象形图 → 4.2.1.5 阻断。

但**真实危险性信息就在同一条记录的其他列里**（397 条缺象形图记录中的可用量）：

| 源列 | 可用量 | 法规判定依据（GB 30000-2013） |
|---|---|---|
| `msds_toxicological.acute_toxicity`（装的是 LD50/LC50 原文） | 111 | 急性毒性：经口 LD50 ≤5 / ≤50 / ≤300 / ≤2000 mg/kg → 类别1/2/3/4 |
| `msds_toxicological.ld50_oral`（独立数值列） | 36 | 同上 |
| `msds_physical_chemical.flash_point` / `msds_fire_fighting.flash_point` | 106 | 易燃液体：<23℃ 类别1（危险）/ ≤60℃ 类别2（警告） |
| `msds_hazard.health_hazards` | 191 | 慢性健康危害：致癌 / 生殖毒性 / 靶器官毒性 → GHS08 |
| `msds_hazard.fire_explosion_hazards` | 147 | 物理危险：易燃 → GHS02 / 氧化 → GHS03 / 爆炸 → GHS01 |
| `msds_hazard.environmental_hazards` | 124 | 水生急性毒性 → GHS09 |

→ **规则引擎 v7：多源危险性判定**。用 GB 30000-2013 的**法定判定阈值**从源数据反推 GHS 类别，
**不新增任何编造字段**；反推出的类别名回喂 v6 的同一套 `CLASS_RULES`，
象形图 / 警示词 / H / P 的下游逻辑完全复用，不写第二套映射。
定量判定（LD50、闪点数值）置信度 `mid`，文本线索置信度 `low`，**全部进人工复核队列**由人确认。

**阻断来源二：供应商四字段全库为「无资料」（2801 条）→ 4.2.8 / 4.2.9 阻断**

`msds_main.company_name / company_address / contact_phone / emergency_phone` 四个字段
**恰好都是 2801 条「无资料」**（其余 44 条齐全，其中「高纯化工有限公司」占 37 条），
且**库内没有任何企业档案表可关联**（实测 `company/supplier/enterprise/manufacturer/vendor` 等命名表零命中）。

这是**外部事实信息**，不能由规则推导，只能由业务侧录入 → 方案口径（单位档案批量回填 /
逐条补录原厂 / 两者并存）待定。

**P1+-a 落地结果（规则引擎 v7 → v8，2026-11-27）**

规则引擎升到 `GB15258-2009.v8`，新增**多源危险性判定**：危险性类别不可用时，
按 GB 30000-2013 的法定判定依据从其它章节反推类别名，**回喂 v6 的同一套 `CLASS_RULES`**，
象形图 / 警示词 / H / P 的下游逻辑完全复用，不另写一套映射。

全量 2845 条重推后与 v6 基线对账（基线快照：`aboutproject/msdsdatabases/backup_msds_label_element_v6_20261127.sql`，
对照库 `msds_v6_bak`）：

| 指标 | v6 | v8 | 变化 |
|---|---|---|---|
| 缺象形图（阻断 4.2.1.5） | 398 | **175** | ↓223 |
| 缺 H 语句（阻断 4.2.3） | 205 | **87** | ↓118 |
| 缺警示词 | 0 | 0 | — |
| 低置信度 / 中置信度 / 高置信度 | 398 / 506 / 1941 | 329 / 557 / 1959 | — |

**回归检查（v6 已有象形图的 2447 条）**

- 象形图整体丢失：**0 条** ✓
- 警示词变化 67 条，**全部为升级（warning → danger），降级 0 条** ✓
  （对应「急性水生毒性类别1 → 危险」的法规修正）
- 象形图组合变化 1004 条，全部为**追加 GHS09 环境象形图**，无其它象形图被挤掉 ✓

**v7 首轮的三处误判已在 v8 修正**

| 误判 | 影响 | v8 修正 |
|---|---|---|
| 「能形成爆炸性混合物」被当成爆炸物（GHS01） | 34 条 | 文本含「爆炸性混合物」且无「爆炸品/爆炸物/爆炸危险」时不再判 GHS01 |
| 闪点 > 93℃ 仍判易燃液体（GHS02） | 53 条 | GB 30000 易燃液体类别4 上限为 93℃，超限不判易燃 |
| 急性水生毒性类别1 未升「危险」警示词 | 307 条 | 环境分支按 GB 15258 表1 升级为 danger |

**剩余 175 条缺象形图的构成**（真正缺乏危险性信息，必须人工补录或开展危险性评估）

| 类别状态 | 条数 | 其中有毒理数据 | 有闪点 | 有健康危害 |
|---|---|---|---|---|
| 类别被「侵入途径：」污染 | 96 | 10 | 5 | 49 |
| 类别为「无资料」 | 44 | 26 | 24 | 29 |
| 其它长尾写法 | 34 | 14 | 12 | 9 |
| 类别为空 | 1 | 0 | 1 | 0 |

> 有毒理 / 闪点却仍缺象形图的，属**按法规不构成危险类别**（如 LD50 > 2000 mg/kg 即急性毒性类别5、
> 闪点 > 93℃ 不属易燃液体），是正确行为而非缺口。

| **P2** | 后端 PDF 归档 + 批量拼版 + 打印审计 | PDF 中文与象形图目视正确，批量可出 |
| **P3** | 移动端预览与分享 | 手机端可看可分享 |
| **P4** | 会员配额计费 + 模板管理 | 超额拦截、续费引导闭环 |
| **P5** | 连带修复：现有 MSDS 导出 PDF 中文渲染（iText Helvetica → 嵌入中文字体） | 老接口导出 PDF 中文可读 |

---

### P1+-c 法规核实与规则引擎 v9（2026-11-27）

**目标**：把标签上的每一个图形、每一个词都对到法规原文，纠正此前靠推断得出的错误口径。

**本轮改动**

| # | 改动 | 依据 | 影响 |
|---|---|---|---|
| 1 | 9 个 GHS 象形图全部替换为 **UNECE 官方原图**（红菱形 + 白底 + 黑符号），废止自绘版本 | GB 15258-2009 §4.2.1.5、§5.2；GB 30000 系列附录 A | 9 个 SVG 文件；新增 `public/ghs/README.md` 登记出处与授权 |
| 2 | 警示词由 `danger/warning/none` 改为 **`danger/warning/notice/none`**（危险/警告/注意） | GB 15258-2009 §4.2.2 表 1 第三档为「注意」 | 72 条新增「注意」；前端渲染/筛选/标签色同步 |
| 3 | **撤销** v8 的「急性水生毒性类别 1 → 危险」升级 | GB 30000.28 不设信号词；GB 15258 表 1 无水生毒性行 | 61 条由 danger 回落 |
| 4 | 急性毒性类别 3 的警示词 warning → **danger** | GB 30000.18-2013 §6.3：类别 1/2/3 → 危险 | 123 条升级（毒害品为主） |
| 5 | 吸入 LC50 阈值由 ≤0.5/≤1/≤5/≤25 改为法定值 **≤0.5/≤2/≤10/≤20**（并按原文暴露时长选 1h/4h 基准） | GB 30000.18-2013 表 1（4h 基准）；GB 15258 §3.1~3.3（1h 基准） | 类别判定回归法定值 |
| 6 | 高闪点液体（60~93℃）警示词由「不标」改为 **注意**；>93℃ 撤销易燃象形图 GHS02 | GB 15258 表 1 注意 ← 高闪点液体；GB 30000.7 易燃液体类别 4 无象形图 | 49 条 none→notice；20 条撤销 GHS02 |
| 7 | 其它腐蚀品、皮肤腐蚀/刺激类别 3 警示词改为 **注意** | GB 15258 表 1 注意 ← 其它腐蚀品 | 23 条 warning→notice |
| 8 | 新增**象形图–信号词配套性保护**：出现象形图必须有信号词（仅 GHS09 纯环境危害例外） | GB 30000 象形图与信号词配套 | 配套性违例 80 → **0** |
| 9 | 腐蚀品等未分级别类别级别判为未知，落 `confidence=mid` 进人工复核 | 不臆造级别 | high 1959→1711，mid 557→803 |
| 10 | 标签边框宽度 0.4mm → **≥1mm**；模板页补 **GB 15258 表 2 标签最低尺寸** | GB 15258-2009 §5.3 印刷要求 | 前端渲染与模板页 |

**全量重推与对账**（基线 `aboutproject/msdsdatabases/backup_msds_label_element_v8_20261127.sql`，对照库 `msds_v8_bak`）

| 指标 | v8 | v9 | 变化 |
|---|---|---|---|
| 警示词 危险 / 警告 / 注意 / 不标 | 899 / 1691 / 0 / 255 | 961 / 1529 / 72 / 283 | 三词体系落地 |
| 象形图丢失 | — | **0** | ✓ |
| 象形图新增 | — | **0** | ✓ |
| 象形图变化 | — | 20 | **全部为撤销 GHS02**（闪点 >93℃ 不构成易燃液体） |
| 缺象形图 | 175 | 180 | +5（同上，撤销 GHS02 后确实不构成危险类别） |
| 象形图有、信号词无（违例） | 80 | **0** | ✓ |
| 置信度 高 / 中 / 低 | 1959 / 557 / 329 | 1711 / 803 / 331 | 腐蚀品转入人工复核 |

**警示词变化逐条归因**（369 条，无一例外）

| v8 → v9 | 条数 | 归因 |
|---|---|---|
| warning → danger | 123 | 急性毒性类别 2/3 按 GB 30000.18 §6.3 判为「危险」 |
| warning → none | 73 | 急性水生毒性类别 2 不贡献信号词（GB 30000.28） |
| danger → warning | 57 | 撤销水生毒性类别 1 的误升危险，其余危险性取「警告」 |
| none → notice | 49 | 高闪点液体 → 注意（GB 15258 表 1） |
| warning → notice | 23 | 其它腐蚀品 / 皮肤腐蚀类别 3 → 注意 |
| danger → none | 4 | 同上，仅有环境危害且不构成其它危险类别 |

---

### P1+-d 企业档案：解除 §4.2.8/§4.2.9 打印阻断（2026-11-28）

**问题**：2801 条 MSDS 的生产企业四字段为「无资料」占位值 → 标签合规校验判定缺失 → 打印按钮禁用。

**方案（用户确认口径：档案集中维护 + 批量回填，未匹配项逐条补录）**

1. 新增 `msds_label_supplier` 企业档案表（§5.7）与「企业档案」管理页（菜单 2310，路由 `/label/supplier`）。
2. 后端 `MsdsLabelSupplierServiceImpl#backfillToMsds`：游标式扫全表 → 精确名/简称/默认档案匹配 → **只填占位值** → 逐条动态 UPDATE。
3. 单条补录：`PUT /system/msds/label/supplier/msds/{msdsId}`（工作台或 MSDS 管理页逐条修正）。
4. 合规校验仍按 §4.2.8 四项 + §4.2.9 一项逐条核对（占位值按未登记处理），**不因回填而降低标准**。

**结果**：未匹配到任何档案的化学品仍然阻断（正确行为，须人工补录）；匹配到的恢复可打印。

### P2 PDF 归档 / 批量拼版 / 自实现二维码（2026-11-28）

| # | 交付 | 实现口径 |
|---|---|---|
| 1 | 中文字体 | 内嵌 **Noto Sans SC 可变字体**（OFL 1.1，`fonts/NotoSansSC-VF.ttf`），PDFBox 子集内嵌；`.ttf` 后缀不等于 TrueType——CFF 版 OTF 会报 "`loca table is mandatory`"，只有 glyf 结构可用；无粗体字重 → 描边伪粗 |
| 2 | 象形图位图 | 由 **Commons 渲染的 UNECE 官方 SVG 位图**（1280px PNG，`<resource>/ghs/GHSxx.png`）生成 PDF，**非自绘**；出处沿用 `public/ghs/README.md` 登记 |
| 3 | PDF 版式 | 与前端 `LabelCanvas` 同构：边框外 ≥3mm、边框 1mm、象形图 ≥15mm 居右、警示词三色、正文 ≥5pt；正文超出可用高度时自动降级字号（7.1→5.0pt） |
| 4 | 批量拼版 | `a4`=A4 多标签自动排布（按标签尺寸算行列）；`roll`=卷标连续纸（**每页一张标签**，页宽=标签宽、页高=标签高，适配连续纸打印机逐张走纸） |
| 5 | 二维码 | **自研** `QrCodeEncoder`（ISO/IEC 18004：字节模式 + UTF-8 ECI、版本 1~40 自动选择、GF(256) Reed-Solomon、8 掩码择优、格式/版本 BCH），**零第三方依赖**；PDF 内以矢量方块绘制 |
| 6 | 归档 | `msds_label_pdf_archive` 落盘 + SHA-256 + 页面「标签PDF归档」（菜单 2315） |

**二维码正确性验收**：以 `zxing-cpp` 独立解码器对 9 组用例（ASCII/中文 UTF-8、版本 2~26、含两分组分块 v26、含版本信息 v7+、8 种掩码）逐张解码，**9/9 全部还原原文**；码字流与参考实现（python-qrcode RS 分块表）逐字节一致。

### P1+-e 企业档案「待补录」不阻断打印（2026-12-01）

| # | 交付 | 实现口径 |
|---|---|---|
| 1 | 合规三态 | `MsdsLabelDTO.Compliance` 增 `pending` 列表；`MsdsLabelServiceImpl.evaluateCompliance` 把企业名称/地址/邮编/电话（§4.2.8）与应急咨询电话（§4.2.9）由 `missing` 移入 `pending`（`blocking=false`，detail 追加「待企业档案补录」）；`pass` 仍只由 `missing.isEmpty()` 决定 |
| 2 | PC 属性面板 | `PropertyPanel.tsx` 成功态判定加 `pending.length === 0`；新增 pending 区块（`InfoCircleOutlined` + 标题「待补录：xxx」+ 描述追加「（不阻断打印输出）」） |
| 3 | PC 标签画布 | `LabelCanvas.tsx` 企业字段缺项显示「地址（待补录）/ 邮编（待补录）/ 电话（待补录）/ 待补录」 |
| 4 | 移动端合规条 | `pages/label/preview.vue` 改三态：`statusTitle`（要素齐备/要素缺失/待补录）+ `statusClass`（ok/bad/pending）+ `hasBlocking`；非阻断文案「企业档案尚待补录，**不阻断打印**」；新增 pending 列表与「待补录」标签 |
| 5 | PDF 渲染 | `MsdsLabelPdfServiceImpl.drawFooter` 缺项印「（待补录）」灰色标记（`C_MUTED`），不留空、不编造；应急咨询电话有值时仍用朱红（安全语义强调） |

**放行口径**：企业档案五项缺失**不再阻断** PDF 导出与前端打印（无需 `warnConfirmed`）；真正的法规要素缺失（象形图、危险性说明）仍按 `missing` 阻断。
### P1+-f 上游脱敏占位值识别（2026-12-01）

| # | 交付 | 实现口径 |
|---|---|---|
| 1 | 识别器 | 新增 `ruoyi-common/src/main/java/com/ruoyi/common/utils/MsdsPlaceholderUtil.java`：精确清单（已逐行核验的上游脱敏值）+ 同形地址 / 号码两条窄规则；`scrubGeneric()` 保持原通用占位语义，`scrubSupplier()` 额外过滤脱敏值 |
| 2 | 标签装配 | `MsdsLabelServiceImpl` 新增 `cleanSupplier()`，企业档案五项（名称 / 地址 / 邮编 / 电话 / 应急咨询电话）改走 `scrubSupplier`；命中脱敏值 → 落 `pending` → 印「（待补录）」 |
| 3 | 企业档案回填 | `MsdsLabelSupplierServiceImpl` 新增 `isRealValueStrict()`：地址 / 邮编 / 电话 / 应急电话 / 企业名称的回填两侧都走严格口径；脱敏值可被档案真值覆盖，档案脱敏值不回写 |
| 4 | 单条补录 | `updateMsdsSupplierInfo` 的四个联系字段改走严格口径 → 结构性假号码被拒（code=500），fail-closed |
| 5 | 端口径统一 | `MsdsLabelServiceImpl.clean()` 改为委托 `MsdsPlaceholderUtil.scrubGeneric()`，通用占位值清单收敛到单一出处 |

---

## 14. 验收口径

### 14.1 P0

1. 建表补丁在**临时库**验证后再上正式库（脚本内不得硬编码 `USE msds_dev`，或执行前先改写）
2. `GET /system/msds/label/preview/{msdsId}` 返回真实装配内容，**不得出现写死占位值**
3. 象形图 PNG 在小程序与 PC 均能正确显示（白底黑符号红框）
4. 浏览器打印预览中：名称居正上方、象形图居右、危险性概述在警示词下方、边框外有 3mm 留白
5. 尝试通过接口提交被修改的锁定区字段 → **后端拒绝**

### 14.2 规则引擎

取剧毒/易制毒/易燃/腐蚀/氧化剂各 20 条共 100 条人工评测，**警示词与象形图准确率 ≥90% 方可进入 P1**。

### 14.3 PDF（P2）

必须**实际渲染后目视校验**，不能只看接口 200。中文不得为空白或乱码。

**2026-11-28 验收结果**：单张标签 PDF 已实际生成并渲染成位图目视校验——中文（名称/危险性说明/防范措施/生产企业信息）正常显示无乱码，警示词三色正确，象形图为法规原图位图，二维码可被 zxing 独立解码。

### 14.4 合规三态与「待补录」（2026-12-01）

1. 企业档案五项全缺时 `pass=true`、`missing=0`、`pending=5`，**不阻断**打印与 PDF 导出
2. 抽样 40 条：可打印 39 / 阻断 1 / 含待补录 40；全部阻断要素集合仅 `['危险性说明','危险性象形图']`，**企业档案 5 项误入 blocking = NONE**
3. PDF 目视核对：硫酸（id=4777）五项全为灰色「（待补录）」；六氯环己烷（id=3057）仅邮编待补录，其余为真实值
4. 打印审计与 PDF 归档表在验证后仍为 0 行（验证不污染数据）
### 14.5 上游脱敏占位值（2026-12-01）

1. 37 条上游脱敏组：逐条调公开只读接口，**pending 全部 = 5**，`supplier` 五字段全为 null，**脱敏值零残留**
2. 7 条真实企业数据组：名称 / 地址照印；仅 3026 的 `021-12345678` / `021-87654321` 被识别为结构性假号码并转待补录；`400-819-9999`、`010-68551111` 等真实号码**未被误判**
3. 随机抽样 60 条：脱敏值残留 = 0
4. PDF 目视核对：3057 / 4777 均印五项灰色「（待补录）」，不再出现假地址与假应急电话
5. 补录链路实测：单条补录真实值 → 标签印出真值、pending 清零；提交结构性假号码 → 被拒（code=500）
6. 批量回填在档案为空时为干净 no-op（matched=37 / updated=0 / fieldsFilled=0），不产生同值改写
7. 验证后数据零污染：37 行与原始 dump 逐行比对 **mismatch=0**；`msds_label_print_log` / `msds_label_pdf_archive` 均 0 行

---

## 15. 风险与对策

| 风险 | 影响 | 对策 |
|---|---|---|
| 规则推导误判 | 标签不合规，可能误导作业人员 | 置信度分级 + 人工确认后锁定；100 条评测门槛；推导值全部带来源标记 |
| 法规要素源数据缺失 | 标签内容空洞 | §7 的推导 + 补录工作台；前端对缺失要素显式标注「本档未登记」，**不用编造值填充** |
| GB 15258 修订 | 标准切换后规则失效 | 短语库与规则**版本化**（`rule_version`），支持重置 `confirmed` 重新推导 |
| 现有 PDF 中文渲染坏 | 归档 PDF 不可用 | P0 不用老路径；P2 用 `font-asian`/嵌入 TTF；P5 单独修老逻辑 |
| 小程序不支持内联 SVG | 象形图显示不出 | 统一用 PNG 静态资源 |
| 配额被绕过 | 收入流失 | 配额校验在后端打印接口，不靠前端 |
| 象形图准确性 | 法规符合性 | 自绘 SVG，严格按 GB 20576~20602 白底黑符号红框 |
| 多人同时编辑同一标签方案 | 覆盖 | `editable_json` 保存时按 `update_time` 乐观锁 |

---

## 16. 附：标签尺寸预设

| 预设 | 尺寸 | 适用 |
|---|---|---|
| 小标签 | 100 × 100 mm | 瓶、桶、试剂瓶（默认） |
| 中标签 | 150 × 150 mm | 中型容器 |
| 大标签 | 200 × 200 mm | 大桶、集装箱（≥4 侧面贴标场景） |
| A4 横 | 297 × 210 mm | GB 15258 附录 A 样例 / 单页归档 |
| 自定义 | 用户输入 mm | 非标容器 |

统一规则：所有尺寸**边框外留 ≥3mm 空白**、边框宽度 ≥1mm；象形图边长不小于 15mm；正文字号不小于 5pt（保证张贴后可读）。

**标签最低尺寸（GB 15258-2009 表 2）**——按容器/包装容积选取，容积越小允许的标签尺寸越低：

| 容器或包装容积（L） | 标签最低尺寸（mm×mm） |
|---|---|
| ≤ 0.1 | 使用简化标签（可不含防范说明） |
| > 0.1 ~ ≤ 3 | 50 × 75 |
| > 3 ~ ≤ 50 | 75 × 100 |
| > 50 ~ ≤ 500 | 100 × 150 |
| > 500 ~ ≤ 1000 | 150 × 200 |
| > 1000 | 200 × 300 |

---

## 17. 变更记录

| 日期 | 版本 | 变更 |
|---|---|---|
| 2026-11-26 | v1.0 | 初稿，设计已确认，P0 实施中 |
| 2026-11-26 | v1.1 | 打印工作台与法规要素装配落地 |
| 2026-11-27 | v1.2 | 菜单重组为一级目录「危化品标签」+ 路由口径 |
| 2026-11-27 | v1.3 | 规则引擎 v8 多源危险性判定，全量 2845 条重推并与 v6 基线对账 |
| 2026-11-27 | v1.4 | **法规逐条核实**：新增 §4.4；9 个法定象形图换为 UNECE 官方原图（禁止自绘）；警示词改 GB 15258 §4.2.2 三词体系（新增「注意」）；撤销 v8 水生毒性误升危险；毒理阈值改用 GB 30000.18-2013 法定值；象形图与信号词配套性违例归零；模板页补标签最低尺寸表；边框宽度改 ≥1mm |
| 2026-11-28 | v1.5 | **P1+-b 企业档案 + P2 PDF**
| 2026-11-28 | v1.6 | **手机端「查看标签」只读闭环**：新增移动端公开只读接口（`/system/msds/label/public/**`，匿名可访问、走 `buildLabelReadOnly` 不落库）、官方象形图 PNG 缩放版进小程序 `static/images/ghs/`（9 张共 75.8KB）、`pages/label/preview` 只读预览页（GB 黑白红框法规区 + 合规缺失项提示 + 详情页/工作台双入口） |
| 2026-12-01 | v1.7 | **企业档案「待补录」不阻断打印**：合规校验由两态改三态（新增 `pending`，企业档案五项由 `missing` 移入且不阻断，`pass` 仍只由 `missing.isEmpty()` 决定）；PC 属性面板/标签画布、移动端合规条、PDF 页脚四处同步落「（待补录）」标记（既不阻断、也不隐藏、不编造）；新增 §5.7.1「待补录」口径、§5.7.2 企业档案数据现状（37 条上游脱敏占位值已与原始 dump 逐行核验一致）、§14.4 验收 |：新增 `msds_label_supplier` 企业档案与批量回填（只填占位值、不覆盖真实值），解除 GB 15258 §4.2.8/§4.2.9 打印阻断；新增 `msds_label_pdf_archive` 归档、PDFBox + 内嵌 Noto Sans SC（OFL）出图、A4/卷标批量拼版；自研 ISO/IEC 18004 二维码编码器（零第三方依赖，zxing 交叉校验 9/9 通过）；新增「标签PDF归档」菜单与工作台「导出/归档 PDF」按钮 |
| 2026-12-01 | v1.8 | **上游脱敏占位值识别**：新增 `MsdsPlaceholderUtil`（精确清单 + 同形地址 / 号码规则），企业档案五项命中脱敏值即按未登记处理（落 `pending`、印「（待补录）」），假地址与假应急电话不再印上标签；回填侧同步走严格口径（脱敏值可被档案真值覆盖、档案假值不扩散），单条补录对结构性假号码 fail-closed 拒绝；新增 §5.7.3、§13 P1+-f、§14.5 |
