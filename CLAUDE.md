# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

MSDS (Material Safety Data Sheet) Management System - A full-stack chemical safety data management platform built on the **RuoYi framework**.

**Important**: This is a secondary development project based on the open-source RuoYi framework. All development must follow RuoYi's architecture specifications and coding standards.

### Technology Stack

- **Backend**: Java 17 + Spring Boot 3.3.0 + RuoYi Framework 3.8.8
- **Frontend**: React 18 + TypeScript + Ant Design Pro + Umi Framework
- **Mobile**: UniApp + Vue + uView UI (WeChat Mini Program)
- **Database**: MySQL 8.0
- **Cache**: Redis
- **Deployment**: Docker Compose (Windows 11 + WSL2 + Docker Desktop)

### Project Structure

```
msdsfullstack/
├── msdsPC/ruoyi-MsdsPc-react/    # Backend + Web Frontend
│   ├── ruoyi-admin/              # Web service entry
│   ├── ruoyi-framework/          # Framework core (security, config, utils)
│   ├── ruoyi-system/             # System management (users, roles, menus, dicts)
│   ├── ruoyi-common/             # Common utilities and constants
│   ├── ruoyi-generator/          # Code generator
│   └── react-ui/                 # React frontend
├── wechatapps/RuoYi-Msds-App/    # UniApp mobile app
├── msdsdocker/                   # Docker deployment configs
└── aboutproject/                 # Documentation
```

## Development Environment

### Critical: WSL2 + Docker Desktop

**All backend and frontend code MUST be compiled and run inside Docker containers** on Windows 11 WSL2.

- **DO NOT** run Maven or npm commands directly on Windows host
- **DO** use `docker-compose exec` to enter containers for command execution
- **Mobile app** is developed on Windows host using HBuilderX (not in Docker)

### Common Commands

```bash
# Start all services
cd msdsdocker
docker-compose up -d

# View logs
docker-compose logs -f msdsbackend
docker-compose logs -f msdsnginx

# Enter backend container (for Maven commands)
docker-compose exec msdsbackend bash
mvn clean package -DskipTests

# Enter frontend container (for npm commands)
docker-compose exec msdsfrontend bash
npm install
npm run dev

# Stop services
docker-compose down
```

### Troubleshooting: 开发环境常见故障

**登录页报 504 / 验证码获取失败**

前端 dev server（`localhost:8000`）把 `/api/**` 代理到后端 `msdsbackend:8080`，后端容器没起来时代理超时即返回 504。排查顺序：

```bash
docker ps --filter name=msds          # msdsbackend 是否 Up (healthy)
docker logs --tail 50 msdsbackend     # 是否还在 Maven 编译 / 有无启动异常
```

> `/app` 挂载的是 Windows 目录，Docker Desktop 跨系统 IO 很慢，`mvn -DskipTests package` 完整编译一次需要 40 分钟以上。
> 后端启动脚本 `msdsdocker/backend-start.sh` 会在「jar 已存在且没有更新的源码」时跳过编译，直接复用 `ruoyi-admin/target/ruoyi-admin.jar`（秒级启动）。
> 强制重新编译：`docker compose exec msdsbackend rm -f /app/ruoyi-admin/target/ruoyi-admin.jar`，或启动前设置 `FORCE_BUILD=1`。

**后端报 `UnknownHostException: msdsmysql`**

Docker Desktop 重启后，容器可能丢失自定义网络的端点（`docker inspect msdsmysql` 的 `NetworkSettings.Networks` 为空）。修复：

```bash
docker network connect msdsdocker_msds_network msdsmysql
```

容器名即网络别名，接回后端即可通过 `msdsmysql:3306` 访问。

**检索页提示「智能检索异常」或搜危化品返回 0 条**

先确认是「代码问题」还是「数据问题」—— 绝大多数情况是后者：

```bash
# 1) 查文档总数（不要信 information_schema.table_rows，那是过期估算值）
docker exec msdsmysql mysql -uroot -p<pwd> msds_dev -e "SELECT COUNT(*) FROM msds_main;"

# 2) 直接打检索接口，看返回体里的 code/rows/total
#    GET http://localhost:18081/system/msds/search/intelligent?keyword=硫酸&searchType=general&sortBy=relevance
```

- 文档数远少于预期（正常应为 **2845** 篇）→ 数据库被清空过，需要重新导入数据集，见下节。
- 文档数正常但检索 0 条 → 才需要排查 `MsdsSearchMapper.xml` 的匹配条件。
- 页面提示「智能检索异常」而接口直调正常 → 前端响应体分支判断有问题（旧代码在响应体缺 `code`/`rows` 时误判为空结果）。

**MSDS 数据集导入（数据库被清空后恢复）**

完整数据集：`aboutproject/msdsdatabases/jfkjmsds20260310/msds_dev.sql`（19MB，2845 篇 `msds_main`）。
注意 `aboutproject/msdsdatabases/msds_complete_database.sql`（71KB）**只是初始化种子**，0 条 `msds_main`，用它重建库必然是空库。

导入要点（2026-11-19 实测流程）：

- 只导文档相关表（`msds_*`），**不要导 `sys_*`**，否则会覆盖当前菜单/用户/角色配置。
- 先备份：`mysqldump` 出 `msds_*` 文档表快照存到 `aboutproject/msdsdatabases/backup_*.sql`。
- 子表去掉自增 `id` 列、改用显式列清单插入，避免与现有 id 段冲突；主表保留原 id 以维持子表 `msds_id` 外键。
- `cas_number` / `msds_code` 是 UNIQUE，导入前先处理同名冲突（同名不同物时保留信息更完整的一条）。
- `SET FOREIGN_KEY_CHECKS=0` 时 ON DELETE CASCADE 不生效，需手工清理孤儿行。
- 导入用 `docker cp` 进容器后 `docker exec -i` 执行；Windows 管道传 30MB SQL 会超时。

**统计计数 / 热门搜索的「真实数据」链路**

这两处曾长期显示 0 或空，根因是**只有表和实体、没有写入路径**：

- `msds_document_statistics`（查看/下载/收藏计数）与 `msds_document_access_log`（访问明细）
  原本**没有任何 Mapper 写入代码**，页面计数永远是 0。现已补齐：
  `MsdsDocumentStatisticsMapper` → `MsdsDocumentStatisticsServiceImpl` →
  `MsdsDocumentStatisticsController`（`/system/msds/statistics/**`），
  详情页进入记 `view`、导出 PDF 记 `download`、点收藏记 `favorite`。
- `msds_search_suggestion`（策展词条）表原本**零数据**且**无对外 CRUD 接口**。
  现热门搜索 = `msds_search_history` 真实搜索历史聚合（近 30 天，按次数倒序）
  + 策展词条（`keyword_type='hot'`）合并，按关键词去重；
  策展词条可通过 `/system/msds/search/suggestion/**` 增删改查。

> **坑一**：`msds_audit_log` 表原本**根本不存在**（种子 SQL 和全量 dump 都没有），
> 而 `MsdsMainController.exportPdf` 会写审计日志 → 真实下载必然 500。
> 已补建该表并写回种子 SQL `msds_complete_database.sql`。

> **坑二**：`INSERT ... ON DUPLICATE KEY UPDATE` 在**首次插入**时不会走 UPDATE 分支，
> 若初始值写死为 0，则「第一次查看」不计数、第二次才 +1。
> 正确写法：VALUES 里按 action 决定初始值是否为 1。

**种子脚本 `msds_complete_database.sql` 的两个坑（高危）**

1. **硬编码 `USE msds_dev`** —— 想在临时库验证必须先改写该行，
   否则脚本会 DROP 并重建**生产库**的 `sys_*` 与 `msds_*` 表（2026-11-19 已因此清空过一次用户/角色/菜单）。
   验证前务必：`$c -replace 'USE msds_dev;','USE msds_seedtest;'`。
2. **缺少 `SET FOREIGN_KEY_CHECKS = 0`** —— `chemical_category` 早于 `msds_main` 被 DROP，
   而 `msds_main` 上有指向它的外键，MySQL 8.0 直接报 ERROR 3730，
   初始化在第 331 行中断，**后续所有表都建不出来**（这正是「容器重建后统计/收藏表全没了」的机制性原因）。
   已补：文件头 `SET FOREIGN_KEY_CHECKS = 0`，文件尾恢复。

> 增量补丁用独立文件承载，别塞进全量重建脚本：
> `aboutproject/msdsdatabases/msds_ext_menu_patch.sql`（菜单/权限，幂等可重复执行）。
> 备份来源：`msds_dev全20251031.sql`（含 sys_* 完整数据）。
> 注意各历史 dump 的 `sys_menu` 基线不同（2036/2043/2064 等菜单是 2025-10 之后手工加的，任何备份里都没有），
> 恢复时需按实测记录单独补回。
**MSDS 详情弹窗「看不清 + 整章空白」（2026-11-19 修复）**

- **字段值几乎不可见**：全局 `src/global.less` 的 `Descriptions增强` 残留了深色主题配色
  （`.ant-descriptions-item-content { color: #e6f7ff }`），白底上对比度约 1.1:1。
  全局已是「现代明亮风格」，此处必须用深色（内容 `#0f172a`、标签 `#334155`）；
  `.ant-timeline-item-content` 同理。对照实测：修复前计算色 `rgb(230,247,255)`，修复后 `rgb(15,23,42)`。
- **完整度是写死的**：`MsdsDetail.tsx` 里「85% / 12 个章节完整 / 4 个不完整」是假数据，
  现按各章节接口返回的真实字段填充率计算（占位值 `-`、`无资料` 视为未填写）。
- **第 16 章「其他信息」整章空白**：前端从未调用 `getOtherInfoByMsdsId`，
  且 `MsdsOtherInfoMapper.xml` 写的是 `reference_list`，而真实库表与全量 dump 的列名是
  **`references`（MySQL 保留字，SQL 里必须加反引号）** → `/system/msds/otherInfo/**` 直接 500。
  修复后该章可显示真实的数据来源/免责声明（1131 行记录里 114 行有免责声明）。
  种子 SQL 已同步改成 `` `references` ``。
- **改 mapper XML 后必须重打后端 jar**：mapper 打在 `ruoyi-system` jar 里再塞进 `ruoyi-admin.jar`，
  只改 XML 不重打，接口不会变。Windows 挂载盘编译要 40+ 分钟，可靠做法是
  把源码 tar 进容器本地盘 `/tmp` 再 `mvn -DskipTests package`（实测 1 分 17 秒），
  把 jar 拷回 `/app/ruoyi-admin/target/` 再重启容器（启动脚本会因 jar 比源码新而跳过重编译）。

**列表页搜索结果排序（精确匹配要排最前）**

`MsdsMainMapper.selectMsdsMainList` 用 `product_name like '%关键词%'` 匹配，
但排序若固定为 `order by create_time desc`，用户输入的化学品本身会被排到中间甚至第 4 页。
现按匹配质量排序：名称精确 > 别名精确 > CAS精确 > 英文名精确 > 名称前缀 > 别名前缀 > 其余，
同级再按 `length(product_name)`、`id` 升序；只有 CAS 关键词时 CAS 精确优先；无关键词保持原顺序。
> 例：搜「硫酸」→ 首条是 id=4777「硫酸」（CAS 7664-93-9），其次硫酸镉/硫酸汞…；
> 「亚硫酸氢钠」这类包含但非前缀的排到后面。
> 注意：库里可能**不存在**完全同名记录（例：搜「乙醇」无同名文档，最接近的是「乙醇[无水]」），
> 这属于数据实况，不要靠改排序掩盖。

**手机端登录/注册页改版：GHS 危化品标识 + 深墨工业风（2026-11-22）**

认证页已从「紫色渐变 + 模糊圆球」模板重做为 **GHS 警示标识 + 深墨工业风**。
样式全部集中在 `wechatapps/RuoYi-Msds-App/static/scss/auth.scss`，
`pages/login.vue` 与 `pages/register.vue` 各自 `@import '@/static/scss/auth.scss'`。

- **视觉**：深炭黑底 + 危险信号琥珀 `#FFB020` + GHS 红 `#E5484D`；
  品牌标识用真实 GHS 象形图（白底红边菱形 + 火焰）替代原来的 logo 方块。
- **`page` 选择器必须写在非 scoped 样式块**：`scoped` 编译后是 `page[data-v-x]`，
  匹配不到小程序根节点 → 页面底色失效。登录/注册页各带一个 `<style lang="scss">`（无 scoped）。
- **原生 `<input>` 必须显式 `background-color: transparent`**，否则 H5 / 小程序下会露出白色方块。
- **flex 子项要写 `min-width: 0`**：`<input>` 有固有宽度，`flex: 1` 配 `min-width: auto`
  会撑破容器（验证码图溢出面板就是这么来的）。
- **自定义导航栏**：`pages.json` 中登录/注册页设 `navigationStyle: custom`，
  页面内用 `uni.getSystemInfoSync().statusBarHeight` 补状态栏高度。
- **安全**：移除了写死的 `admin / admin123` 预填，也删掉了只会弹 toast 的假「其他方式登录」入口。
- 视觉稿（可直接浏览器打开）：`aboutproject/UX_Spec/preview/auth-login.html`、`auth-register.html`。

- **注册入口开关是「后端为准」**：`config.js` 的 `appInfo.allowRegister` 只控制登录页显不显示「立即注册」，
  真正的闸门在后端 `SysRegisterController` → `sys_config` 的 `sys.account.registerUser`。
  实测（2026-11-22，库内值 `false`）：`POST /register` 返回 `{"code":500,"msg":"当前系统没有开启注册功能！"}`，
  `utils/request.js` 在 `code===500` 时会 toast `res.data.msg`（`errorCode` 里没有 500 键，不会被覆盖），
  用户能看到后端原话。两处开关必须同步改，否则会出现「前端有入口后端拒绝」或「前端无入口后端已开」的错配。
  注意 `GET /system/config/configKey/{key}` 需要登录态，登录前拿不到该值 → 前端只能做配置镜像。
- 已清理 `pages/login copy.vue`、`pages/register copy.vue` 两个旧紫色模板死文件（不在 `pages.json`、无任何引用）。
> 登录页是深色、首页是浅色毛玻璃，属于「入口页与内容页分离」的刻意处理；
> 若要统一风格，需要同时改首页/工作台/我的三页，别只改一半。

### 手机端视觉体系 · L2「实验室准入证」（2026-11-22 全端定稿）

**全端统一风格，不再另起第二套。** 设计稿留在 `aboutproject/UX_Spec/preview/`
（`mobile-style-lab.html` 选型总览、`login-lab-options.html` 登录页六款）。
登录页方向 = **L2 实验室准入证**（纸白卡面 + 朱红标头 + 学术蓝）。

#### 样式分层（新增页面一律按此走）

| 文件 | 层级 | 作用 |
|---|---|---|
| `static/scss/vars.scss` | 变量 | 色板/字体/圆角/间距，页面 scoped 块 `@import` |
| `static/scss/theme.scss` | 全局类 | `page` 底色 + `.plate/.sec-head/.entry/.chip/.btn-ink/.empty/.stamp` |
| `static/scss/auth-pass.scss` | 认证页 | 登录/注册共用（L2 准入证） |
| `static/scss/bridge.scss` | 收口层 | 旧页面用 `!important` 统一到新风格（自带 `@import "vars"`） |

`static/scss/index.scss` 引入顺序：`theme.scss → global.scss → colorui → iconfont`。

#### 色板（全局唯一口径）

纸白 `#F2EFE7` · 卡面 `#FFFDF8` · 次级面 `#EFEBE1` · 墨色 `#1C1B18` ·
次级文字 `#4A463D` · 弱文字 `#8C8677` · 发丝线 `#D8D1BF` ·
**学术蓝 `#1B4F8C`（主强调）** · **朱红 `#B23A32`（危险性语义）**

#### 排版与语汇

- 标题用 **宋体**（`$serif`），编号/英文副标用 **等宽**（`$mono`），正文黑体。
  **禁用** Inter / Roboto / Arial 等通用 AI 味字体。
- 分区标题 = 宋体中文 + 等宽英文副标（`.sec-head`）；档案信息板 = 白纸面 + 左侧学术蓝竖线（`.plate`）。
- 圆角统一 4rpx（`$radius`），不用大圆角；列表用发丝线不用卡片。
- 安全性语义一律朱红，正常操作一律学术蓝。
- **档案字段（证号/编号/有效期等）一律空白待核验**，不填任何编造值。

#### uni-app 实现坑（登录/注册页已踩）

- `page` 背景必须写在**非 scoped** 样式块，`scoped` 下编译成 `page[data-v-x]` 不生效。
- 原生 `<input>` 必须显式 `background-color: transparent` **且 `border: none`**，
  否则 H5/小程序会露出白色方块与浏览器默认四边边框。
- flex 子项要写 `min-width: 0`，否则 `<input>` 撑破容器（验证码溢出面板）。
- 小程序**不支持内联 SVG**：GHS 菱形标识走静态 PNG `static/images/auth/ghs-mark.png`。
- 渐变条纹要用**绝对长度**（`12rpx`），用百分比是相对斜线长度，条纹会只剩 1–2 条。
- 认证页自绘导航需 `uni.getSystemInfoSync().statusBarHeight` 补状态栏高度。

### 化学品详情页改版 · L2「档案卷宗」风（2026-11-23）

`pages/detail/index.vue` 已从旧蓝渐变风整页重做为 L2 口径（纸白 + 学术蓝 + 朱红 + 宋体/等宽）。
设计稿与实拍：`aboutproject/UX_Spec/preview/shot-detail-l2.png`（整页）、`shot-detail-l2-top.png`（首屏）。

- **封面 = 准入证**：朱红标头（安全技术说明书 / SAFETY DATA SHEET）+ 危险性 chip + 宋体品名
  + 等宽英文名 + CAS/分子式行 + 底部「危险性」提示条。
- **章节 = 档案卷宗**：卡片标题为 `01 基本信息 / BASIC` 形式（等宽蓝色编号 + 宋体中文 + 等宽英文），
  正文用「等宽键 + 宋体值」档案字段行；危险性长段落用蓝色小标签 + 正文块。
- **GHS 象形图**：白底朱红菱形（CSS `rotate(45deg)` + 图标反向旋转），只依据
  `hazardCategory` / `warningWord` 判定（GHS01/02/03/05/06/08/09）；
  **不要**拿健康危害/燃爆等长段落做关键词判定，否则「本品可燃」会被误判成易燃象形图。
  监管名录标签（易制毒/易制爆/剧毒）不是 GHS 象形图，只作 chip 显示。
- **收口层陷阱**：`bridge.scss` 压 `.chemical-header` 时只写 `background-color`，
  页面里 `background: linear-gradient(...)` 的**渐变图不会被压掉** →
  出现「墨色字压在蓝渐变上」的看不清（与 11-19 那个 bug 同款成因）。
  现在 `.chemical-header` 补了 `background-image: none !important`；新页面直接写原生 L2 样式，别依赖 bridge。
- **假数据清理**：急救「对医生的提示」原来在接口为空时硬塞三条医学结论，现已删除，
  改为「本档未登记「对医生的提示」」空态；「相关推荐」实为最新列表，已改名「最新收录 / NEWEST」，
  且 CAS 行不再错用 `productAlias`。
- **H5 调试注意**：`App.vue#checkLogin` 在 H5 启动时无条件 `reLaunch('/pages/login')`，
  游客在 H5 直接访问 `/pages/detail/index` 会被踢到登录页（与「游客可浏览」口径冲突，待修）。
  做无头截图验证时需先注入登录态：登录接口拿 token → 写入 `localStorage['App-Token']`（键名见 `utils/auth.js`）。

### 手机端「MSDS 百科」入口重构 + 会员续费体系（2026-11-22）

**默认入口不再是登录页**：小程序启动直接进 `pages/index`（MSDS 百科检索落地页），游客可读。
`pages.json` 的 pages 数组**首项 = 启动页**（原来首项是 `pages/login`）。

| 页面 | 作用 | 游客 |
|---|---|---|
| `pages/index` | MSDS 百科落地页（搜索框 + 查询 + 查看全部 + 监管分类卡片） | ✅ 可浏览 |
| `pages/msds/all` | 系统全部功能模块页：全部/易制毒/易制爆/剧毒/一般 五个标签页 | ✅ 可浏览 |
| `pages/search/index` | 搜索页（结果跳 msds/all） | ✅ 可浏览 |
| `pages/search/results` | 旧结果页，保留为跳转入口（redirectTo → msds/all） | ✅ 可浏览 |
| `pages/detail/index` | 化学品详情（各章节走公共只读接口） | 浏览可，下载/分享/收藏需登录 |
| `pages/mine/member` | 会员中心（订阅状态、到期时间、续费说明） | 需登录 |

**五个标签页数量（真实接口 `/system/msds/public/categories`）**

`ALL 2845` · `PRECURSOR 易制毒 12` · `EXPLOSIVE 易制爆 69` · `TOXIC 剧毒 133` · `UNCLASSIFIED 一般 2632`
（「一般」= 未命中三部监管名录；后端 `UNCLASSIFIED` 分支即 `not exists msds_chemical_category_tag`）

**配额口径（2026-11-22 用户确认）**

- 游客与**未续费**用户：单次检索**最多返回 3 条**（`sys_config.msds.member.free.quota` 可后台调），
  `total` 仍返回真实命中总数，前端据此显示续费引导。
- 订阅有效：不限量。
- **裁剪必须在后端做**（`MsdsPublicController#list`），前端只负责展示；
  移动端走 `/system/msds/public/**`，PC 端走 `/system/msds/list`，互不影响。

**后端新增**

- `MsdsPublicController`（`/system/msds/public`，类上 `@Anonymous`）：list / {id} / categories /
  statistics，以及各章节只读端点（component / firstaid / leakResponse / physicalchemical /
  hazard / exposure / handling / disposal）。带 token 时可识别用户身份。
- `MsdsSubscriptionController`（`/system/msds/subscription`）：`/my` + 后台
  list/add/edit/remove/renew/records，权限 `system:msds:subscription:*`（菜单 2200-2205，仅超管）。
- 表：`msds_user_subscription`（一人一条，`uk_msds_subscription_user`）、
  `msds_subscription_record`（开通/续费流水）。
- 补丁脚本：`aboutproject/msdsdatabases/msds_ext_subscription_patch.sql`（幂等，不含 DROP）。

**踩坑**

- **配额查询必须放在 `PageHelper.startPage()` 之前**：它要查库，放在前面会把分页吃掉
  （`startPage()` 之后的第一条 SQL 必须就是列表查询）。
- 后端分页参数名是 **`current`** 而不是 `pageNum`（`TableSupport.PAGE_NUM`），
  公共接口显式同时兼容 `pageNum` / `current`。
- `msds_main` **没有** `dangerous_goods_number` / `risk_level` / `file_path` 列：
  结果页原来的「危险等级」是写死的，详情页的分类标签是按名称猜的（硫酸→易制毒）。
  现已改为真实来源：`msds_hazard.hazard_category`（危险货物类别）与
  `msds_chemical_category_tag`（监管名录标签）。
- 详情页下载改为真实 `POST /system/msds/exportPdf?id=`
  （`uni.request` + `arraybuffer` + `wx.getFileSystemManager`），
  游客先经 `utils/guard.js` 的 `requireLogin` 拦截。
- 微信小程序内分享无法真正拦截，改为 `onShareAppMessage` 在未登录时分享落地页并引导注册。

### 会员自助续费 · 支付接入（P1–P4 已落地，2026-11-23）

方案文档：`aboutproject/PRD/PRD_会员自助续费支付接入方案.md`；增量补丁：`aboutproject/msdsdatabases/msds_ext_payment_patch.sql`（幂等，已执行）。

**通道**：**双通道**。`sys_config.msds.pay.channel` = `VIRTUAL`（小程序虚拟支付，个人主体，当前默认）
| `JSAPI`（标准微信支付，企业主体；公司主体到位后**一行配置切回**，JSAPI 实现全部保留）。
PC 端保留管理员代开/代续费/退款。

> **重要偏离原方案**：**没有引入 `weixin-java-pay` SDK**，改为自实现微信支付 APIv3 客户端
> （`MsdsWxPayClient`，JDK HttpClient + Jackson + JDK crypto）。三个原因：
> ① 4.8.0 **没有 `createOrderSign`**，JSAPI 调起签名与回调验签解密本来就得自己写；
> ② `weixin-java-common` 会传递引入 jedis / jedis-lock / redisson / spring-data-redis / xstream
> 等重依赖，与本项目 Redis(Lettuce) + Spring Boot 3 有冲突风险；
> ③ 零新增第三方依赖，构建更快、类路径更干净。SDK 当时只被当作 API 参考（用 `javap` 逐类核实）。

**数据模型**

| 表 | 用途 |
|---|---|
| `msds_subscription_plan` | 套餐（price/days/quota_limit/status/agreement_url），**订单金额唯一来源** |
| `msds_payment_order` | 支付订单（`out_trade_no` 唯一 = 幂等锚点） |
| `msds_payment_refund` | 退款单（`refund_no` 唯一） |
| `msds_subscription_record` | **复用**，支付流水 `action_type='PAY'`，退款回收写 `CANCEL` |

菜单：2210-2213 套餐管理、2220-2222 支付订单（仅超管）。初始套餐 PRO_MONTH 29.90/30d、PRO_QUARTER 79.00/90d、PRO_YEAR 299.00/365d。

**接口**

- 小程序侧（`/system/msds/pay`）：`GET /plans`、`GET /config`（匿名）、`POST /prepay`、`GET /order/{outTradeNo}`（前端轮询）
- 微信回调（匿名）：`POST /notify`、`POST /refundNotify`
- 后台（`/system/msds/payment`）：订单列表/详情、退款列表、`POST /refund`、`POST /order/close`、`POST /reconcile`
- 后台套餐（`/system/msds/plan`）：CRUD，权限 `system:msds:plan:*`

**幂等（三重）**：`out_trade_no` 唯一索引 + **条件更新占位**（仅 PENDING/CLOSED/FAILED 可抢成 PROCESSING，受影响行数=1 才继续）+ 同事务完成「订单状态 + 权益发放 + 流水写入」。重复回调受影响行数为 0 → 按幂等成功返回。**未用 Redis 锁**：DB 行锁 + 条件更新已足够，少一层依赖少一类故障。

**密钥红线**：APIv3 密钥 / 商户私钥 / AppSecret **只进环境变量 + 挂载文件**，禁止进 `sys_config`（超管后台可见）。
`msdsdocker/docker-compose.yml` 已加 `MSDS_PAY_*` 变量与 `msdspay_keys:/app/pay` 命名卷；生产用 `.env.prod` 注入。

**三个必须记住的坑**

1. **`xss.excludes` 必须包含回调地址**：RuoYi 的 XSS 过滤器会清洗 JSON 请求体
   （`EscapeUtil.clean(...).trim()`），微信回调报文被改动 → **验签必失败、回调一直重试**。
   已配 `/system/msds/pay/notify,/system/msds/pay/refundNotify,/system/msds/pay/deliver`（虚拟支付推送入口同样不能被改写报文）。
2. **Java 15+ 的 `"\s"` 是「空格字符」字面量**（JEP 378），不是正则空白类 —— 用它清不掉 PEM 换行，
   会报 `Illegal base64 character a`（0x0A 的十六进制就是 a）。清 PEM 请用白名单
   `replaceAll("[^A-Za-z0-9+/=]", "")`。
3. **微信支付公钥与商户证书序列号是两个东西**：请求签名用**商户证书序列号**，
   应答/回调验签用**平台公钥（或平台证书序列号）**。

**iOS 策略（2026-11-23 已反转）**：~~iOS 小程序不支持虚拟支付~~ —— **该结论已过时**。
微信现已支持 iOS 虚拟支付（走 Apple 支付 / Apple IAP）。现行做法：移动端**不再隐藏支付入口**，
改为拉起前校验**微信客户端 ≥ 8.0.68**，不满足则提示升级（文案取 `msds.pay.iosTip`）；
后端**禁止对 iOS 订单调 `refund_order`**（开发者无主动退款权限，退款引导用户走 App Store 申请），
判定依据是 `query_order` 返回的 `order.order_type == 7`。

**实测结论（2026-11-23，本地生成临时测试密钥 + 自签回调报文验证）**

- 匿名套餐列表 3 条、支付配置开关/回调地址/iOS 提示正确；下单（mock）→ 订单 SUCCESS → 查单 `paid=true` → 会员 `limit=null`（不限量）、到期时间 +30 天。
- **真实签名回调链路**：篡改签名 → HTTP 500 拒绝；合法回调 → 200 SUCCESS，订单落 `transaction_id`、会员时长顺延 90 天；**重复回调 → 仍 200 SUCCESS 且会员时长只加一次、流水只有一条 PAY**。
- **退款**：订单 → REFUNDED、退款单 SUCCESS、会员时长回收 90 天、流水写 `CANCEL days=-90 amount=-79.00`。
- 联调数据已清理，`msds.pay.mock` 还原为 `false`，验证码开关还原为 `true`。


### 小程序虚拟支付 · 个人主体通道（2026-11-23，V2 改造已落地）

方案文档同篇 §18；增量补丁：`aboutproject/msdsdatabases/msds_ext_virtualpay_patch.sql`（幂等，已执行）。

**为什么换通道**：现有小程序 `wx4929a8cceb740827` 是**个人主体**，开不了微信支付商户号；
微信自 2026-08-31 起向个人主体开放虚拟支付（服务类目须含「工具」）。个人主体月限额 10 万元；
Android 费率 1%、iOS 12%（Apple 佣金）；Android 结算 T+3、iOS 约 45–60 天。

**与 JSAPI 是两套完全独立的链路（别混用）**

| 维度 | 标准微信支付 | 小程序虚拟支付 |
|---|---|---|
| 前端 API | `wx.requestPayment` | `wx.requestVirtualPayment` |
| 商品形态 | 任意金额 | **只能是道具**，价格由 MP 道具管理定义 |
| 出站签名 | RSA-2048 + APIv3 密钥 | **HMAC-SHA256(AppKey)**：`paySig = hex(hmac_sha256(appKey, uri + "&" + postBody))` |
| 用户态签名 | 无 | `signature = hex(hmac_sha256(sessionKey, signData))` |
| 入站验签 | APIv3 加密体 + `Wechatpay-Signature` 头 | **小程序「消息推送」协议**：Token SHA1 验签（明文 / 安全模式两种） |
| 发货依据 | 支付结果回调 | **发货推送 `xpay_goods_deliver_notify`** |
| 查单兜底 | `/v3/pay/transactions/...` | `POST /xpay/query_order`，**`order.status` 是数字**，2 = 已支付待发货 |
| 退款 | `/v3/refund/domestic/refunds` | `POST /xpay/refund_order`，**errcode=0 只表示受理** |

**新增端点**：`GET/POST /system/msds/pay/deliver`（匿名）

- GET：MP 后台保存推送 URL 时的校验，验签通过**原样返回 `echostr`**；
- POST：收 `xpay_*` 推送，按 `Event` 分流 `xpay_goods_deliver_notify` / `xpay_refund_notify` /
  `xpay_subscribe_ios_refund_query_notify`；应答格式**跟随推送格式**（XML 推 XML，JSON 推 JSON）。

**新增类**：`MsdsWxVirtualPayClient`（access_token 缓存 + 双签名 + buildPayData + queryOrder + refundOrder）、
`MsdsWxPushVerifier`（消息推送入站验签 + AES-256-CBC 解密 + appid 校验）、
`MsdsWxPushPayload`（XML/JSON 统一摊平取值，XXE 安全）。

**新增字段**：`msds_subscription_plan.product_id`（套餐 ↔ 道具）、
`msds_payment_order.wx_order_id`（平台单号，唯一索引 `uk_msds_pay_wx_order`）/ `pay_scene` / `product_id` / `attach`。

**配置**：`sys_config` 内 `msds.pay.channel`（VIRTUAL / JSAPI）、`msds.pay.offerId`、`msds.pay.env`（0 现网 / 1 沙箱）；
**密钥**仍只走环境变量：`MSDS_PAY_APP_KEY`、`MSDS_PAY_SANDBOX_APP_KEY`、`MSDS_PAY_PUSH_TOKEN`、`MSDS_PAY_ENCODING_AES_KEY`。

**虚拟支付五个必须记住的坑**

1. **入站验签 ≠ 出站 pay_sig**。`pay_sig` 只用于本服务调 `/xpay/*`；微信推给你的是小程序「消息推送」协议：
   Token、timestamp、nonce 字典序拼接做 **SHA1**（**不是** HMAC），安全模式还要用 EncodingAESKey
   做 AES-256-CBC 解密，明文布局 `random(16B) + msg_len(4B 网络序) + msg + appid`。
   **Token / EncodingAESKey / AppKey 三者互不通用。**
2. **`query_order` 的 `order.status` 是数字**，不是字符串 `"paid"`。只认 **2 = 已支付待发货** 才补发货；
   3 = 发货中（勿重复）、4 = 已发货（幂等跳过）、6 = 已关闭。**不要把 5 与 8 当成同一种退款完成态。**
3. **退款受理 ≠ 退款完成**。`refund_order` 的 `errcode=0` 只表示任务启动；完成看
   `xpay_refund_notify` 的 **`RetCode == 0`** 且 `MchRefundId` 对上退款单。
   推送应答里的 `ErrCode` 只表示「已收下推送」。
4. **发货推送的字段口径**：`OutTradeNo` = 业务订单号（定位订单），
   `WeChatPayInfo.MchOrderNo` = 微信支付商户单号（落 `wx_order_id`），
   `GoodsInfo.ActualPrice` = 实付（分）。**退款推送里没有 `OutTradeNo`**，商户单号字段叫 **`MchOrderId`**。
5. **沙箱真机预览会被 `PAYMENT_ILLEGAL_IN_SANDBOX` 拦截**，真实联调必须现网 `env=0` + 现网 AppKey；
   道具发布后要等几分钟到半小时同步，否则报 `COIN_OR_PRODUCT_ID_CREATED_IN_RECENTLY`。

**虚拟支付实测结论（2026-11-23）**

- **用微信官方测试向量校验过签名算法**：Token `AAAAA` + timestamp `1714036504` + nonce `1514711492`
  → sha1(`15147114921714036504AAAAA`) = `f464b24fc39322e44b38aa78f5edd27bd1441696`，与官方文档一致；
  POST 向量 `899cf89e464efb63f54ddac96b0a0a235f53aa78` 同样吻合。
- `GET /system/msds/pay/deliver` 携带官方向量 → **原样返回 echostr `4375120948345356249`**；篡改签名 → **403 拒绝**。
- `POST /system/msds/pay/deliver` 携带官方向量（JSON `debug_demo`）→ **200 + `{"ErrCode":0,"ErrMsg":"success"}`**。
- **真实发货推送（XML `xpay_goods_deliver_notify`）** → 订单 SUCCESS、落 `transaction_id` 与 `wx_order_id`、
  会员 **+30 天**、流水 `PAY days=30 amount=29.90`。
- **重复投递同一条发货推送** → 仍返回 ErrCode 0，**到期时间不变、流水仍只有一条 PAY**（幂等成立）。
- **退款推送（`xpay_refund_notify`，RetCode=0）** → 订单 REFUNDED、退款单 SUCCESS 且落 `channel_refund_no`、
  会员到期时间回收、流水 `CANCEL days=-30 amount=-29.90`。
- 测试数据已全部清理（订单 / 退款 / 订阅 / 流水归零，套餐 `product_id` 置回 NULL）。

### Port Mappings
- Frontend (Nginx): `localhost:180` → container:80, `localhost:1443` → container:443
- Frontend (dev): `localhost:8000` → container:8000
- Backend: `localhost:18081` → container:8080
- MySQL: `localhost:3306`
- Redis: `localhost:1379` → container:6379

## RuoYi Framework Conventions

### Backend Development

RuoYi follows a strict layered architecture:

1. **Controller Layer** (`ruoyi-admin`)
   - Extends `BaseController` for pagination and standard responses
   - Uses `@PreAuthorize("@ss.hasPermi('module:entity:action')")` for permissions
   - Returns `AjaxResult` or `TableDataInfo` (RuoYi standard formats)
   - Methods: `list()`, `getInfo()`, `add()`, `edit()`, `remove()`

2. **Service Layer** (`ruoyi-system` or custom module)
   - Interface naming: `I{Entity}Service`
   - Implementation: `{Entity}ServiceImpl`
   - Methods: `select{Entity}List()`, `select{Entity}ById()`, `insert{Entity}()`, `update{Entity}()`, `delete{Entity}ByIds()`

3. **Mapper Layer** (`ruoyi-system/mapper`)
   - Extends `BaseMapper<T>` from MyBatis Plus
   - XML files for complex queries

4. **Entity Layer** (`ruoyi-system/domain`)
   - Extends `BaseEntity` for audit fields (createTime, updateTime, createBy, updateBy)
   - Uses `@Excel` annotation for export functionality

### Code Generation

Use RuoYi's built-in code generator at: `系统工具 → 代码生成`

1. Import database table
2. Configure: module name, business name, function name
3. Generate code (downloads zip)
4. Extract to project

### Permission System

Permission format: `{module}:{entity}:{action}`

Examples:
- `system:msds:list` - View MSDS list
- `system:msds:add` - Add MSDS
- `system:msds:edit` - Edit MSDS
- `system:msds:remove` - Delete MSDS

Configure permissions in: `系统管理 → 菜单管理`

### RuoYi Utilities

```java
// String utilities
StringUtils.isEmpty(str)
StringUtils.isNotEmpty(str)

// Date utilities
DateUtils.getNowDate()
DateUtils.parseDate(dateStr)

// Security utilities
SecurityUtils.getUsername()
SecurityUtils.getUserId()
SecurityUtils.getLoginUser()

// Dictionary utilities
DictUtils.getDictLabel(type, value)
```

### Database Conventions

- System tables: `sys_` prefix (DO NOT modify)
- Business tables: `msds_` prefix
- All tables inherit `BaseEntity` audit fields
- Primary keys: Auto-increment BIGINT named `{table_singular}_id`

## Frontend Development (React)

The React frontend uses Ant Design Pro + Umi framework:

### API Calling

```typescript
// api/system/msds.ts
import request from '@/utils/request';

export function listMsds(query: MsdsQuery) {
  return request({
    url: '/system/msds/list',
    method: 'get',
    params: query
  });
}

// RuoYi standard response: {code: 200, msg: 'success', rows: [], total: 100}
```

### Component Development

Use `ProTable` from `@ant-design/pro-table` for list pages.

### Build Commands

```bash
cd msdsPC/ruoyi-MsdsPc-react/react-ui
npm install              # Install dependencies
npm run dev             # Development server
npm run build:prod      # Production build
npm run lint            # Code linting
```

## Mobile Development (UniApp)

**IMPORTANT**: Mobile app is NOT developed in Docker containers.

### Development Flow

1. Use **HBuilderX** to open `wechatapps/RuoYi-Msds-App`
2. Write code in HBuilderX
3. Run to: `运行 → 运行到小程序模拟器 → 微信开发者工具`
4. Debug in **微信开发者工具** (WeChat DevTools)

### API Integration

The mobile app uses RuoYi-App's request module for backend communication:

```javascript
import request from '@/utils/request'

export function listMsds(params) {
  return request({
    url: '/system/msds/list',
    method: 'GET',
    params
  })
}
```

### Development Environment Config

后端地址配置在 `wechatapps/RuoYi-Msds-App/config.js` 的 `baseUrlList`，
`utils/request.js` 会**按顺序探测**，第一个能连通 `/captchaImage` 的地址会被记住
（缓存在 storage 的 `baseUrl` 键）：

```javascript
module.exports = {
  baseUrlList: [
    'http://192.168.1.215:18081',        // ① 手机真机（与电脑同一 Wi-Fi）
    'http://localhost:18081',            // ② PC 端开发者工具 / 模拟器
    'http://192.168.1.215:180/prod-api'  // ③ Nginx 统一入口备用
  ],
  baseUrl: ''   // 留空 = 走自动探测
}
```

### 手机端局域网真机调试（2026-11-22 实测）

- **端口来源**：`msdsdocker/docker-compose.yml` 里 `msdsbackend` 的 `ports: "18081:8080"`，
  绑定 `0.0.0.0`，所以手机可直接访问宿主机 18081。
- **防火墙**：Windows 三个 profile 实测均为 `Enabled=False`，**无需**额外放行规则。
- **合法域名**：`manifest.json` 的 `mp-weixin.setting.urlCheck = false` →
  开发者工具勾选「不校验合法域名…」后，明文 HTTP 的局域网地址可真机调试。
- **一键体检**：`powershell -ExecutionPolicy Bypass -File .\msdsdocker\lan-mobile-access.ps1`
  （加 `-OpenFirewall` 且以管理员运行可放行端口；加 `-Ip` 可覆盖自动识别的 IP）。
- **换 IP / 换 Wi-Fi 后**：小程序「我的 → 设置 → 网络 → 自动探测最佳地址」清缓存，
  否则仍连上次记住的地址。
- 完整步骤见 `wechatapps/RuoYi-Msds-App/msds小程序端运行环境.md` 第 13 节。

## CI/CD Pipeline

The project uses GitHub Actions for automated deployment (`.github/workflows/deploy.yml`):

### Trigger Branches
- `main` → Production deployment (https://flymsds.cn)
- `develop` → Staging deployment

### Pipeline Steps

1. **Build Frontend**: `npm ci`, `npm run build:prod`
2. **Build Backend**: `mvn clean package`
3. **Build Docker Images**: Multi-stage builds
4. **Export Images**: `.tar` files for server deployment
5. **Deploy to Server**: SSH upload and restart services

### Required GitHub Secrets

- `SSH_HOST` - Server IP address
- `SSH_USER` - SSH username
- `SSH_PRIVATE_KEY` - SSH private key

## MSDS Business Specifics

### Key Features

1. **File Upload/Processing**
   - Supports: PDF, Word (DOC/DOCX), Excel, TXT
   - Uses Apache POI for Office documents
   - Uses Apache PDFBox for PDF parsing
   - Extracts chemical names, CAS numbers, aliases

2. **Core Tables**
   - `msds_main` - Main MSDS records
   - `msds_component` - Chemical components
   - `msds_hazard` - Hazard information
   - `msds_first_aid` - First aid measures
   - `msds_fire_fighting` - Firefighting measures
   - Additional specialized tables for handling, storage, disposal, etc.

3. **Data Import**
   - Batch import from files
   - Progress tracking via `msds_import_progress`
   - Audit logging via `msds_audit_log`

## Development Best Practices

1. **Reuse RuoYi Components**
   - Don't reinvent user management, permissions, logging
   - Use BaseController, BaseEntity, standard utilities

2. **Follow Naming Conventions**
   - Database: `snake_case` with prefixes
   - Java: `PascalCase` for classes, `camelCase` for methods
   - API: RESTful paths (`/system/msds/list`)

3. **Container Development**
   - All Java/Node.js execution in Docker
   - Use volume mounts for code (Windows → WSL2)
   - Use named volumes for dependencies (node_modules, .m2)

4. **Error Handling**
   - Use `ServiceException` for business errors
   - Use `@Transactional` for data consistency
   - Log errors with SLF4J

## RuoYi Official Resources

- Documentation: https://doc.ruoyi.vip/
- Repository: https://gitee.com/y_project/RuoYi-Vue
- Demo: http://vue.ruoyi.vip/

**When in doubt, consult RuoYi documentation first!**
