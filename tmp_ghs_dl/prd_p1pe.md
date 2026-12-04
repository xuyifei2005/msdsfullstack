
### P1+-e 企业档案「待补录」不阻断打印（2026-12-01）

| # | 交付 | 实现口径 |
|---|---|---|
| 1 | 合规三态 | `MsdsLabelDTO.Compliance` 增 `pending` 列表；`MsdsLabelServiceImpl.evaluateCompliance` 把企业名称/地址/邮编/电话（§4.2.8）与应急咨询电话（§4.2.9）由 `missing` 移入 `pending`（`blocking=false`，detail 追加「待企业档案补录」）；`pass` 仍只由 `missing.isEmpty()` 决定 |
| 2 | PC 属性面板 | `PropertyPanel.tsx` 成功态判定加 `pending.length === 0`；新增 pending 区块（`InfoCircleOutlined` + 标题「待补录：xxx」+ 描述追加「（不阻断打印输出）」） |
| 3 | PC 标签画布 | `LabelCanvas.tsx` 企业字段缺项显示「地址（待补录）/ 邮编（待补录）/ 电话（待补录）/ 待补录」 |
| 4 | 移动端合规条 | `pages/label/preview.vue` 改三态：`statusTitle`（要素齐备/要素缺失/待补录）+ `statusClass`（ok/bad/pending）+ `hasBlocking`；非阻断文案「企业档案尚待补录，**不阻断打印**」；新增 pending 列表与「待补录」标签 |
| 5 | PDF 渲染 | `MsdsLabelPdfServiceImpl.drawFooter` 缺项印「（待补录）」灰色标记（`C_MUTED`），不留空、不编造；应急咨询电话有值时仍用朱红（安全语义强调） |

**放行口径**：企业档案五项缺失**不再阻断** PDF 导出与前端打印（无需 `warnConfirmed`）；真正的法规要素缺失（象形图、危险性说明）仍按 `missing` 阻断。
