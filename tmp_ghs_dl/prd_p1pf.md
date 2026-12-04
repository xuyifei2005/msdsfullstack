
### P1+-f 上游脱敏占位值识别（2026-12-01）

| # | 交付 | 实现口径 |
|---|---|---|
| 1 | 识别器 | 新增 `ruoyi-common/src/main/java/com/ruoyi/common/utils/MsdsPlaceholderUtil.java`：精确清单（已逐行核验的上游脱敏值）+ 同形地址 / 号码两条窄规则；`scrubGeneric()` 保持原通用占位语义，`scrubSupplier()` 额外过滤脱敏值 |
| 2 | 标签装配 | `MsdsLabelServiceImpl` 新增 `cleanSupplier()`，企业档案五项（名称 / 地址 / 邮编 / 电话 / 应急咨询电话）改走 `scrubSupplier`；命中脱敏值 → 落 `pending` → 印「（待补录）」 |
| 3 | 企业档案回填 | `MsdsLabelSupplierServiceImpl` 新增 `isRealValueStrict()`：地址 / 邮编 / 电话 / 应急电话 / 企业名称的回填两侧都走严格口径；脱敏值可被档案真值覆盖，档案脱敏值不回写 |
| 4 | 单条补录 | `updateMsdsSupplierInfo` 的四个联系字段改走严格口径 → 结构性假号码被拒（code=500），fail-closed |
| 5 | 端口径统一 | `MsdsLabelServiceImpl.clean()` 改为委托 `MsdsPlaceholderUtil.scrubGeneric()`，通用占位值清单收敛到单一出处 |

