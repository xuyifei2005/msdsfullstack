# 危化品仓储台账与真实落位功能方案（PC 端 + 手机端）

- 日期：2026-12-14
- 性质：需求方案 + 落地设计（含物理落位规则、数据模型、接口、验收口径）
- 目标：在已有「配伍禁忌与储存建议」之上，建立房间-柜-层-位四级真实台账，把抽象配伍判定落到真实库位——落位前自动合规校验、智能推荐空位、全库违规巡检
- 技术底座：RuoYi（Java 17 + Spring Boot 3.3）+ React Umi（PC）+ UniApp 微信小程序（手机端）+ MySQL 8.0
- 真实数据红线：台账不预置任何假房间/假柜位；库位无数据时如实空态；落位合规判定复用真实 SDS 与 GB 15603-2022 规则库，缺失即拒绝自动落位

---

## 1. 与上一模块的关系

上一模块「配伍禁忌」产出的是**抽象判定**：两个化学品该隔离/隔开/分离。但它不知道实验室真实有哪些柜、哪些位。本模块补上**物理落位层**：

```
配伍规则引擎 decide()  →  storageMode(隔离/隔开/分离)
                              ↓ 映射（本模块核心创新）
物理落位约束          →  同房间? / 同柜? → 允许或拒绝落位
```

即把「GB 的三种储存方式」翻译为「四级台账里的硬约束」，这是真实落位能自动化的关键。

## 2. 物理落位约束规则（核心，可追溯）

依据 GB 15603-2022 §3.3/3.4/3.5 的定义，把配伍判定的 `storageMode` 映射为库位约束：

| 配伍判定 storageMode | 国标含义 | 落位约束 | 判定逻辑 |
|---|---|---|---|
| `ISOLATED` | 隔离储存：同一房间分开一定距离 | 同房间不同柜即可 | 无硬约束 |
| `CUT_OFF` | 隔开储存：同一区域用隔板/墙分开 | **不得同柜**（柜体视为隔板/墙） | 同柜即违规 |
| `DETACHED` | 分离储存：不同建筑物或不同房间 | **不得同房间** | 同房间即违规 |
| 无 storageMode 且 level=TABOO/SEPARATE | 保守处理 | 按「分离」 | 不得同房间 |
| 场景标签 UNKNOWN（无资料） | 数据不足 | **禁止自动落位** | 须人工复核 |

- 多危险性取最严（沿用配伍引擎既有逻辑）。
- 每条拦截输出「对方品名 + 库位 + 等级 + storageMode + 依据条款」，可逐条追溯，不写死结论。
- 严格模式（参数 `msds.storage.check.strict=1`）：有禁忌即拒绝落位；关闭时仅告警放行并留痕。

## 3. 我主动补充完善的功能（用户未逐项列出，但对可用性关键）

| # | 补充点 | 为什么必须有 |
|---|---|---|
| 1 | 四级台账 CRUD（房间-柜-层-位） | 真实落位的前提；无台账则功能无法用 |
| 2 | 批量生成库位 | 逐位手工录入不现实，按层批量生成 N 位 |
| 3 | 落位前「预校验」按钮 | 填完品名先算合规，不写库，避免误操作 |
| 4 | 智能推荐合规空位 | 遍历空位逐个校验，按柜类型匹配度排序，告诉你放哪 |
| 5 | 移库同样校验 | 移动是最容易产生新禁忌的操作 |
| 6 | 出库释放库位 | 完整库存生命周期 |
| 7 | 全库合规巡检 | 历史落位可能因规则升版变违规，需一键全库扫描 |
| 8 | 全程日志留痕 | 谁在何时落位/移库/出库、校验结果，迎检要证据 |
| 9 | 库位图示（SVG 色块） | 房间-柜-层-位可视化，一眼看占用/空位 |
| 10 | 同柜邻位配伍展示 | 点开库位就能看到和同柜物品的禁忌关系 |
| 11 | 按化学品反查存放位置 | 从 MSDS 详情直接查它放哪了 |
| 12 | 扫码查库位 | 手机扫码即看库位存放物与配伍，现场巡检用 |
| 13 | 台账 CSV 导入 | 学校已有柜位清单可批量导入，不用逐条敲 |
| 14 | 双人双锁/防火/通风标识 | 剧毒管制类（GB §5.10）迎检重点 |
| 15 | 有效期/批次/数量 | 真实库存台账必需 |
| 16 | 手机端只读 | 小程序仅查位，写操作全在 PC 走权限，避免越权 |

## 4. 数据模型（新增 5 张表，补丁幂等、独立文件）

| 表 | 用途 | 关键字段 |
|---|---|---|
| `msds_storage_room` | 房间/库区 | room_code, room_name, building, floor, room_type, keeper, double_lock, status |
| `msds_storage_cabinet` | 柜/货架 | cabinet_code, room_id, cabinet_type, material, fire_rated, ventilated, double_lock, position_desc |
| `msds_storage_layer` | 柜内层 | layer_code, cabinet_id, layer_no, capacity_slots |
| `msds_storage_slot` | 最小库位 | slot_code, room/cabinet/layer_id（冗余）, msds_id, product_name, hazard_category, scene_tags, quantity, batch_no, expire_date, status(0空/1占/2禁用) |
| `msds_storage_log` | 出入库/移库日志 | log_no, slot_id, msds_id, op_type(IN/MOVE/OUT/AUDIT), from/to_location, check_result, check_detail(JSON), operator |

遵循项目惯例：增量补丁独立 SQL 放 `aboutproject/msdsdatabases/`，幂等可重复执行，不含 DROP，不写死库名。

## 5. 接口设计（RuoYi 规范）

### 5.1 PC 端（带权限 `system:msds:storage:*`）
- 四级 CRUD：`GET/POST/PUT/DELETE /system/msds/storage/{room|cabinet|layer|slot}/**`
- 批量生成：`POST /system/msds/storage/slot/generate`
- 落位：`POST /check`（预校验，不写库）、`POST /place`、`POST /move`、`POST /out`
- 查询：`GET /tree`、`GET /overview`、`GET /locate/{msdsId}`、`GET /slotDetail`、`GET /log/list`
- 巡检与推荐：`GET /audit`、`POST /recommend`
- 导入：`POST /import`
- 菜单：配伍禁忌目录(2500)下新增 库位台账(2510)/库位图示(2511)/合规巡检(2512) + 按钮权限(2520-2527)；同步 `react-ui/config/routes.ts`

### 5.2 手机端（匿名只读）
- `GET /system/msds/storage/public/locate/{msdsId}`（按化学品查位置）
- `GET /system/msds/storage/public/slot`（扫码/编码查库位 + 同柜邻位配伍）
- 入口：工作台「常用服务」+ 化学品详情页「库位」

## 6. 前端页面

### 6.1 PC（React + Umi，路径 `/compatibility/*`）
- `pages/Msds/StorageLedger`：三栏——左四级树、中库位清单、右库位详情与落位/移库/出库
- `pages/Msds/StorageMap`：真实台账渲染的房间-柜-层-位色块图（绿空/红占/灰禁）
- `pages/Msds/StorageAudit`：全库巡检结果与违规明细
- `services/msds/storage.ts`：全部 API + 语义色映射

### 6.2 小程序（UniApp，L2 风格）
- `pages/compatibility/locate.vue`：按化学品查 / 扫码查两种模式，纯只读
- 沿用 `vars.scss`；page 背景写非 scoped 块

## 7. 验收口径（可测、可核）

1. **落位拦截**：拿库内真实禁忌对（如硫酸+氢氧化钠）落位到同一柜 → 严格模式应拒绝；分到不同柜/房间 → 通过
2. **分离约束**：需分离的物品（如剧毒）放到同房间不同柜 → 也应拒绝（分离要求不同房间）
3. **推荐空位**：给一个化学品调 `/recommend`，返回的每个空位都应能通过 `/check`
4. **巡检**：故意制造一条违规（测试后清理），`/audit` 应列出该违规组合与依据
5. **双端一致**：手机端 `/public/locate` 与 PC 端 `/locate` 返回同一库位数据
6. **只读红线**：匿名接口不提供任何写操作；无台账时查位如实返回空，不编造
7. **构建**：后端 jar 走容器本地盘 mvn；PC 前端 tsc/build 通过；小程序脚本 node --check 通过

## 8. 已知限制 / 后续
- 库位图示为层级排列示意图，非物理尺寸/坐标图；真实坐标落图需 CAD/房间平面图数据
- 柜类型与场景标签的匹配度仅用于推荐排序，不作为强制约束（强制约束走配伍引擎）
- 台账导入按层级顺序导入（先房间→柜→层→位），parentId 需为已存在的父级 ID
- 无 SDS 匹配的品名禁止自动落位，避免无资料物品被错误放行
