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
