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


### 危化品标签打印模块 · GB 15258-2009（2026-11-26 新增）

PRD：`aboutproject/PRD/PRD_危化品标签打印模块.md`
补丁：`aboutproject/msdsdatabases/msds_ext_label_patch.sql`（幂等；5 张表 + 5 个模板 + 223 条附录A/B 短语 + 菜单 2300-2308 + 2 个参数）

**这个模块的真正难点不是 UI，是库里没有法规要素。**
实测（2026-11-26，线上 `msds_dev` 2845 篇）：

| 缺口 | 实测 |
|---|---|
| `msds_hazard.hazard_description`（危险性说明/H） | **0 条有值** |
| `msds_hazard.prevention_measures`（防范措施/P） | **0 条有值** |
| `msds_hazard.warning_word`（警示词） | **0 条有值** |
| `msds_ghs_hazard`（象形图关联） | **0 行**（`ghs_hazard_class` 仅 12 条） |

→ 「法规要求的不允许设计」在现有数据下锁的是空气，必须先建「法规要素层」。

**架构：法规装配在后端，版式渲染在前端。**

- `MsdsLabelRuleEngine`（纯函数、不连库）：危险性类别串 → 警示词 / 象形图 / H / P
- `MsdsLabelServiceImpl#buildLabel`：装配 `LabelDTO`（锁定区 + 可编辑区 schema + 合规校验）
- 前端 `pages/Msds/Label/`：画布只渲染，可编辑区仅批号 / 生产日期 / 班次 / 容器编号 / 附加说明 / 二维码开关
- 打印走**浏览器打印**（所见即所得 + 标签机自定义纸张），后端只负责装配、配额与打印留痕

**严格双区锁定是真在后端做的**（不是前端置灰）：
`MsdsLabelServiceImpl#validateEditableKeys` 按白名单校验 `editable_json`，
出现 `signalWord` 之类字段直接拒绝。实测返回：
`字段 [signalWord] 属于受法规约束的内容，不允许修改`。

**规则引擎要点**

- `hazard_category` 实测有 **234 种取值**，且有 **223 条「侵入途径：」污染值** + 110 条「无资料」
  → 必须先规范化（去空白/全角）+ 按 `;；,、` 拆多类别 + 过滤噪音值
- 警示词按 GB 15258-2009 表1：**第3.1类低闪点→危险、第3.2类中闪点→警告**；
  第3类无级别时用 `msds_physical_chemical.flash_point` 精修（<23 危险 / 23–60 警告 / >60 无警示词）
- 毒害品用 `msds_chemical_category_tag`（TOXIC = 剧毒名录命中）+ `msds_toxicological.ld50_oral` 精修
  （≤5mg/kg 剧毒 → 危险）
- 象形图三条硬规则：最多 2 个；骷髅(GHS06) 与感叹号(GHS07) 互斥；腐蚀(GHS05) 不与刺激感叹号共存；物理危险优先
- 置信度 high/mid/low；人工确认后 `confirmed=1`，规则引擎不再覆盖
- H/P 语句以 **JSON 存储**——附录A 标准短语本身含顿号，用 `、` 分隔会被误切
- 规则引擎返回的元素**不自带 msdsId**，必须由 Service 侧 `setMsdsId`
- **附录 B 同段措辞去冗余（规则版本 v3）**：附录B 同一措施有多种措辞（「远离热源、火种，避免撞击、摩擦」vs「…严禁撞击、摩擦」、
  「误食，饮温水，催吐，就医」vs「…洗胃，就医」、「贮于低温通风处…」vs「贮于低温干燥处…」），同时印上属重复陈述 →
  同一段内按**主题词（首逗号前）+ 落脚点（末逗号后）双键**去重，任一键重复即只留最先命中的一条
- **易燃液体一律按实测闪点分级（规则 v4）**：GB 15258-2009 表1 的第3类分级依据是**闪点**不是类别名。
  源数据里「类别标签」与「实测闪点」经常矛盾（实测 224 条标成高闪点却实测 23~60℃、137 条标成中闪点却实测 <23℃），
  且**实测从不比类别宽松**（反向 0 条）→ 以实测闪点为准：<23 危险 / 23~60 警告 / >60 无；H 语句同步 H225/H226/H224。
  冲突项降为 `mid` 置信度进人工复核队列。
- **类别噪音词不能用「包含」判定（规则 v5 修 bug）**：旧噪音词表含 `-` `/` `无`，
  导致合法写法「第6.1类 毒害品（急性毒性-口服，类别2）」被整条误杀（实测 82 条）。
  现在拆成「精确匹配集」+「污染片段集」，`-` `/` 只在整条等于时才算噪音。
- **类别词表要覆盖库里的真实写法（规则 v6）**：补了「腐蚀性物品/第8类腐蚀性品」「爆炸物」「自反应物质」
  「剧毒化学品」以及 GB 30000-2013 的「急性毒性/皮肤腐蚀/眼损伤」类别号表述。
- **规则升版自动重算**：`selectElement` 比对落库 `rule_version` 与当前 `RULE_VERSION`，**未人工确认**的要素自动重新推导；
  `confirmed=1` 的不覆盖（需显式重置确认）→ 改规则后不用手工洗数据
- **多源危险性判定（规则 v7/v8，2026-11-27）**：`msds_hazard.hazard_category` 实测 **235 条被写成「侵入途径：…」**
  （导出时把字段标签连同值写进了危险性类别列）+ 110 条「无资料」= **346 条类别不可用** → 规则引擎无从匹配 → 无象形图 → 4.2.1.5 阻断。
  但真实危险性信息就在**同一条记录的其他列**里：`msds_toxicological.acute_toxicity`（装的是 LD50/LC50 原文，111 条）、
  `ld50_oral`（36 条）、`msds_physical_chemical.flash_point`（106 条）、`health_hazards`（191 条）、
  `fire_explosion_hazards`（147 条）、`environmental_hazards`（124 条）。
  v7 起按 GB 30000-2013 的**法定判定阈值**反推类别名，**回喂同一套 `CLASS_RULES`**（不另写映射）：
  经口 LD50 ≤5/≤50/≤300/≤2000 mg/kg → 急性毒性类别1/2/3/4；吸入 LC50 ≤0.5/≤1/≤5/≤25 mg/L；
  闪点 <23 / ≤60 / ≤93℃ → 易燃液体类别1/2/4（**上限 93℃，超过不属易燃液体**）。
  定量判定置信度 `mid`、文本线索置信度 `low`，**一律进人工复核队列**，不自动置 high。
  全量重推后：缺象形图 398→175、缺 H 语句 205→87；v6 已有象形图的 2447 条**零丢失**、警示词零降级。
- **GHS08 / GHS09 原本就没进规则表（v7 补齐）**：`CLASS_RULES` 缺 GHS08（致癌/生殖毒性/靶器官毒性）与 GHS09（水生急性毒性），
  且原「环境危害非空就补 GHS09」的代码**只加了 sceneTags 没把 GHS09 放进 pictogramSet**，象形图永远出不来 → v7 修正。
  ⚠ 规则表顺序陷阱：`matchRule` 是**顺序包含匹配**，token「水生急性毒性,类别1」会先命中「急性毒性,类别1」被误判为毒害品
  → 水生规则必须排在急性毒性规则**之前**。
- **急性水生毒性类别1 的警示词是「危险」**（GB 15258-2009 表1），v7 补 GHS09 时只加象形图不动警示词 → v8 修正（307 条升 danger）。

**踩过的坑**

1. `msds_label_element` 早期版本漏了 `create_by`/`update_by`（domain 继承 BaseEntity，Mapper 要查这两列）→ 补丁里补了幂等 ALTER 块
2. `msds_label_design.is_default` 是 NOT NULL，insert 时不显式给值会报 `Column 'is_default' cannot be null` → Service 里兜底设 0
3. `msds_main` 的 domain 里有 `getMolecularFormula / getUnNumber / getDangerousGoodsNumber`，但**线上表没有这些列**
   （Mapper 只 select 了 `hazard_category` 子查询）→ 分子式要取 `msds_physical_chemical`（2741/2821 有值）
4. 前端 `<style>{'...',}</style>` 多写一个逗号 → esbuild 报 `Unexpected "}"`（JSX 表达式容器里不能有逗号）
5. JS 模板字符串里写 Java 正则：`\\s` 在 JS 里会变成 `\s`，落到 Java 就是非法转义 → 写 Java 正则必须写 `\\\\s`
6. 现有 MSDS 导出 PDF 中文渲染是坏的（`MsdsExportServiceImpl.java:283` 用 `StandardFonts.HELVETICA`，注释却写着「中文字体：使用标准字体」）
   → 标签 PDF 走 P2 单独实现，**别复用那条路径**
7. 三栏工作台的 flex 塌陷：长化学品名把左栏从 300px 撑到 687px —— flex item 默认 `min-width:auto`，
   左栏/右栏都要显式 `min-width:0`（中间栏 `overflow:hidden`），列表项本身也要 `min-width:0`
8. **`docker cp` 改前端源码后 dev server 不一定热更新**：`docker cp` 是整文件替换（inode 变了），
   webpack watch 可能收不到 inotify 事件 → 页面仍是旧代码。**改完前端文件必须 `docker restart msdsfrontend`**，
   否则会以为改了没用（本次 UN 编号前缀重复改了 3 次才发现是没重启）
9. 化学品列表被长 Tag 撑出横向滚动条：`msds_hazard.hazard_category` **最长 111 字符**，
   而 antd `Tag` 默认 `white-space:nowrap` → Tag 必须 `max-width` + `text-overflow:ellipsis`；
   后端另加 `normalizeHazardCategory` 归一化**展示值**（「第6.1类毒害品」→「第6.1类 毒害品」，
   「侵入途径：」污染值与「无资料」→ null）。**规则引擎仍用原始值**，两者不要混用
10. **用 JS 模板字符串写 Java 源码时 `\n` 会被吃掉**：`sb.append('\n')` 里的 `\n` 被 JS 解释成**真实换行**，
   Java 编译报 `illegal line end in character literal`（MsdsLabelRuleEngine.java:1204）。
   写 Java 字符字面量要用 `'\\n'`（JS 侧），或干脆用 `append("\n")` 字符串
11. **规则引擎的「文本线索」比「定量阈值」危险得多**：v7 首轮 243 条新增象形图里，34 条把
   「能形成爆炸性混合物」判成了爆炸物（GHS01）、53 条把闪点 190℃ 的物质判成易燃液体（GHS02）→
   **文本关键词必须收紧（否定词、法定上限、类别上限）**，且一律给 low 置信度进人工队列
12. **批量推导路径会漏取源字段**（v7 修）：`deriveElementWith`（批量）原先没取 `msds_hazard.fire_explosion_hazards`，
   而 `deriveElement`（单条）取了 → 批量结果与单条推导不一致。**两条推导路径的取数字段必须逐项对齐**
13. **改完规则必须全量重推 + 与上一版对账**：只看重推数量看不出回归。正确做法是
   先 `mysqldump msds_label_element` 存基线（`backup_msds_label_element_v6_20261127.sql`），
   重推后 join 比对「象形图丢失数 / 警示词降级数 / 分类分布」——本轮靠它抓出上面三处误判

**象形图**：9 个自绘 SVG 在 `react-ui/public/ghs/GHS01..09.svg`（白底、黑符号、红菱形边框）。
小程序不支持内联 SVG → 需准备 PNG 副本（P3）。

**P1（2026-11-26 已落地）**：补录工作台 + 游标式批量推导 + 三个管理页面。

- 批量推导**必须游标式**：`POST /elements/batch-infer?limit=300&afterId=x` 返回 `lastId/done`，
  前端循环到 `done=true`。一次跑完 2845 条会撞代理超时（每条 8 次查表）。
  跳过「已是当前 rule_version」的要素（`upToDate`），规则升版后自动失效重算。
- 待确认队列 LEFT JOIN `msds_main` 带出化学品名/CAS，危险性类别取 `msds_hazard.hazard_category`。
- 补录工作台的法规要素编辑：H 语句是 JSON 数组、P 语句是 JSON 对象（四段），前端按行编辑后回写 JSON。
- 菜单 2301/2302/2303（模板/补录/记录）P1 阶段挂在 2000 下；**已于 2026-11-26 重组为一级目录「危化品标签」**，
  详见下方《菜单重组为一级目录 + 3000 端口修复》。

**当前状态（2026-11-26）**：P0 已上线并实测通过 —— 5 张表 + 223 条短语 + 5 个模板 + 菜单 2300 已落库，
后端 13 个接口与前端工作台均已联调，浏览器端到端验证通过（象形图加载、锁定区只读、`@page` 动态注入、
合规阻断时打印按钮禁用）。

**当前待办**

- 二维码：项目无二维码库，`msds.label.qr.base` 未配置时标签上只显示固定提示文案（4.2.7 已满足）；P2 需自实现 QR 编码
- 打印配额：`msds.label.free.quota` 默认 0 → 未开通会员时打印被拦截（实测返回「免费打印额度为 0，开通会员后即可打印危化品标签」）
- 法规要素补录工作台（P1）：2845 条批量推导 + 低置信度待确认队列（已上线，菜单 2301–2303 已启用并重组到一级目录下）
- P0 已知数据缺口（需补录，否则合规校验长期阻断）：供应商四字段 2801/2845 为「无资料」、UN 号 703 条、
  处置措施 443 条、废弃处置 581 条、`hazard_description`/`prevention_measures`/`warning_word` 近乎全空

**构建**：后端 jar 用「tar 进容器本地盘 → 容器内 mvn → 拷回 /app」绕开 Windows 挂载盘 40 分钟；
前端 `docker exec msdsfrontend bash -lc 'cd /app && npm run build'`。

### 菜单重组为一级目录「危化品标签」+ 3000 端口修复（2026-11-26）

**菜单重组**：标签功能从「MSDS管理」下的 4 个平级叶子，升级为**一级目录**：

```
危化品标签 (2300, M, parent=0, path=label)
├─ 标签打印工作台 (2309, C, path=workbench)   ← 原 2300 的页面，操作按钮 2304~2308 归位到它
├─ 标签模板       (2301, C, path=template)
├─ 法规要素补录   (2302, C, path=element)
└─ 打印记录       (2303, C, path=log)
```

补丁 `aboutproject/msdsdatabases/msds_ext_label_menu_patch.sql`（幂等，已执行）。
改 `sys_menu` 后 **必须同步改 `react-ui/config/routes.ts`**，否则子菜单点击 404。

**RuoYi 菜单铁律（本项目反复踩）**

- 「有子菜单的节点会被当目录渲染」→ 叶子菜单一旦挂上子菜单，其原有页面路由立刻 404。
  正确做法：**把叶子升级成目录（M），再新建一个 C 子菜单承载原页面**（2300 → 2309）。
- **侧边栏菜单树来自后端 `GET /getRouters`**（`src/app.tsx` 的 `menu.request`），
  不来自 `config/routes.ts`；但**页面能否打开取决于静态路由是否同路径**。
- 路径拼接口径（实测）：
  - 顶级目录 `is_frame=1` + `menu_type='M'` + `parent_id=0` → 后端下发 `path="/label"`（带前导斜杠）
  - 子菜单 `path` 为相对值 → 前端 `patchRouteItems`（`src/services/session.ts`）拼成 `/label/<子路径>`
  - 侧边栏链接由 `@umijs/route-utils` 的 `mergePath(path, parentPath)` 拼成同一路径
  - → `config/routes.ts` 必须把 4 条 `/label/*` **全注册**，少一条该子菜单点击即 404
- 本项目 `UserConstants.NO_FRAME = "1"`（**与官方 RuoYi 的 "0" 相反**）：
  `is_frame=1` 才是「非外链」，顶级目录才会带 `/` 前缀。

**3000 端口「登录不上去」的根因**

访问 `http://localhost:3000` 报 `ERR_EMPTY_RESPONSE` —— **不是登录失败，是根本没连上服务**：
运行中的 `msdsfrontend` 容器端口绑定是旧版残留（`宿主3000→容器3000`、`容器8000→宿主3000`），
而 dev server 只监听**容器 8000** → 宿主 3000 被转发到没人监听的端口 → 空响应。

`docker-compose.yml` 里写的是 `3000:8000`（正确），但容器是旧版本创建的，
`docker compose up -d` 因 config-hash 未判定为变更而**不会重建** → 必须显式：

```bash
docker compose -f msdsdocker/docker-compose.yml up -d --no-deps --force-recreate msdsfrontend
```

重建后 `docker ps` 应显示 `0.0.0.0:3000->8000/tcp` 与 `0.0.0.0:8000->8000/tcp`，
两个入口都返回 200。重建会重跑 `max dev`，首次编译约 60 秒。

**顺带口径**：dev server 的代理只转发 `/api/**` 与 `/captchaImage`，
所以经前端登录是 `POST /api/login`（直连后端 `localhost:18081` 才是 `POST /login`）。

### 危化品标签 · 法规逐条核实与法规原图象形图（2026-11-27）

> 用户明确要求：**标签上的图形必须优先引用法规原图，禁止自绘替代**；先核实法规出处再完善功能。

#### 一、象形图必须是法规原图（硬红线）

- GB 15258-2009 §4.2.1.5 所称「标志」＝ **GB 30000 系列（即 GB 13690）规定的 9 个危险象形图**，
  最多选用二个、居标签右边；GB 15258 §5.2 规定标志颜色按 GB 13690 执行（**黑符号 + 白底 + 红菱形边框**）。
- 原始图形由**联合国 UNECE** 以 EPS 发布（`https://www.unece.org/trans/danger/publi/ghs/pictograms.html⟧），
  属公有领域。本项目用其矢量转版（Wikimedia Commons 载体，文件页 Credit 标注 “EPS file … from UNECE web site”）。
- 落盘：`react-ui/public/ghs/GHS01..09.svg⟧，**同目录 `README.md⟧ 逐个登记出处与授权**（改图前先看它）。
- ⚠ UNECE 官网有 Cloudflare 验证（web_fetch 只能拿到「正在进行安全验证」页），
  Commons 的 `File:GHS01.svg⟧ **不存在**，正确文件名是 `GHS-pictogram-explos.svg⟧ 等 11 个
  （其中 `silhouette⟧ = 旧版慢性毒性、`unknown⟧ = 灰色问号，均**不是**现行 9 个法定象形图）。

#### 二、警示词是三词体系（不是 danger / warning / none）

GB 15258-2009 §4.2.2 原文：用「**危险**」「**警告**」「**注意**」三个词；存在两种及以上危险性时用**危险性最大的**。
代码取值因此为 `danger⟧ / `warning⟧ / `notice⟧ / `none⟧（none = 不构成危险类别，标签上不出现警示词）。

表 1 原文照录：

| 警示词 | 危险性类别 |
|---|---|
| 危险 | 爆炸品、易燃气体、有毒气体、低闪点液体、一级自燃物品、一级遇湿易燃物品、一级氧化剂、有机过氧化物、剧毒品、一级酸性腐蚀品 |
| 警告 | 不燃气体、中闪点液体、一级易燃固体、二级自燃物品、二级遇湿易燃物品、二级氧化剂、有毒品、二级酸性腐蚀品、一级碱性腐蚀品 |
| 注意 | 高闪点液体、二级易燃固体、有害品、二级碱性腐蚀品、其它腐蚀品 |

#### 三、两套信号词体系冲突时的口径（勿再自行拍脑袋）

| 体系 | 来源 | 取值 |
|---|---|---|
| 国标标签口径 | GB 15258-2009 §4.2.2 + 表 1（GB 12268 类别，**库内 hazard_category 主流写法**） | 危险 / 警告 / 注意 |
| GHS 分类口径 | GB 30000.X-2013 各部分 §6.3 | 危险 / 警告 / 无 |

口径三条：
1. 每条危险性类别各自定级 → 命中类别之间**取危险性最大者**（GB 15258 §4.2.2）。
2. **同一物理量**（急性毒性）的两套法定分档**取严**：GB 30000.18 §6.3（类别 1/2/3 → 危险，4/5 → 警告）
   × GB 15258 §3.1~3.3（剧毒 → 危险 / 有毒 → 警告 / 有害 → 注意）。
3. **环境危害不贡献信号词**：GB 30000.28《对水生环境的危害》不设信号词，GB 15258 表 1 也无水生毒性行
   → 水生毒性只贡献象形图 GHS09，**不得**改变警示词。（v8 曾误把急性水生毒性类别 1 升为「危险」，v9 已撤销。）

#### 四、两条必须成立的不变量（回归时必查）

1. **有象形图 ⇒ 必有信号词**；唯一例外是纯环境危害（仅 GHS09）。v9 加了配套性保护，违例 80 → 0。
2. **闪点 > 93℃ ⇒ 不构成易燃液体类别**（GB 30000.7 类别 4 无象形图无信号词）→ 撤掉 GHS02。

#### 五、本轮新增的坑

- **改了引擎逻辑但没 bump `RULE_VERSION⟧ ⇒ 不会重推**。
  `batch-infer⟧ 按落库 `rule_version == RULE_VERSION⟧ 判 `upToDate⟧。
  正确做法：要么升 `RULE_VERSION⟧，要么先 `UPDATE msds_label_element SET rule_version='<旧值>'⟧ 强制失效。
  > 本轮踩过：v9 二次改动后 inferred=0 / upToDate=300，手动 reset 后才真正重推。
- **`mysqldump⟧ 必须在容器内重定向后再 `docker cp⟧**：
  `docker exec … mysqldump > 本地文件⟧ 会经 PowerShell 重新编码，产出 **UTF-16 + NUL 字节**，
  回灌时报 `ERROR 1064 … ASCII '\0' appeared in the statement⟧。
  正确：`docker exec msdsmysql sh -c 'mysqldump … > /tmp/x.sql'⟧ → `docker cp msdsmysql:/tmp/x.sql 本地⟧。
- **`batch-infer⟧ 的字段在 `data⟧ 下**：`{msg,code,data:{total,inferred,upToDate,lastId,done}}⟧，
  直接取 `$r.total⟧ 会全空并导致游标不推进（只处理前 300 条反复重跑）。
- **登录验证码**：`redis-cli GET captcha_codes:<uuid>⟧ 返回**带引号**的字符串，
  用 `($raw -replace '[^0-9]','')⟧ 取数字；否则报「验证码错误」。
- **MySQL 一律走 SQL 文件 + `docker cp⟧**：`docker exec … mysql -e "…"⟧ 里的引号会被 PowerShell/sh 两层转义吃掉。

#### 六、核对过的法规事实（避免重复查）

- GB 30000 共 30 部分：**18 = 急性毒性**、28 = 对水生环境的危害、7 = 易燃液体、8 = 易燃固体、
  17 = 金属腐蚀物、2 = 爆炸物、3 = 易燃气体、5 = 氧化性气体、6 = 加压气体、13 = 遇水反应、
  16 = 有机过氧化物、23 = 致癌性、24 = 生殖毒性。（GB 30000.18-2013 官方 PDF 前言原文可查）
- GB 30000.18-2013 急性毒性表 1（经口 mg/kg）：5 / 50 / 300 / 2000；
  吸入（蒸气 mg/L，**4h 基准**）：0.5 / 2.0 / 10 / 20（**旧实现用的 0.5/1/5/25 与任何法定阈值都不对应，已修**）。
- GB 15258-2009 §3.1~3.3 剧毒/有毒/有害品用的是 **1h** 基准（≤0.5 / 0.5~2 / 2~10 mg/L）。
- GB 15258-2009 §5.3 印刷：边缘加边框、**边框外留 ≥3mm 空白**；边框宽度 ≥1mm。
- 标签最低尺寸（GB 15258 表 2）：≤0.1L 用简化标签 / >0.1~3 → 50×75 / >3~50 → 75×100 /
  >50~500 → 100×150 / >500~1000 → 150×200 / >1000 → 200×300。

### 危化品标签 · P1+-b 企业档案 + P2 PDF 归档（2026-11-28）

**P1+-b 企业档案（解除 §4.2.8 / §4.2.9 打印阻断）**

- 新表 `msds_label_supplier`（单位名称唯一 + 简称 + 地址/邮编/电话/应急咨询电话 + `is_default` 兜底 + `is_active`），菜单 2310「企业档案」（路由 `/label/supplier`）。
- 回填算法 `MsdsLabelSupplierServiceImpl#backfillToMsds`：游标扫全表 → 精确名 → 简称包含 → 默认档案兜底。
- **只填占位值**（无资料/未登记/不详/暂无/待补充/未知/n-a/na/null/无/--/-），已有真实值一律不覆盖；**不在标签上编造未登记的企业信息**。
- §4.2.8 四项（名称/地址/邮编/电话）+ §4.2.9 一项（应急咨询电话）全部是打印阻断项；未匹配到档案的化学品继续阻断（正确行为，须人工补录）。

**P2 PDF 归档 / 批量拼版 / 自实现二维码**

- `MsdsLabelPdfServiceImpl`（PDFBox 2.0.29，ruoyi-system 已声明依赖）：页 = 标签尺寸，边框外 ≥3mm、边框 1mm，象形图 ≥15mm 居右，警示词三色（危险 #c00000 / 警告 #e36c0a / 注意 #1b4f8c），正文 7.1→5.0pt 自适应降级。
- **容器无任何 CJK 字体**（只有 DejaVu）→ 必须自带字体：内嵌 **Noto Sans SC 可变字体**（OFL 1.1，`ruoyi-system/src/main/resources/fonts/NotoSansSC-VF.ttf`，17MB），PDFBox 运行时子集内嵌；不依赖系统字体。**注意**：`@expo-google-fonts` 的 `NotoSansSC_400Regular.ttf` 虽是 `.ttf` 后缀但实为 **OpenType CFF**（无 loca 表），PDFBox 报 "`loca table is mandatory; this an OpenType CFF font`"；**只有 glyf 结构的真 TrueType 可用**。没有 Bold 静态 TTF → 用**描边伪粗**：`setRenderingMode(RenderingMode.FILL_STROKE)` + `setLineWidth(size*0.035)`。
- **PDFBox 不能渲染 SVG** → 象形图改用 Commons 渲染的 UNECE 官方 SVG 位图（`resources/ghs/GHSxx.png`，1280px），仍是法规原图，不是自绘。
- **二维码自实现** `QrCodeEncoder`（ISO/IEC 18004，零第三方依赖）：字节模式 + UTF-8 ECI、版本 1~40 自动选择、GF(256) Reed-Solomon、8 掩码择优、格式/版本 BCH；PDF 内以矢量方块绘制。
- 归档表 `msds_label_pdf_archive`（文件落 `ruoyi.profile/msds/label/pdf/{yyyyMM}/`，带 SHA-256），菜单 2315「标签PDF归档」（路由 `/label/pdf`）。
- 拼版两种模式：`a4`（A4 自动行列排布）、`roll`（卷标连续纸，页宽 = 标签宽）。
- PDF 接口与前端打印按钮**同样受合规阻断**，仅显式 `warnConfirmed=true` 才允许带警示输出。

**本轮踩坑（别再踩）**

1. **PDFBox 2.x 与 3.x API 不同**：`setColor` 已删 → 用 `setNonStrokingColor` / `setStrokingColor`；`PDImageXObject.createFromByteArray` 只有 `(doc, byte[], name)` 三参版（没有 InputStream 版）；`PDPageContentStream` 的 addRect/fill/stroke/setFont 与 `PDFont.getStringWidth` **都抛 IOException**，必须 `throws IOException` 或 try-catch。
2. **前端源文件整文件覆盖会截断**：只写「尾部片段」再 write 回去会把文件前半截丢掉；且 CRLF 会被写成 LF。改前端 TS 用 Python 以 `newline=''` 读写，或用 `tools.edit` 精确替换。
3. **RS 分块表不要手打**：ISO 18004 表 13-22 的「每块总码字数/数据码字数」用 `qrcode.base.rs_blocks` 生成后注入 Java 常量，避免手抄错。
4. **二维码交叉校验别拿矩阵逐位比对**：segno 会做模式优化（numeric/alphanumeric）与 padding 差异，比对必然不等。正确做法是**独立解码器解回来**：`pip install zxing-cpp`，矩阵渲染成 PNG 后解码比对原文（本轮 9/9 通过，含中文 UTF-8、v26 两组分块、v7+ 版本信息、8 种掩码）。
5. **Windows 容器无外网**：容器内 `curl github.com` 超时；但宿主机可通 `upload.wikimedia.org` / `cdn.jsdelivr.net` / `pypi.org` → 资源在**宿主机**下载后 `docker cp` 进容器。

### 危化品标签 · 移动端「查看标签」只读闭环（2026-11-28 新增）

**定位**：手机端是标签的**查看与核验端**，PC 端是打印工作台（编辑 / 打印 / PDF / 归档）。
移动端**只读**、**不打印**、**不落库**、**不改法规要素** —— 全部走后端同一套装配服务，保证「手机看到的 = PC 打印的」。

**后端：新增移动端公开只读接口**

- `MsdsLabelPublicController`（`ruoyi-admin`），类上 `@Anonymous`，**方法上不加任何 `@PreAuthorize`**：
  - `GET /system/msds/label/public/preview/{msdsId}` → LabelDTO（锁定区 + 合规校验）
  - `GET /system/msds/label/public/qr/{msdsId}.png` → MSDS 二维码 PNG（`BufferedImage` + `ImageIO`，容器内 `java.desktop` 可用）
- **为什么必须另开接口**：PC 端 `/system/msds/label/**` 全部带 `@PreAuthorize('system:msds:label:*')`，
  小程序注册用户**没有 BS 菜单权限**，直接调会 403。
- **匿名接口必须不落库**：`buildLabel` 内部 `resolveElement` 在要素缺失或规则版本过期时会
  `upsertMsdsLabelElement` 落库。移动端接口走新增的 `buildLabelReadOnly`（`resolveElement(msdsId, persist=false)`），
  **只推导不 upsert**。实测请求前后 `msds_label_element` 行数与 `update_time` 均不变。
- 二维码 PNG 内容与 PDF 中一致：`sys_config.msds.label.qr.base` + msdsId。

**小程序：官方象形图必须是 PNG**

- 小程序**不支持内联 SVG** → 象形图用静态 PNG：`wechatapps/RuoYi-Msds-App/static/images/ghs/GHS01..09.png`。
- 来源与 PC 端**完全同源**：`ruoyi-system/src/main/resources/ghs/GHSxx.png`（Commons 渲染的 UNECE 官方位图），
  用 Pillow LANCZOS 缩放到 256×256（**重采样不是重绘**），9 张合计 **75.8 KB**（原 464 KB）。
- **禁止自绘**：不得用 CSS 画菱形、不得用 uni-icons 代替法定象形图。
- 详情页现有的 `ghsIcons` computed（用 uni-icons 猜 GHS01/02/05/06/08/09）**不是法定象形图**，
  标签页**只认后端返回的 `pictograms[]`**（规则引擎 v9 产出，含配套性保护）。

**小程序：页面与入口**

- 新页 `pages/label/preview`：只读渲染 GB 15258 标签（法规区保持黑白红框，**不套 L2 主题色**）+
  合规提示条（`compliance.pass` 为假时逐条列出 `missing[]`/`warnings[]` 并标注「不可打印」）。
- 入口：详情页快捷操作区「标签」→ `/pages/label/preview?id=<msdsId>`；工作台常用服务「标签预览」→ 无 id 时页内选化学品。
- 法规区缺项文案用「本档未登记」（后端 `clean()` 已把「无资料/未登记/-」等占位值转 `null`，**不得编造**）。

**两个必须记住的坑**

1. **`config.baseUrl` 初始为空**：`utils/request.js` 的 `ensureBaseUrl()` 探测后回填 →
   二维码 URL 必须在**接口返回之后**再拼，不能假设它一开始就有值。
2. **`loadLabel` 不返回 Promise**（链式调用未 `return`）→ 写异步测试时不能用 `await vm.loadLabel()`，
   要轮询 `vm.label !== null && vm.loading === false`。

**验证方式（无 HBuilderX 时）**

- 小程序是 HBuilderX 工程（`package.json` 无 CLI 构建脚本），**本地无法编译运行**。
- 可行组合：① Node 抽出 `<script>` 块 + 桩 `uni`/`config`，用**真实接口数据**回放 computed 与方法；
  ② 按页面结构出 HTML 视觉稿，用内置浏览器渲染截图核对版式。
- 已实测：公开接口与 PC 权限接口的 `pictograms` / `hazardStatements` / `signalWord` / `compliance.pass`
  四个字段在 3 条样本上完全一致；二维码 PNG 用 zxing-cpp 独立解码得到预期 URL。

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

### 危化品标签 · 上游脱敏占位值识别（2026-12-01）

**背景**：上游数据集自带 37 条脱敏企业信息（`高纯化工有限公司` / `高纯省高纯市高纯区高纯路123号` /
`+86-123-45678910` / `025-88888888`），与原始 dump 逐行核验 **37/37 一致**，**不是本系统写脏的**。
但它们是虚构值，印到实物标签等于印假地址 + 假应急电话。

**v1.8 口径**：新增 `ruoyi-common/src/main/java/com/ruoyi/common/utils/MsdsPlaceholderUtil.java`，
在**企业档案五项**取值链路上识别脱敏占位值，命中即按未登记处理 → 落 `pending` → 印灰色「（待补录）」，
**既不阻断打印、也不印假值**。

| 识别方式 | 规则 |
|---|---|
| 精确清单 | 已逐行核验的上游脱敏值（名称 / 地址 / 电话 / 邮箱） |
| 同形地址 | 同一行政区划词连续重复（`高纯省高纯市高纯区`） |
| 同形号码 | 连续 ≥8 位数字全相同 / 严格递增 / 严格递减（`025-88888888`、`021-12345678`、`021-87654321`） |

- **只作用于企业档案五项**；化学品名称、危险性说明等仍只按通用占位值（「无资料」等）判定，避免误伤。
- `MsdsLabelServiceImpl.clean()` 已改为委托 `scrubGeneric()`，通用占位值清单收敛到单一出处。
- **回填侧同步收紧**：`MsdsLabelSupplierServiceImpl.isRealValueStrict()` —— 文档里的脱敏值**会被档案真值覆盖**，
  档案侧若也是脱敏值则不写回（不扩散假值）。名称侧也走严格口径 → 档案为空时批量回填是干净 no-op（updated=0）。
- **单条补录 fail-closed**：提交结构性假号码（`000-00000000`）被拒（code=500），不写库。
- **整改路径**：企业档案页填真实值 → `POST /system/msds/label/supplier/backfill`（批量）或
  `PUT /system/msds/label/supplier/msds/{msdsId}`（单条）→ 标签自动印真值。
  档案名与文档脱敏名不同时，需同时维护 `short_name`（回填按简称包含匹配）。

**实测（2026-12-01）**：37 条脱敏组 pending 全部 = 5、脱敏值零残留；7 条真实数据组名称 / 地址照印，
仅 3026 的假号码被识别（`400-819-9999` / `010-68551111` 等真号未被误判）；随机抽样 60 条残留 0；
PDF 目视核对通过；验证后 37 行与原始 dump 逐行比对 **mismatch=0**，打印日志与 PDF 归档均 0 行。### Port Mappings
- Frontend (Nginx): `localhost:180` → container:80, `localhost:1443` → container:443
- Frontend (dev): `localhost:8000` → container:8000，**`localhost:3000` 也 → container:8000**（同一 dev server 两个宿主入口）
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
- `main` → Production deployment (https://aqzk.cn)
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

### 后台菜单重组：会员与套餐管理升为一级目录（2026-12-08）

**背景**：会员管理 / 套餐管理 / 支付订单原先都是「MSDS管理」（2000）下的平级叶子菜单，
散在 MSDS 管理列表里，且没有独立的业务归属入口。需求：单独建一个一级菜单把这三个功能收拢进去。

**变更矩阵**（补丁 `aboutproject/msdsdatabases/msds_ext_member_menu_patch.sql`，幂等可重复执行）：

| menu_id | 菜单 | 变更前 | 变更后 |
|---|---|---|---|
| 2400 | 会员与套餐管理 | — | **新增**：M / parent=0 / path=member / icon=crown |
| 2200 | 会员管理 | parent 2000 / order 5 | parent **2400** / order 1 / path=subscription |
| 2210 | 套餐管理 | parent 2000 / order 6 | parent **2400** / order 2 / path=plan |
| 2220 | 支付订单 | parent 2000 / order 7 | parent **2400** / order 3 / path=payment |

- 按钮权限（2201~2205 / 2211~2213 / 2221~2222）仍挂在各自 C 菜单下，**无需改动**。
- 角色授权：凡持有这三个菜单的角色**自动补上父级 2400**（否则子菜单会从菜单树里消失）；
  超级管理员（role_id=1）显式持有。实测库内仅 role 1 持有这三个菜单。
- 前端配套：`react-ui/config/routes.ts` 注册 `/member` 一级组 +
  `/member/subscription`、`/member/plan`、`/member/payment` 三条静态路由；
  旧的 `/msds/subscription` 等三条已删除（后端下发的 path 已变为相对值，
  前端拼出来必须是 `/member/<子路径>`，否则点击 404）。

**路由路径推导（本项目实测口径，与「危化品标签」一级目录同源）**：

- 后端 `SysMenuServiceImpl.getRouterPath`：`parent_id=0 且 menu_type=M 且 is_frame=1` → 下发 `path="/member"`（带前导斜杠）；
  子菜单 path 为相对值（`subscription` / `plan` / `payment`）→ 前端拼成 `/member/<子路径>`。
- 前端 `src/services/session.ts#patchRouteItems` 会用后端下发的 component 字符串
  （`Msds/Subscription` 等）反推 `@/pages/...`，**静态路由必须与 path 拼接结果完全一致**，
  否则菜单点击后匹配不到路由 → 404。

**踩坑（Windows + Docker 绑定挂载）**：改 `react-ui/config/routes.ts` 后
**容器内 webpack 监听不到宿主机的文件变更事件**（`.umi/core/route.tsx` 不会重新生成，页面 404）。
在容器内 `touch` 同样无效；可靠做法是 **`docker restart msdsfrontend`**，
等日志出现 `Compiled in ...` 再验证（编译约 45~60 秒）。
判断是否真的生成了：看 `/app/src/.umi/core/route.tsx` 里有没有新 path，
或 `curl http://localhost:8000/umi.js | grep '<新路径>'`。

**实测（2026-12-08）**：

- `GET /getRouters` 返回顶级 `Member`（path=/member）下挂 3 个子菜单（subscription/plan/payment），
  `Msds` 降为 4 个子项（main/analytics/favorite/suggestion）——结构符合预期。
- 侧边栏渲染正确：一级项「会员与套餐管理」带皇冠图标，展开为
  会员管理 / 套餐管理 / 支付订单三项。
- 三个子页面直接访问 `/member/subscription`、`/member/plan`、`/member/payment` **均正常渲染、均非 404**
  （会员管理显示真实列表表头「用户名/套餐/状态/生效时间/到期时间/剩余天数/单次可见条数/续费次数/备注」，
  支付订单显示「商户订单号/用户/套餐/金额（元）/渠道/状态」+ 退款记录 Tab）。
### 化学标识字段补全（分子式 / 分子量 / UN号 / 危险货物编号）· 2026-12-08

**问题**：智能搜索 → 详情页的「分子式 / 分子量 / UN号 / 危险货物编号」永远是 N/A。

**根因**：`msds_main` 主表**从来没有这些列**——Java 实体 `MsdsMain` 上的
`molecularFormula / molecularWeight / unNumber / dangerousGoodsNumber` 是**无源字段**：
`MsdsMainMapper.xml` 不查它们、主表也没列，实体 getter 永远返回 null。
真实数据分散在子表：`msds_physical_chemical`（分子式/分子量）、
`msds_transportation`（UN号/危险货物编号）。

**处置**：

- 补丁脚本 `aboutproject/msdsdatabases/msds_ext_chemical_identity_patch.sql`（幂等、不写死 USE）：
  `msds_main` 加 4 列并回填。分子式优先级：**成分表CAS与主表CAS一致 > 理化特性表 > 成分表任一**；
  分子量：理化特性表 > 成分表。
  实测覆盖：分子式 2918/3138、分子量 2717、UN号 3071、危险货物编号 3022。
- `MsdsMainMapper.xml` / `MsdsSearchMapper.xml` 同步映射这 4 列（resultMap + selectVo + insert + update）。
- **`MsdsSearchMapper.xml#searchByFormula` 改为查主表**：原实现 join `msds_component`，
  而该表只有 280/3107 行有分子式 → 分子式检索几乎搜不到；改查主表后覆盖 2918 篇。
- 导入链路（文档 / CSV / XML 三条）保存完子表后调 `MsdsMainServiceImpl#syncChemicalIdentity(msdsId)`
  回写主表，避免新导入的文档再次出现「分子式为空」。
- 前端：PC 详情页原来读 `msdsData.dangerousGoodsCode`（**字段名写错**，实体上是
  `dangerousGoodsNumber`）→ 一并修正；移动端 `pages/detail/index.vue` 改为优先取主表
  `molecularFormula`，成分表只作兜底（原来只读成分表 → 多数显示 '-'）。

**多表 UPDATE 的坑**：MySQL 的 `UPDATE t1 JOIN t2 ... WHERE` **必须带 SET**；
且**不能在子查询里引用被更新的目标表**（ERROR 1093）——
回填语句统一用「派生表（只在子表上取数）+ JOIN」写法。

### MSDS PDF 导出重写（16 章节 + 中文字体）· 2026-12-08

**问题**：PC 端「下载MSDS」导出的 PDF 只有一张 11 行的基本信息表，且**中文全是空白**。

**根因**：`MsdsExportServiceImpl#exportToPdf` 用 `StandardFonts.HELVETICA`（WinAnsi 编码，
根本不含汉字）写中文 → 字形直接丢失；内容上只落了主表 11 个字段，15 张章节子表全没进 PDF。

**处置**：新增 `MsdsPdfExportService`（ruoyi-system），按 **GB/T 16483-2008** 的 16 个部分输出：

- 封面（标题 + 品名 + MSDS编号/CAS/分子式/分子量/版本/供应商/生成时间）+ 16 个章节的键值表，
  第三章成分表用多列表格；**所有字段取自真实记录**，空值显示「无资料」，不编造。
- `MsdsExportServiceImpl#exportToPdf` 与批量 zip 里的 `exportSingleMsdsToPdf` 都改为委托它。

**中文字体的三个坑（实测）**：

1. **iText 7.2.5 认不出可变字体**：`FontProgramFactory.createFont(bytes)` 对 `NotoSansSC-VF.ttf`
   直接抛 `Type of font is not recognized.`（iText 只认静态 TTF/OTF）。
   → MSDS PDF 改用**静态** `fonts/NotoSansSC-Regular.ttf` + `NotoSansSC-Bold.ttf`（CFF/OTTO，
   iText 能内嵌）；PDFBox 侧（危化品标签模块）仍必须用可变字体（PDFBox 拒 CFF：
   `'loca' table is mandatory; this an OpenType CFF font`）。**两份资源各取所需，不要互相替换。**
2. **PdfFont 不能跨 PdfDocument 复用**：iText 的字体子集挂在 `PdfDocument` 上，
   复用同一个 `PdfFont` 实例 → **第二个文档不再内嵌字体**（PDF 从 500KB 掉到 1.2KB，中文变空白）。
   → 只缓存解析后的 `FontProgram`，**每次导出按文档新建 PdfFont**。
3. `PdfEncodings` 在 iText 7 是 `com.itextpdf.io.font.PdfEncodings`（**没有** `constants` 子包），
   且**没有** `CMAP_UniGB_UCS2_H` 常量；CJK 字体用 `PdfFontFactory.createFont("STSong-Light", "UniGB-UCS2-H")`。
   另：`Color(int,int,int)` 不存在，要用 `DeviceRgb`；`Table` 没有 `setBorderColor`，
   要 `setBorder(new SolidBorder(color, 0.5f))`；`Paragraph` 没有 `setPageBreakAfter`，
   用 `document.add(new AreaBreak(AreaBreakType.NEXT_PAGE))`。

**实测（2026-12-08）**：`POST /system/msds/exportPdf?id=5605`（盐酸苯胺）→ 11 页 PDF / 约 500KB；
PDFBox 抽文本 5142 字，封面与 16 章节全部有内容（分子式 C6H8ClN、分子量 129.59、
危险性类别「第6.1类毒害品」、健康危害全文、成分「盐酸苯胺 142-04-1 100%」）；
**连续下载 4 次，每次都是 500KB 且字体正常内嵌**（验证坑 2 已修复）。

### 「无资料」核实与取数修复 · 2026-12-09

**质疑**：导出的 MSDS PDF 里大量「无资料」，是文档不全还是生成有问题？

**核实方法**：逐表逐列统计真实值覆盖率。**关键发现：库里很多字段的「值」本身就是字符串「无资料」**，
所以必须把「空（NULL/空串）」和「占位符文本」分开算，否则会高估真实覆盖率：

| 类别 | 例子 |
|---|---|
| 空 | `msds_physical_chemical.main_components` 空 2872 行 |
| 占位符文本 | `msds_main.company_name` 2941 行 =「无资料」；`autoignition_temperature` 1946 行；`ecological_toxicity` 1544 行；`decomposition_products` 1254 行；`china_mac` 1048 行（另有 1068 行是有效值「未制定标准」） |
| 真实值 | 其余 |

**结论：三个来源，其中两处是代码取数错误（已修）**

1. **数据集本身就没有这些字段（占绝大多数）**：2845 篇导入数据在每张章节表里只填了 2~5 个主字段。实测真实值率：
   - `msds_hazard`：hazard_category 96%、exposure_routes 92%、health_hazards 87%、fire_explosion_hazards 87%、environmental_hazards 55%；
     而 emergency_overview / physical_state / odor / color / hazard_description / prevention_measures / response_measures / storage_measures / disposal_measures **0%**。
   - `msds_fire_fighting`：hazard_characteristics 100%、suitable_extinguishing_media 99%、harmful_combustion_products 93%；
     flash_point / autoignition_temperature / flammability_limits / unsuitable_extinguishing_media / fire_fighting_equipment **0%**。
   - `msds_main`：company_name / company_address / contact_phone / emergency_phone / fax_number / email **只有 1~2%**（其余 2940+ 行是字面量「无资料」）；
     recommended_usage / restricted_usage / zip_code / approver / revision_date / effective_date **0%**。
   - `msds_other_info` **只有 1294 行** → 41% 的化学品有第十六部分，其余整章为空；`msds_ghs_hazard` **0 行**（空表）。
   - 其余章节同样是「每章 2~5 个主字段有值」，其余列在原始 MSDS 文档里就没写。

2. **PDF 层取数取错（本次已修）**：
   - **第二部分 10 个 GHS 字段是无源字段**：`MsdsHazard` 实体有 ghsClassification / ghsLabel / ghsPictogram / signalWord /
     hazardStatement / precautionaryStatement / physicalHazard / healthHazard / environmentalHazard / otherHazard，
     但 **`msds_hazard` 表根本没有这些列**，mapper 也没映射 → 恒为 null，PDF 里必然是「无资料」。
     真实数据在 **`msds_label_element`**（2845 行：signal_word 100%、hazard_statements 100%、precautionary_statements 100%、
     pictogram_codes 94%、fire_fighting_note 99%，element_source=AUTO_RULE 由规则引擎生成）——**这张表此前完全没被 PDF 用过**。
   - **`msds_physical_chemical` 的 select 列表漏了 9 列**：vapor_pressure_temp / water_solubility / ignition_temperature /
     main_components / critical_temperature / heat_of_combustion / critical_pressure / main_usage / other_properties。
     其中 6 列真实值 1~7%，但因为根本没查 → 第九部分必然是「无资料」。
   - **同源数据没做跨表兜底**：闪点/自燃温度/燃烧极限在 `msds_fire_fighting` 里 0%，
     但 `msds_physical_chemical` 里 flash_point 62%、autoignition_temperature 32%、explosive_limit_* 3%。

**修复**

- `MsdsPhysicalChemicalMapper.xml`：resultMap + select + insert + update 补齐上述 9 列。
- `MsdsPdfExportService`：注入 `MsdsLabelElementMapper`；
  - 第二部分：警示词 ← label.signal_word（danger/warning/notice/none → 危险/警告/注意/无）；
    GHS 危险性类别 ← label.hazard_statements；GHS 标签要素 / 象形图 ← signal_word + pictogram_codes（映射 GHS01~GHS09 中文名）；
    危险性说明 ← 从 `msds_regulatory.regulatory_info` 正则抽 H 代码（回落 label.hazard_statements）；
    防范说明 ← 抽 P 代码（回落 label.precautionary_statements）；
    预防/响应/储存/处置措施 ← label.precautionary_statements 的 JSON 四段；
    物理危害 / 其他危害 ← 按关键词从 GHS 分类拆分。
  - 第五部分：闪点 / 自燃温度 / 燃烧极限回落 `msds_physical_chemical`；适宜灭火剂回落 label.fire_fighting_note。
  - 新增 `firstNonEmpty()`：**跨表兜底必须跳过库里的占位符文本**（「无资料」「未填写」「-」等），
    否则兜底会被占位符顶掉（这是本项目的一个通用坑）。
- `label.precautionary_statements` 是 JSON 对象 `{"prevention":[...],"response":[...],"storage":[...],"disposal":[...]}`，
  `hazard_statements` 是 JSON 数组 `["高毒、对环境有害"]`；用 Jackson 解析（ruoyi-system 已在用 ObjectMapper）。

**实测**：id=5605（盐酸苯胺）「无资料」从 **153 处降到 142 处**（全文 222 个字段），页数 11→12；
新增：警示词「警告」、GHS 危险性类别「高毒、对环境有害」、GHS 标签要素「警告；GHS06（毒性）、GHS09（环境危害）」、
象形图、危险性说明 H302~H410、防范说明 P201~P501、预防/响应/储存/处置措施、闪点 193℃。
另取 7 个样本实测，无资料数 47~149（数据最全的「2-碘酰基苯甲酸」47 处 / 12 页；最少的「敌菌酮」124 处 / 12 页）。

**统计 SQL 的三个坑（写覆盖率报表时踩的）**

1. **`SELECT ... INTO @var` 的字符串字面量里不能直接嵌套单引号** —— 用 `QUOTE()` 生成带转义的列表，
   再把 `@var` 作为 `CONCAT()` 的独立参数拼进去；否则 SQL 在引号处被截断报 1064。
2. **`real` / `col` 是 MySQL 保留字**，别名要加前缀（`t_real` / `t_col`），否则报 1064。
3. **`source` 执行的 SQL 文件里中文字面量容易乱码** → 用 `UNHEX()` + `CAST(... AS CHAR CHARACTER SET utf8mb4)`
   或 `CONVERT(UNHEX(...) USING utf8mb4)` 构造中文值。
4. 动态生成统计语句时，`UPDATE t1 JOIN t2` 必须带 SET、子查询不能引用目标表（ERROR 1093）——同 2026-12-08 那条。

**已知限制**：PDF 的 ToUnicode 里部分汉字被映射成「康熙部首」码位（无→⽆ U+2F46、一→⼀ U+2F00、子→⼦ U+2F66），
是 Noto Sans SC 把 CJK 与康熙部首映射到同一字形、iText 子集反向 cmap 取了部首码位所致。
**视觉显示完全正常**，仅影响 PDF 文字复制 / 全文检索。

### PC 详情页章节取数错误（理化性质全 N/A）· 2026-12-10

**现象**：PC 端「智能搜索 → 详情页 → 理化性质」Tab 的外观 / 熔点 / 沸点 / 闪点 / 相对密度 / 溶解性 **全是 N/A**，
但库里明明有值（如硝酸钠 id=5456：外观「无色透明或白微带黄色的菱形结晶」、熔点 306.8℃、相对密度 2.26）。

**根因（前端取错数据源，不是数据缺失）**：详情页只调了**主表**接口 `getMsdsMain(id)`，
然后直接读 `msdsData.appearance / meltingPoint / boilingPoint / flashPoint / relativeDensity / solubility`。
但 **`msds_main` 表和 `MsdsMain` 实体里根本没有这 6 个字段**（理化数据在 `msds_physical_chemical` 子表），
所以永远是 `undefined` → 渲染成 N/A。

同一页面的另外两处同源问题：

- **「危险性信息」Tab 是写死的假文案**：「本品为中枢神经系统抑制剂。详细危害信息请查看完整MSDS文档。」
  —— 这句话对盐酸苯胺成立，对硝酸钠（氧化剂）就是错的，还带着「这里可以添加更多危险性信息」的半成品注释。
- **「基本信息」的 EINECS号 / RTECS号** 读的是 `msdsData.einecsNumber / rtecsNumber`，
  这两个在 `MsdsMain` 上也是**无源字段**（表里没有这两列），真实值在 `msds_regulatory.einecs_number` 与 `msds_toxicological.rtecs`。
- 头部「闪点」Tag 同样读 `msdsData.flashPoint` → 永不显示。

**修复**

- 新增前端 `react-ui/src/services/msds/public.ts`：封装公共只读端点
  `/api/system/msds/public/{physicalchemical|hazard|component}/msds/{msdsId}`
  （与移动端 `wechatapps/.../api/msds/msds.js` 的口径完全一致，游客可读）。
- `pages/Msds/Detail/index.tsx`：主表与章节子表**并行取数**；
  「理化性质」Tab 改读 `physicalData`（并补齐蒸气压/相对蒸气密度/pH/可燃性/自燃温度/分子式/分子量）；
  「危险性信息」Tab 改读 `hazardData` 并删掉写死文案；闪点 Tag 改读理化表真实值。
- `MsdsMainMapper.xml`：主表 VO 增加两个子查询带出真实 EINECS / RTECS
  （`(select r.einecs_number from msds_regulatory r where r.msds_id = msds_main.id limit 1) as einecs_number` 等），
  与已有的 `hazard_category` 子查询同一写法。
- 新增 `displayValue()`：把库里「无资料」「暂无」「未填写」等**占位文本**统一显示成 N/A，
  页面不再把原始占位符当内容展示（全页 9 处 `|| 'N/A'` 已替换）。

**通用坑（本项目反复出现）**：**章节数据只存在于子表，详情页必须按章节分别取数**。
主表只存化学标识类字段；`MsdsMain` 上还有一批「无源字段」（supplierName / einecsNumber / rtecsNumber /
viewCount / regulatoryCategory 等）——实体里有、表里没有列，mapper 也没映射，**取到的永远是 null**。
排查此类问题时，先把「实体字段 → 表列 → mapper select」三层对齐，再看页面为什么空。

**已知差异**：详情页「警示词」显示 N/A（`msds_hazard.warning_word` 全库 0% 有值），
而导出的 PDF 显示「警告」（PDF 接的是 `msds_label_element.signal_word`，100% 覆盖）。
两边数据源不同但都各自真实；如需统一，可给公共只读端点补一个 labelElement 端点
（注意 `IMsdsLabelService#selectElement` 会触发规则引擎重算并写库，匿名端点应改用只读版本）。

**实测**：硝酸钠详情页理化性质 Tab 显示外观/熔点 306.8℃/相对密度 2.26/溶解性/可燃性「助燃」/分子式 NaNO3/分子量 85.01；
危险性信息 Tab 显示危险性类别「第5.1类氧化剂」+ 侵入途径 + 健康危害/环境危害/燃爆危险全文；
EINECS/RTECS 子查询在 3118(rtecs=GV0193000)、5894(einecs=629-407-7) 上验证生效。

### PC 端「模块内容看不清」专项修复 + 防回归机制（2026-12-14）

**现象**：MSDS 详情页（`/msds/detail/:id`）右侧「快速操作」卡片整片空白、文字完全不可见。

**根因（实测）**：不是数据问题，是**样式层深色主题残留压到了明亮风格页面上**。

- `pages/Msds/Detail/index.less` 的 `.actionCard` 继承了深色玻璃拟态：
  `background: rgba(255,255,255,.15)` + `backdrop-filter: blur(10px)` + `border: 1px solid rgba(255,255,255,.2)`，
  并用 `:global(.ant-btn)` 把按钮改成「透明底 + 白字 + 白框」。
  这些颜色**隐式依赖父级是深色渐变**；一旦 `.headerCard` 变白底，就变成白底白字 → 完全不可见。
- 同页 `.headerCard` 的 `h1` 是深色 `rgba(0,0,0,.88)`，却压在紫蓝渐变上 → 深底深字。
- 全局 `global.less` 用的 antd 默认浅色令牌在白底上普遍低于 WCAG AA
  （`colorTextDescription=rgba(0,0,0,.45)` 3.35:1、`colorTextPlaceholder=rgba(0,0,0,.25)` 1.83:1、
  Tag 绿 `#52c41a` 2.2:1、主按钮渐变末端 `#40a9ff` 配白字仅 2.4:1）。

**修复口径**（本次改动 48 个前端文件）：

1. **颜色必须显式指定，不依赖继承**：`.actionCard` / `.headerCard` 整块改明亮风格，
   并**删除深色残留的 `:global(.ant-btn)` 覆盖块**——局部规则特异性高于 `global.less`，
   留着就等于继续覆盖全局正确样式。
2. **antd 主题令牌统一压深**：新增 `src/theme/antd-theme.ts`，在 `src/app.tsx` 用
   `<ConfigProvider theme={antdTheme}>` 注入（主色 `#096dd9`、成功 `#237804`、错误 `#cf1322`、
   警告 `#ad4e00`、文字层级 `#0f172a/#475569/#526176`、描述色 `rgba(0,0,0,.65)`、
   占位符 `rgba(0,0,0,.55)`）；`config/defaultSettings.ts` 的 ProLayout 色板同步压深。
3. **全局样式**：主按钮渐变改 `#0958d9→#096dd9`（白字 >= 5:1）；补齐 antd v5 状态标签
   （`.ant-tag-success/error/warning/processing/volcano`）与徽标深色；面包屑/菜单选中态加 `!important`。
4. **页面私有色值逐个压深**（316 处替换）：`#1890ff/#1677ff/#40a9ff/#52c41a/#ff4d4f/#faad14/#43cd80/
   #8c8c8c/#999/#94a3b8/#8c8677` → 对应深色版本；`pages/Msds/index.tsx` 里**内联 style** 写死的
   渐变单独改（内联样式不受 `global.less` 约束，这是漏改的根源）。
5. **后端下发的颜色要压深后再用**：`RegulatoryCategoryTabs.tsx` 新增 `darkenForWhite()`，
   分类色来自接口，徽标底色统一压到白字 >= 4.5:1。
6. 工作台统计卡片是饱和渐变底 + 白字 → 底色整体压深，标题/数值/趋势标签显式指定白色。

**防回归机制（改样式后必须执行）**：新增 `react-ui/scripts/check-contrast.js`（页面内对比度计算器，
暴露 `window.__checkContrast()`）与 `react-ui/scripts/contrast-audit.mjs`（无头 Chrome 批量巡检，
退出码非 0 即不合格）。

```bash
# 取 token（响应体顶层就是 token 字段，不是 data.token）
curl -s -X POST http://localhost:18081/login -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123","code":"","uuid":"","forceLogin":true}'

cd msdsPC/ruoyi-MsdsPc-react/react-ui
node scripts/contrast-audit.mjs --base http://localhost:8000 --token <access_token>
# 可选：--routes /msds/detail/5431,/msds/main   --shot <截图目录>   --debug '某段文字'
```

默认巡检 **28 个路由**（登录页 / MSDS 详情·列表·检索·分析·收藏·词条·预览·AI导入 / 工作台 /
标签工作台·模板·要素·PDF·日志 / 相容性工作台·历史·规则 / 会员订阅·套餐·支付 /
菜单·用户·角色·字典 / 在线用户 / 工作流看板 / 代码生成）。
**改完样式跑一遍，退出码必须是 0**；新增页面时把路由补进脚本的 `DEFAULT_ROUTES`。
2026-12-14 基线：修复前 228 处（10 页）→ 修复后 **28 页全部 0 处**。

**踩过的坑**

- **antd v5 的 cssinjs 样式是运行时注入 `<head>` 的**：同特异性下比项目 CSS 更晚生效，
  项目覆盖 antd 颜色必须加 `!important` 或提高特异性，否则「改了没反应」。
- **antd v5 的标签类名与 v4 不同**：`global.less` 只写了 `.ant-tag-green/.ant-tag-red` 等旧预设名，
  实际生效的是 `.ant-tag-success/.ant-tag-error/.ant-tag-volcano`，必须补齐。
- **`docker restart msdsfrontend` 后要确认日志里出现的是新的 `Compiled` 行**：
  `docker logs` 会同时留着上一次的编译行，误读会以为改动没生效（曾据此误判问题数）。
- **半透明渐变必须保留 alpha**：巡检脚本早期把渐变中位当不透明色，产生大量假阳性。
- **禁用态是 WCAG 1.4.3 的明文豁免项**：巡检脚本已跳过 `[disabled]` / `aria-disabled` 元素。
- **深色主题页面是例外**：登录页底色是 `#0a1628`，深底上的文字/图标必须用**亮色**
  （`#69c0ff` / `#95de64` / `#e6f7ff`）。全局「压深」式替换会把登录页改瞎，
  压深规则只适用于**浅底页面**；改色前先看这个元素所在容器的底色。
- **同一文件里同一个色值可能有两种用途**：登录按钮底色要深（白字 6.3:1），
  而深底上的正文要亮，两处不能一起替换。


