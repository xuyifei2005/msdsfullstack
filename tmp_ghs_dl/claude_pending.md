### 危化品标签 · 企业档案「待补录」不阻断打印（2026-12-01）

**口径变更**：企业档案五项（生产企业名称 / 地址 / 邮编 / 联系电话 / 应急咨询电话）由「法规要素缺失 → 阻断打印」改为「**待补录 → 不阻断打印**」。
它们本质是**运维数据**而非法规推导要素——系统不可能凭空生成真实企业信息，也不该仅因「还没录」就拒绝出标签。

**合规三态模型**（`MsdsLabelDTO.Compliance`）：

| 集合 | 含义 | 阻断打印 | 呈现 |
|---|---|---|---|
| `missing` | 法规要素缺失（象形图 / 危险性说明 / 警示词） | ✅ 阻断 | 不生成标签 |
| `warnings` | 提示项（禁用灭火剂等） | ❌ 不阻断 | 正常输出 |
| `pending` | **待企业档案补录**（v1.7 新增） | ❌ 不阻断 | 缺项印灰色「（待补录）」 |

- `pass` 仍**只由 `missing.isEmpty()` 决定**，`pending` 不参与判定；「带警示继续」（`warnConfirmed`）机制不变。
- 改动点：`MsdsLabelServiceImpl.evaluateCompliance`（企业档案项由 missing 移入 pending）、
  `MsdsLabelPdfServiceImpl.drawFooter`（缺项印「（待补录）」，用 `C_MUTED` 灰色）、
  `react-ui/src/pages/Msds/Label/components/PropertyPanel.tsx`（pending 区块 + `InfoCircleOutlined`，成功态加 `pending.length === 0`）、
  `react-ui/src/pages/Msds/Label/components/LabelCanvas.tsx`（画布缺项显示「（待补录）」）、
  `wechatapps/RuoYi-Msds-App/pages/label/preview.vue`（合规条三态 ok/bad/pending + `hasBlocking`）。
- 应急咨询电话**有值时仍用朱红**（安全语义强调），缺值时为灰色「（待补录）」。

**实测（2026-12-01）**：硫酸 4777 企业档案全空 → `pass=true`、`missing=0`、`pending=5`，不再阻断；
PC 导出 PDF 无需 `warnConfirmed` 即放行（4777 → 156,905 B、3057 → 171,943 B，均为合法 PDF）；
抽样 40 条：可打印 39 / 阻断 1 / 含待补录 40，阻断要素集合仅 `['危险性说明','危险性象形图']`，
**企业档案 5 项误入 blocking = NONE**；`msds_label_print_log` 与 `msds_label_pdf_archive` 验证后仍 0 行；
PC 前端生产构建 `FE_EXIT=0`；PDF 渲染成位图目视核对（硫酸五项全灰、六六六仅邮编待补录）通过。

**企业档案数据现状（全库 2845 条，2026-12-01 实测）**：2801 条四字段为字面量「无资料」（→ 全落 pending）；
7 条真实企业数据；**37 条带上游数据集自带的脱敏占位值**（`高纯化工有限公司` / `高纯省高纯市高纯区高纯路123号` /
`+86-123-45678910` / `+86-123-45678911` 共 27 条；`江苏省南京市化工园区创新路168号` / `025-88888888` / `025-99999999` 共 10 条）。

> 与原始数据集 `aboutproject/msdsdatabases/jfkjmsds20260310/msds_dev.sql` 的 `msds_main` INSERT **逐行比对：37/37 行五字段完全一致（mismatch=0）**
> → 是**上游数据集自带内容，不是本模块写脏的**；库内 `update_time = 2026-11-28 03:56:17` 是 P1+-b 批量回填**幂等重写同样值**所致（回填只补占位值）。
> ⚠️ 但这些是脱敏占位，印到实物标签等于印假地址 + 假应急电话。整改：在「企业档案」页补录真实值后，
> 用 `PUT /system/msds/label/supplier/msds/{msdsId}` 对这 37 条**逐条覆盖**（**批量回填只补占位值，不覆盖已有值**）。

**踩坑**：写含反引号的 markdown 片段时**不要在 JS 模板字符串里拼**（反引号会截断字符串）——
先用 `tools.write` 落片段文件，再用 Python 读文件做锚点替换。

