# PRD · 移动端「MSDS 百科」入口重构与会员续费体系

| 项 | 值 |
|---|---|
| 版本 | v1.0 |
| 日期 | 2026-11-22 |
| 状态 | 已确认口径，待实施 |
| 关联文档 | [PRD.md](PRD.md) · [Roadmap.md](Roadmap.md) · [Technical_Architecture.md](Technical_Architecture.md) |

---

## 1. 背景与目标

当前微信小程序启动即进登录页，未登录用户什么都做不了；而「MSDS 百科」本质上是一个**面向查阅场景的公开工具**，应当**先让用户看到东西，再决定要不要注册**。

本 PRD 目标：

1. **默认入口改为检索文档页**：小程序启动即进入 MSDS 百科检索落地页，游客可读。
2. **「查看全部」进入系统全部功能模块页**：该页按 **全部 / 易制毒 / 易制爆 / 剧毒 / 一般** 五个标签页组织，点击标签即筛出该类化学品。
3. **游客可浏览不可下载**：分享、下载、收藏必须登录。
4. **免费用户配额**：非续费用户单次检索最多返回 **3 条**结果，超出显示续费引导。
5. **会员/续费体系落到后端**：新建订阅表 + 后台管理页，续费后解锁全部结果。

---

## 2. 现状实测盘点（2026-11-22，库 `msds_dev`）

### 2.1 已具备的能力（可直接复用）

| 能力 | 证据 | 结论 |
|---|---|---|
| 监管分类名录 | `msds_regulatory_category` 3 行：PRECURSOR 易制毒 / EXPLOSIVE 易制爆 / TOXIC 剧毒 | ✅ 三个标签页的数据源已存在 |
| 分类打标 | `msds_chemical_category_tag` 214 行，覆盖 **213 篇**文档 | ✅ 数量真实 |
| 分类筛选 SQL | `MsdsRegulatoryCategoryMapper.xml` 已支持 `regulatoryCategory` + `UNCLASSIFIED` 分支 | ✅ 五个标签页的过滤逻辑已有 |
| 分类统计接口 | `GET /system/msds/regulatoryCategories` 返回标签 + 真实计数 | ✅ 手机端 `api/msds/msds.js` 已封装 |
| 危险货物类别 | `msds_hazard.hazard_category` 2843/2843 行有值（如「第6.1类毒害品」「第3.2类中闪点易燃液体」） | ✅ 可作为列表危险等级真实来源 |
| 匿名访问机制 | `com.ruoyi.common.annotation.Anonymous` + `PermitAllUrlProperties`（类/方法级均生效） | ✅ 公共只读接口可用注解放行 |
| 导出鉴权 | `POST /system/msds/exportPdf` 带 `@PreAuthorize('system:msds:export')` | ✅ 下载天然要求登录 |

### 2.2 五个标签页的真实数量（实测）

| 标签 | 过滤条件 | 数量 |
|---|---|---|
| 全部 | `msds_main` 全部 | **2845** |
| 易制毒 | `category_code='PRECURSOR'` | **12** |
| 易制爆 | `category_code='EXPLOSIVE'` | **69** |
| 剧毒 | `category_code='TOXIC'` | **133** |
| 一般 | `UNCLASSIFIED`（未命中上述三类） | **2632** |

> 注：三类标签命中 214 条但只覆盖 213 篇文档（1 篇同时属于两类），全部/易制毒/易制爆/剧毒/一般之和 ≠ 2845，属正常的分类交叉。

### 2.3 缺口（本次要补的）

| # | 缺口 | 证据 | 影响 |
|---|---|---|---|
| G1 | 启动页是 `pages/login`，登录前无法访问任何页面 | `pages.json` pages 数组首项为 `pages/login` | 游客体验为零 |
| G2 | 页面跳转拦截器强制登录 | `permission.js` 白名单只有 login/register/webview | 游客进不去检索页 |
| G3 | 列表接口需 `system:msds:list` 权限 | `MsdsMainController#list` 有 `@PreAuthorize` | 匿名请求 401 |
| G4 | 库中**没有任何**会员/续费表或字段 | 全库 grep `续费|会员|subscription|到期` 仅命中 `application.yml` | 免费配额无处落地 |
| G5 | 注册通道关闭 | `sys_config.sys.account.registerUser = 'false'` | 「下载需注册」链路断裂 |
| G6 | 结果页「危险等级」是写死的假数据 | `pages/search/results.vue` 用 `item.dangerousGoodsNumber`，但 `msds_main` **无此列** | 页面显示永远 `low` |
| G7 | 只有一个「一般」语义缺失 | 分类目录没有「一般」类目 | 需要用 `UNCLASSIFIED` 兜底 |

---

## 3. 已确认的需求口径（2026-11-22 用户确认）

| # | 决策点 | 确认口径 |
|---|---|---|
| Q1 | 免费额度口径 | **单次检索最多返回 3 条**，超出显示续费引导（游客与已注册未续费用户同口径） |
| Q2 | 会员体系落点 | **新建 `msds_user_subscription` 表 + 后端接口 + PC 端「会员管理」菜单** |
| Q3 | 注册开关 | **开启注册**（`sys.account.registerUser=true`，手机端同步显示注册入口） |
| Q4 | 视觉风格 | **沿用 L2「实验室准入证」口径**（纸白 + 学术蓝 + 朱红），参考图只取功能结构 |

---

## 4. 信息架构与页面流

```
小程序启动
   └─> pages/index  【MSDS 百科 · 检索落地页】   ← 默认入口（游客可访问）
         ├─ 搜索框 + 「查询」 ──> pages/search/results  【检索结果】
         ├─ 「查看全部」      ──> pages/msds/all         【系统全部功能模块】
         │                        ├─ 标签页：全部 / 易制毒 / 易制爆 / 剧毒 / 一般
         │                        ├─ 搜索框（页内筛选）
         │                        └─ 列表行 → pages/detail/index  【化学品详情】
         ├─ 分类卡片（易制毒/易制爆/剧毒/一般 + 真实数量） ──> pages/msds/all?category=XXX
         └─ 扫码 / 收藏 / 历史 / 公告（收藏与历史需登录）
```

**路由与拦截调整**

- `pages.json`：pages 数组首项改为 `pages/index`（原 `pages/login`），新增 `pages/msds/all`、`pages/mine/member`。
- `permission.js` 白名单新增：`/pages/index`、`/pages/msds/all`、`/pages/search/index`、`/pages/search/results`、`/pages/detail/index`、`/pages/document/detail`。
- 受保护页面（收藏、历史、我的、设置）保持登录要求。

---

## 5. 数据模型

### 5.1 `msds_user_subscription`（会员订阅）

| 字段 | 类型 | 说明 |
|---|---|---|
| subscription_id | bigint PK | 主键 |
| user_id | bigint NOT NULL | 关联 `sys_user.user_id`，唯一索引 |
| user_name | varchar(64) | 用户名冗余，便于后台检索 |
| plan_code | varchar(32) | FREE / PRO / ENTERPRISE |
| plan_name | varchar(64) | 套餐名 |
| status | varchar(16) | ACTIVE / EXPIRED / CANCELLED |
| start_time / expire_time | datetime | 生效与到期时间 |
| quota_limit | int | 单次可见条数，0 或 NULL 表示不限 |
| renew_count | int | 累计续费次数 |
| last_renew_time | datetime | 最近续费时间 |
| source | varchar(32) | ADMIN / ORDER |
| remark / create_by / create_time / update_by / update_time | - | 通用审计字段 |

### 5.2 `msds_subscription_record`（续费流水）

记录 `user_id / plan_code / action_type(NEW|RENEW|UPGRADE|CANCEL) / days / amount / operator / remark / create_time`。

### 5.3 `sys_config` 新增键

| key | 默认值 | 用途 |
|---|---|---|
| `msds.member.free.quota` | `3` | 免费/游客单次检索可见条数（可后台调） |
| `msds.member.register.guide` | `true` | 是否展示下载需注册的引导 |

---

## 6. 接口契约

### 6.1 公共只读（`@Anonymous`，带 token 时识别用户身份）

**`GET /system/msds/public/list`**

入参：`pageNum`、`pageSize`、`productName`、`casNumber`、`regulatoryCategory`、`regulatorySubCategory`

响应：

```json
{
  "code": 200, "msg": "查询成功",
  "rows": [{ "id": 4777, "productName": "硫酸", "productAlias": "…",
             "productEnglishName": "Sulfuric acid", "casNumber": "7664-93-9",
             "msdsCode": "…", "categoryNames": "剧毒", "hazardCategory": "第8.1类酸性腐蚀品" }],
  "total": 2845,
  "quota": { "logged": true, "member": false, "planCode": "FREE", "planName": "免费版",
             "status": "EXPIRED", "expireTime": null, "remainDays": 0,
             "limit": 3, "shown": 3, "needRenew": true, "needLogin": false,
             "message": "免费用户单次仅可查看 3 条，续费后解锁全部结果" }
}
```

- `total` 始终是**真实命中总数**（让用户知道还有多少）。
- 非会员时 `rows` 被裁剪到 `limit` 条，`quota.shown` 记录实际返回条数。

**其它公共端点**

| 端点 | 说明 |
|---|---|
| `GET /system/msds/public/{id}` | 详情（游客可读） |
| `GET /system/msds/public/categories` | 分类 + 真实计数（支持 productName/casNumber 过滤） |
| `GET /system/msds/public/statistics` | 总量 / 已打标 / 未分类 / 分类数 |

### 6.2 会员（登录）

| 端点 | 权限 | 说明 |
|---|---|---|
| `GET /system/msds/subscription/my` | 登录即可 | 当前用户会员状态 |
| `GET /system/msds/subscription/list` | `system:msds:subscription:list` | 后台分页列表 |
| `GET /system/msds/subscription/{id}` | `system:msds:subscription:query` | 详情 |
| `POST /system/msds/subscription` | `system:msds:subscription:add` | 开通/新增 |
| `PUT /system/msds/subscription` | `system:msds:subscription:edit` | 修改 |
| `DELETE /system/msds/subscription/{ids}` | `system:msds:subscription:remove` | 删除 |
| `POST /system/msds/subscription/renew` | `system:msds:subscription:renew` | 续费（顺延天数 + 写流水） |
| `GET /system/msds/subscription/records` | `system:msds:subscription:list` | 续费流水 |

---

## 7. 配额与鉴权矩阵

| 身份 | 浏览列表/详情 | 单次可见条数 | 下载 PDF / 分享 | 收藏 |
|---|---|---|---|---|
| 游客 | ✅ | 3 | ❌ 引导注册 | ❌ 引导登录 |
| 已注册 · 未续费/过期 | ✅ | 3 | ✅ | ✅ |
| 已注册 · 订阅有效 | ✅ | 不限 | ✅ | ✅ |
| PC 端管理员 | ✅（走 admin 接口） | 不限 | ✅ | ✅ |

> **关键约束**：配额裁剪必须在**后端**执行，前端只负责展示。移动端走 `/system/msds/public/**`，PC 端走 `/system/msds/list`，互不影响。

---

## 8. 分阶段实施

| 阶段 | 内容 | 产出 |
|---|---|---|
| P0 | SQL 补丁：建表 + 菜单 + 参数 + 开注册 | `aboutproject/msdsdatabases/msds_ext_subscription_patch.sql` |
| P1 | 后端订阅域/服务/接口 + 公共只读接口 + 配额裁剪 | Java 新增 8 个文件 |
| P2 | 手机端：入口、白名单、落地页、全部功能模块页、结果页配额条 | Vue/JS 改 7 个文件 |
| P3 | PC 端会员管理页 | `react-ui/src/pages/Msds/Subscription` |
| P4 | 编译 + 三态实测（游客 / 免费账号 / 会员账号） | 实测记录 |

---

## 9. 验收清单

- [ ] 小程序启动直接进入 MSDS 百科检索页，**未登录**也能看到搜索框与「查看全部」。
- [ ] 「查看全部」进入全部功能模块页，五个标签页数量分别为 2845 / 12 / 69 / 133 / 2632（实时接口）。
- [ ] 点击「易制毒」只返回 12 条，且每条带「易制毒」标签。
- [ ] 游客检索一次只返回 3 条，并出现续费引导条。
- [ ] 游客点「下载MSDS文档」→ 弹注册/登录引导，不发起下载请求。
- [ ] 会员账号检索返回全部结果且无引导条。
- [ ] 后台「会员管理」可给用户开通/续费，手机端会员中心立即显示到期时间。
- [ ] 列表页危险等级来自 `msds_hazard.hazard_category`，不再是写死值。

---

## 10. 风险与已知坑

| 风险 | 规避方式 |
|---|---|
| 分页被前置查询吃掉（startPage 之后必须有第一条 SQL） | 配额查询等 DB 操作**一律放在 startPage 之前** |
| 后端分页参数名是 `current` 而非 `pageNum` | 公共接口显式同时兼容 `pageNum` / `current`，自建 PageHelper 分页 |
| 种子脚本 `USE msds_dev` 硬编码 | 增量补丁独立成文件，不进全量重建脚本；执行前确认目标库 |
| `INSERT ... ON DUPLICATE KEY UPDATE` 首插不走 UPDATE 分支 | 菜单初始化用 `INSERT IGNORE` + 显式 id 规避 |
| 小程序 `page` 选择器在 scoped 下失效 | 页面底色写非 scoped 样式块 |
| 游客 401 弹「登录状态已过期」 | 公共接口不带 token 也不会 401；前端仅在需登录动作上引导 |
