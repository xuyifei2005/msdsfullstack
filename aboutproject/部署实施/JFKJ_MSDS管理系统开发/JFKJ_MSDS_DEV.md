---
created: 2025-07-13
tags:
- 笔记
---
```
#### 服务器项目构建说明：





```

trae

# PC端继续开发中

## MSDS管理模块优化完成

0.需求文档：
1.数据库设计：
2.前端页面设计[UI]：
- 前端数据处理逻辑：
- 前端页面交互逻辑：
- 前端页面动画效果：
- 前端页面优化：
3.后端接口设计：
- 后端数据处理逻辑：

---
D:\XUYIFEI\XUPROJECTS\msdsfullstack

---

## 源码路径：

msds开发：[基于ruoyi][前后端分离开发]
msds-app         #trae(用完开始cursor接力开发)  //接口文档等；【基于ruoyi】

- 前后端：D:\XUYIFEI\XUPROJECTS\msdsfullstack\msdsPC\ruoyi-MsdsPc-react  || 集中开发导入功能
- app:D:\msdsfullstack\msdsUIYU\app_msds_ui		|| 暂停⏸

---

1.统一需求说明书！，前端后端统一技术规则 //统一更新规则	✅
2.明确统一数据库表及结构！	✅
3.更新前后端项目进度清单！	✅
编码扫描页面+npm install 并启动项目，继续，网页端实现数据导入功能！ ✅ 已经在做这个了
再次结合任务清单规划整体任务进度及下一步操作！ ✅  显示后台功能已经做完，开始做前端页面-单前端有报错需提前处理下		#前端有报错

@msds规划下一步。展示更全的文件内容！
好的，尽你可能的帮我完善该系统的需求点，上面虽然我说了这些，但是你不要局限，现在请帮我更新需求清单吧@list.md ，并规划下一步我该做什么

## 增加首页功能

现在我还想给电脑端添加一个首页功能模块，登录系统后直接到首页展示界面，这个界面要有多个统计图表，如文档数量统计，访问数量统计，有效文档统计等图表，其它统计图表请你结合系统帮我总结添加。也可以给我在此基础上丰富，不必局限于我的描述 处理完上述我的新功能描述之后，请对该任务实现进行细致拆解并更新任务清单      use mcp

---

## 实现扩展功能

1. 实时告警：系统异常和数据异常实时通知
2. 自定义仪表板：用户可拖拽配置个人仪表板
3. 数据钻取：支持从汇总数据钻取到明细数据
4. 移动端优化：专门的移动端仪表板界面
5. AI分析：基于机器学习的趋势预测和异常检测

---
项目路径:abs msds 微信小程序路径 【实验室管理系统】
---#数据库 20250707备份！✅
msds-------------》基于ruoyi二次开发中！（前后端及app）#前端导入分类分级数据word			✅

注意⚠️：现在已经调整到使用容器开发！！！ ✅

*待办*
1.#更新整体计划！
梳理前后端接口文档  ✅

分离任务归类【正在归类前后端文档】 ✅总需求生成
更新app项目计划任务计划清单；     ✅任务拆分三个文件
HDLIST后端开发    ✅

系统优化 ：持续进行中

### 🎯 下一步建议 @暂放

1. 建立测试框架 ：创建标准的Maven测试目录结构，引入JUnit和Mockito等测试框架
2. 编写单元测试 ：重点为Service层的业务逻辑编写单元测试
3. 性能监控 ：建立SQL性能监控机制，识别慢查询并进行优化
4. 代码质量 ：通过测试覆盖率工具监控代码质量

	QDLIST前端开发：  @准备开始。。。

	app-task-list app开发 #完成后再进行V2升级迭代！

修改脚本实现容器批量保存到本地&添加git忽略      ✅
更新项目概述 ✅
数据库结构说明文档？-->数据库表结构？:先生成。。。。 #暂放！
结合接口&前端项目开发   ✅
开始排除控制台报错问题

前端安装playwright以及相关依赖。。。？
测试文件导入数据

---

## 继续联动用户意见反馈！

---

# 那么针对这个项目还有哪些好用的skills，工作流和mcp?

分析这个MSDS实验室管理系统全栈项目，并提供一些好用的Skills、工作流和MCP建议。
现在我已经收集了足够的信息来提供全面的项目架构分析报告。

# MSDS实验室管理系统 - 整体架构分析报告

## 1. 项目结构和技术栈

### 1.1 项目整体结构

```
d:\XUYIFEI\XUPROJECTS\msdsfullstack\
├── .cursor/                    # Cursor IDE配置
├── .devcontainer/              # 开发容器配置
├── .github/workflows/          # GitHub Actions CI/CD配置
├── .trae/rules/                # Trae AI配置
├── aboutproject/               # 项目文档和说明
│   ├── PC端需求文档/           # PRD、Roadmap、技术架构文档
│   ├── ProgressPlan/           # 进度计划
│   ├── ProjectOk/              # 项目完成记录
│   ├── msdsdatabases/          # 数据库脚本和文档
│   └── 部署实施/               # 部署文档和脚本
├── msdsPC/                     # PC端项目
│   └── ruoyi-MsdsPc-react/    # 基于RuoYi的PC端项目
│       ├── react-ui/          # React前端项目
│       ├── ruoyi-admin/       # 后端主应用模块
│       ├── ruoyi-system/      # 系统功能模块
│       ├── ruoyi-common/      # 公共模块
│       ├── ruoyi-framework/   # 框架模块
│       ├── ruoyi-quartz/      # 定时任务模块
│       └── ruoyi-generator/   # 代码生成模块
├── msdsdocker/                 # Docker相关配置
│   ├── docker-compose.yml     # 开发环境配置
│   ├── docker-compose.prod.yml # 生产环境配置
│   ├── nginx/                 # Nginx配置
│   ├── mysql/                 # MySQL配置
│   └── monitoring/            # 监控配置(Prometheus)
├── wechatapps/                 # 微信小程序项目
│   └── RuoYi-Msds-App/       # 基于UniApp的微信小程序
└── pdf2xml/                    # PDF转换工具
```

### 1.2 核心技术栈

#### 1.2.1 后端技术栈（Spring Boot）

| 技术组件 | 版本 | 用途 |
|---------|------|------|
| **Spring Boot** | 3.3.0 | 应用框架 |
| **RuoYi** | 3.8.8 | 基础权限管理框架 |
| **Java** | 17 | 编程语言 |
| **MyBatis Plus** | 3.0.3 | ORM框架 |
| **Druid** | 1.2.23 | 数据库连接池 |
| **Spring Security** | 6.0+ | 安全框架 |
| **MySQL Connector** | 8.2.0 | 数据库驱动 |
| **Springdoc OpenAPI** | 2.5.0 | API文档 |
| **JWT** | 0.9.1 | Token认证 |
| **Fastjson2** | 2.0.43 | JSON处理 |
| **Apache POI** | 4.1.2 | Excel/Word处理 |
| **PDFBox** | 2.0.29 | PDF处理 |

#### 1.2.2 前端技术栈（React）

| 技术组件 | 版本 | 用途 |
|---------|------|------|
| **React** | 18.3.0 | 前端框架 |
| **TypeScript** | 5.6.2 | 类型系统 |
| **Ant Design** | 5.21.1 | UI组件库 |
| **Ant Design Pro** | 2.7.19 | 中后台解决方案 |
| **UmiJS** | 4.0.7 | 应用框架 |
| **ahooks** | 3.8.1 | React Hooks库 |

#### 1.2.3 移动端技术栈（微信小程序）

| 技术组件 | 版本 | 用途 |
|---------|------|------|
| **UniApp** | 3.0+ | 跨平台框架 |
| **Vue.js** | 2.x | 前端框架 |
| **uView UI** | 2.0.38 | UI组件库 |

#### 1.2.4 基础设施

| 服务 | 版本/类型 | 用途 |
|------|----------|------|
| **MySQL** | 8.0.42 | 关系型数据库 |
| **Redis** | 7.0+ | 缓存/会话存储 |
| **Nginx** | latest | 反向代理/静态资源 |
| **Docker** | 20.0+ | 容器化部署 |

---

## 2. 现有的开发工具和配置

### 2.1 IDE配置

#### 2.1.1 Cursor IDE规则配置 ([.cursor/rules/](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/.cursor/rules/))

- `project-global.mdc` - 全局项目规则
- `java-backend.mdc` - Java后端开发规则
- `react-frontend.mdc` - React前端开发规则
- `ruoyi-framework.mdc` - RuoYi框架规则
- `uniapp-mobile.mdc` - UniApp移动端规则
- `docker-deployment.mdc` - Docker部署规则

#### 2.1.2 Trae AI配置 ([.trae/rules/](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/.trae/rules/))

- `project_rules.md` - 项目规则文档

### 2.2 开发容器配置 ([.devcontainer/devcontainer.json](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/.devcontainer/devcontainer.json))

```json
{
  "name": "MSDS 远程开发容器",
  "dockerComposeFile": ["../docker/compose/docker-compose.yml"],
  "service": "backend",
  "workspaceFolder": "/app",
  "extensions": [
    "vscjava.vscode-java-pack",
    "pivotal.vscode-spring-boot",
    "dbaeumer.vscode-eslint",
    "esbenp.prettier-vscode"
  ],
  "settings": {
    "java.home": "/opt/java/openjdk",
    "maven.executable.path": "/usr/local/bin/mvn"
  }
}
```

### 2.3 代码质量工具

#### 2.3.1 前端代码规范

- **ESLint**: 代码检查 ([.eslintrc.js](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/react-ui/.eslintrc.js))
- **Prettier**: 代码格式化 ([.prettierrc.js](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/react-ui/.prettierrc.js))
- **TypeScript**: 类型检查
- **Husky**: Git hooks管理
- **lint-staged**: 提交前代码检查

#### 2.3.2 后端代码规范

- **Maven**: 构建工具
- **JaCoCo**: 测试覆盖率检查（要求70%以上）
- **JUnit 5**: 单元测试框架

### 2.4 前端构建配置 ([config/config.ts](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/react-ui/config/config.ts))

关键配置：
- **hash**: true - 开启hash模式用于增量发布
- **fastRefresh**: true - 快速热更新
- **locale**: 国际化配置（默认zh-CN）
- **antd**: Ant Design组件库
- **request**: 基于axios的统一网络请求
- **access**: 权限控制插件
- **mfsu**: false - 禁用模块联邦（解决兼容性问题）

### 2.5 代理配置 ([config/proxy.ts](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/react-ui/config/proxy.ts))

```typescript
// 检测是否运行在 Docker 容器内
const isDocker = fs.existsSync('/.dockerenv');
const DEFAULT_TARGET = isDocker ? 'http://msdsbackend:8080' : 'http://localhost:18080';
const BACKEND_TARGET = process.env.REACT_APP_API_URL || DEFAULT_TARGET;
```

代理规则：
- `/api/` -> 后端服务
- `/captchaImage` -> 验证码接口
- `/profile/avatar/` -> 头像上传

---

## 3. 容器化部署方案

### 3.1 开发环境配置 ([docker-compose.yml](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsdocker/docker-compose.yml))

| 服务 | 容器名 | 端口映射 | 说明 |
|------|--------|----------|------|
| **Nginx** | msdsnginx | 80:80, 443:443 | 反向代理 |
| **后端** | msdsbackend | 18080:8080, 5005:5005, 2222:22 | Spring Boot应用，含调试端口 |
| **前端** | msdsfrontend | 3000:8000, 8000:8000, 2223:22 | React开发服务器 |
| **MySQL** | msdsmysql | 3306:3306 | 数据库 |
| **Redis** | msdsredis | 1379:6379 | 缓存 |

#### 3.1.1 数据卷配置

```yaml
volumes:
  msdsredis_data:       # Redis数据
  msdsnode_modules:     # Node.js依赖（命名卷避免跨平台问题）
  msdsmaven_repository: # Maven本地仓库
  msdsmysql_data:       # MySQL数据
```

#### 3.1.2 网络配置

```yaml
networks:
  msds_network:
    driver: bridge
```

### 3.2 生产环境配置 ([docker-compose.prod.yml](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsdocker/docker-compose.prod.yml))

生产环境特点：
- 使用预构建的Docker镜像
- 前端静态文件通过Nginx直接服务
- 后端以JAR包形式运行
- 健康检查机制
- 数据持久化卷

| 服务 | 镜像 | 端口 | 说明 |
|------|------|------|------|
| msdsnginx | msdsnginx:latest | 80:80, 443:443 | 静态资源服务 |
| msdsbackend | msdsbackend | 18080:8080 | Spring Boot应用 |
| msdsmysql | msdsmysql | 3306:3306 | MySQL数据库 |
| msdsredis | msdsredis | - | Redis缓存 |
| msdsdbinit | msdsmysql | - | 数据库初始化服务 |

### 3.3 Nginx配置 ([nginx/conf.d/default.conf](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsdocker/nginx/conf.d/default.conf))

#### 3.3.1 上游服务配置

```nginx
upstream backend {
    server msdsbackend:8080;
}
```

#### 3.3.2 关键Location配置

- `/` - 前端静态文件服务（try_files处理SPA路由）
- `/api/` - API代理到后端
- `/prod-api/` - 生产环境API代理
- `/captchaImage` - 验证码接口
- `/profile/` - 文件上传（支持100MB）
- 静态资源缓存（JS/CSS/图片等1年缓存）

#### 3.3.3 SSL配置（443端口）

- 证书路径：`/etc/nginx/ssl/aqzk.cn.pem`
- 私钥路径：`/etc/nginx/ssl/aqzk.cn.key`
- 协议：TLSv1.2, TLSv1.3

### 3.4 CI/CD流水线 ([.github/workflows/deploy.yml](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/.github/workflows/deploy.yml))

#### 3.4.1 流水线阶段

1. **build-frontend**: Node.js 18环境，构建前端dist
2. **build-backend**: Java 17环境，Maven构建JAR
3. **build-docker-images**: 构建并导出Docker镜像
4. **upload-docker-config**: 上传配置文件到服务器
5. **deploy-production**: 部署到生产环境（main分支）
6. **deploy-staging**: 部署到测试环境（develop分支）

#### 3.4.2 部署流程

```bash
1. 备份当前版本（前端、后端、数据库）
2. 停止现有服务
3. 加载Docker镜像
4. 上传并解压前端静态文件
5. 上传后端JAR文件
6. 启动MySQL和Redis
7. 初始化数据库（如需要）
8. 启动后端服务（健康检查）
9. 启动Nginx
10. 健康检查验证
```

---

## 4. 前后端技术细节

### 4.1 后端架构（RuoYi框架）

#### 4.1.1 模块结构

```
ruoyi-MsdsPc-react/
├── ruoyi-admin/          # 主应用入口
├── ruoyi-framework/      # 框架核心（安全、拦截器、配置）
├── ruoyi-system/         # 系统模块（用户、角色、菜单、MSDS业务）
├── ruoyi-common/         # 公共工具类
├── ruoyi-quartz/         # 定时任务
└── ruoyi-generator/      # 代码生成器
```

#### 4.1.2 MSDS业务领域模型

核心实体类（位于 [ruoyi-system/domain](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/domain/)）：

| 实体类 | 说明 |
|--------|------|
| MsdsMain | MSDS主信息 |
| MsdsHazard | 危险性概述 |
| MsdsFirstAid | 急救措施 |
| MsdsFireFighting | 消防措施 |
| MsdsLeakResponse | 泄漏应急处理 |
| MsdsHandlingStorage | 操作处置与储存 |
| MsdsExposureControl | 接触控制/个体防护 |
| MsdsPhysicalChemical | 理化特性 |
| MsdsStabilityReactivity | 稳定性和反应性 |
| MsdsToxicological | 毒理学资料 |
| MsdsEcological | 生态学资料 |
| MsdsDisposal | 废弃处置 |
| MsdsTransportation | 运输信息 |
| MsdsRegulatory | 法规信息 |
| MsdsOtherInfo | 其他信息 |
| MsdsComponent | 成分/组成信息 |
| MsdsFaq | 常见问题 |
| MsdsFeedback | 用户反馈 |
| MsdsAuditLog | 审计日志 |
| MsdsSearchHistory | 搜索历史 |
| MsdsUserFavorite | 用户收藏 |

#### 4.1.3 数据库配置

```yaml
# 开发环境
spring.datasource.url: jdbc:mysql://msdsmysql:3306/msds_dev?useUnicode=true&characterEncoding=utf8mb4&useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true
spring.datasource.username: msds_user
spring.datasource.password: msds_dev_password

# 连接池配置（Druid）
initial-size: 5
min-idle: 5
maxActive: 50
maxWait: 60000
```

### 4.2 前端架构（Ant Design Pro）

#### 4.2.1 路由配置 ([config/routes.ts](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/react-ui/config/routes.ts))

主要路由模块：

| 路由 | 组件 | 说明 |
|------|------|------|
| `/dashboard` | Dashboard | 首页仪表盘 |
| `/msds/main` | Msds/index | MSDS管理 |
| `/msds/analytics` | Analytics/DataReport | 数据分析报告 |
| `/msds/search` | Msds/IntelligentSearch | 智能搜索 |
| `/msds/preview` | Msds/Preview | MSDS预览 |
| `/msds/detail/:id` | Msds/Detail | MSDS详情 |
| `/system/*` | System/* | 系统管理 |
| `/workflow/*` | Workflow/* | 工作流 |
| `/monitor/*` | Monitor/* | 系统监控 |
| `/tool/*` | Tool/* | 开发工具 |

#### 4.2.2 服务层结构 ([src/services/](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/react-ui/src/services/))

```
services/
├── msds/           # MSDS业务API
│   ├── search.ts   # 搜索相关
│   ├── index.ts    # MSDS主接口
│   ├── faq.ts      # FAQ接口
│   └── ...
├── system/         # 系统管理API
├── monitor/        # 监控API
└── swagger/        # Swagger接口
```

#### 4.2.3 类型定义 ([src/types/](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/msdsPC/ruoyi-MsdsPc-react/react-ui/src/types/))

- `msds/index.d.ts` - MSDS业务类型
- `system/*.d.ts` - 系统管理类型
- `monitor/*.d.ts` - 监控类型

### 4.3 微信小程序架构

#### 4.3.1 项目配置 ([manifest.json](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/manifest.json))

```json
{
  "name": "MSDS安全智库网",
  "appid": "__UNI__25A9D80",
  "versionName": "1.2.0",
  "versionCode": "100",
  "mp-weixin": {
    "appid": "wx4929a8cceb740827"
  }
}
```

#### 4.3.2 页面结构

```
pages/
├── index.vue           # 首页
├── detail/index.vue    # 详情页
├── document/detail.vue # 文档详情
├── favorites/index.vue # 收藏页
└── login.vue           # 登录页
```

#### 4.3.3 API接口 ([api/](file:///d:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/api/))

- `msds/msds.js` - MSDS相关接口
- `system/*.js` - 系统接口
- `login.js` - 登录接口

---

## 5. 总结

### 5.1 架构优势

1. **成熟稳定**: 基于RuoYi 3.8.8框架，Spring Boot 3.3.0生态
2. **容器化部署**: Docker Compose编排，一键启动开发/生产环境
3. **前后端分离**: React 18 + Spring Boot，职责清晰
4. **多端支持**: PC Web + 微信小程序，覆盖主要使用场景
5. **CI/CD自动化**: GitHub Actions实现自动化构建和部署
6. **完善的文档**: 技术架构文档、部署文档、API文档齐全

### 5.2 关键技术决策

| 决策 | 选择 | 理由 |
|------|------|------|
| 基础框架 | RuoYi | 成熟的权限管理系统，开箱即用 |
| 前端框架 | Ant Design Pro | 企业级中后台解决方案 |
| 移动端 | UniApp | 一套代码多端运行，降低维护成本 |
| 数据库 | MySQL 8.0 | 成熟稳定，团队熟悉 |
| 缓存 | Redis | 会话存储、热点数据缓存 |
| 部署 | Docker Compose | 简化部署流程，环境一致性 |

### 5.3 部署架构图

```
┌─────────────────────────────────────────────────────────────┐
│                        用户层                                │
├─────────────────────────────────────────────────────────────┤
│  微信小程序           │         Web管理后台                │
│  (UniApp)            │    (React + Ant Design)           │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                      网关层 (Nginx)                          │
│  - SSL终端 (443)            - 静态资源服务                   │
│  - 反向代理 (80)            - 负载均衡                       │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                      应用层 (Docker)                         │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│  │  Frontend   │  │   Backend   │  │    MySQL    │         │
│  │  (React)    │  │(Spring Boot)│  │   (8.0.42)  │         │
│  │  :8000      │  │   :8080     │  │   :3306     │         │
│  └─────────────┘  └─────────────┘  └─────────────┘         │
│  ┌─────────────┐                                            │
│  │    Redis    │                                            │
│  │   (Cache)   │                                            │
│  │   :6379     │                                            │
│  └─────────────┘                                            │
└─────────────────────────────────────────────────────────────┘
```

该架构设计充分考虑了MSDS实验室管理系统的业务特点，提供了完整的化学品安全数据管理解决方案，同时保证了系统的可扩展性、可维护性和安全性。

基于对MSDS项目的深入分析，我为您整理了一份全面的**Skills、工作流和MCP推荐清单**：

---

## 一、推荐使用的 Skills

### 1. 项目专属 Skills（已可用）

| Skill | 用途 | 适用场景 |
|-------|------|----------|
| **msds-fullstack-developer** | MSDS系统全栈开发 | PC端React+Spring Boot开发、容器化开发工作流 |
| **ruoyi-vue-expert** | RuoYi框架开发 | 基于RuoYi-Vue的后端功能开发、权限管理、代码生成 |
| **uniapp-mobile-engineer** | 移动端开发 | 微信小程序功能开发、API对接、跨平台适配 |

### 2. 推荐新增的 Skills

| Skill | 推荐理由 | 使用场景 |
|-------|----------|----------|
| **database-expert** | 项目使用MySQL 8.0 + MyBatis Plus | 数据库设计优化、慢查询分析、数据迁移 |
| **api-debug-tester** | 前后端分离架构，需要频繁调试API | 接口调试、性能测试、认证问题排查 |
| **docker-deployment-expert** | 项目完全容器化部署 | Docker Compose编排、容器优化、生产部署 |
| **security-architect** | MSDS涉及化学品安全数据，需严格权限控制 | JWT认证、权限设计、数据安全 |
| **performance-optimizer** | 需要处理大量MSDS文档数据 | 系统性能调优、数据库优化、缓存策略 |
| **testing-validation-expert** | 要求70%测试覆盖率 | 单元测试、集成测试、测试用例生成 |
| **documentation-architect** | 项目文档体系庞大 | 技术文档整理、API文档维护、知识库建设 |

---

## 二、推荐的工作流（Workflow）

### 1. 开发工作流

```
需求分析 → 技术设计 → 编码实现 → 本地测试 → 容器验证 → 代码审查 → 合并部署
    ↓           ↓           ↓           ↓           ↓           ↓           ↓
  PRD文档   架构设计    Skill辅助    单元测试   Docker测试   PR Review   CI/CD
```

**关键节点工具：**
- **需求分析**：使用 `requirements-analyst` 分解需求
- **技术设计**：使用 `architecture-designer` 设计模块交互
- **编码实现**：使用 `msds-fullstack-developer` 或 `ruoyi-vue-expert`
- **代码审查**：使用 `code-reviewer` 进行自动化审查

### 2. MSDS数据处理工作流

```
PDF导入 → 格式转换 → 数据解析 → 质量检查 → 数据入库 → 索引构建 → 搜索服务
    ↓         ↓          ↓          ↓          ↓          ↓          ↓
  上传文件  pdf2xml    字段映射    数据验证   MySQL     Elasticsearch  智能搜索
```

**关键工具：**
- **PDF转换**：项目已有的 `pdf2xml` 工具
- **数据清洗**：使用 `data-cleaning-expert`
- **质量检查**：使用 `testing-validation-expert`

### 3. 部署运维工作流

```
代码提交 → 自动构建 → 镜像打包 → 测试部署 → 生产发布 → 监控告警 → 日志分析
    ↓         ↓          ↓          ↓          ↓          ↓          ↓
 Git Push  GitHub    Docker     Staging    Production  DevOps     System
           Actions    Build      Env        Env         Monitor    Tuning
```

---

## 三、推荐的 MCP 工具组合

### 1. 当前项目已配置的 MCP

根据项目规则文档，您已经可以使用：

| MCP 类别 | 工具 | 用途 |
|----------|------|------|
| **容器管理** | Docker | 容器创建、部署、日志查看 |
| **项目管理** | ClickUp | 任务创建、进度跟踪、工时记录 |
| **文件系统** | File System | 文件读写、目录管理 |
| **浏览器自动化** | Hyperbrowser | 网页抓取、数据提取 |
| **UI组件** | shadcn-ui | 组件库搜索、示例获取 |

### 2. 推荐新增的 MCP

| MCP | 用途 | 使用场景 |
|-----|------|----------|
| **Git/GitHub** | 代码版本管理 | 自动提交、PR创建、代码审查 |
| **MySQL** | 数据库操作 | 查询执行、Schema管理、数据导入导出 |
| **Redis** | 缓存管理 | 缓存查看、Session管理、性能监控 |
| **Nginx** | 反向代理配置 | 配置文件管理、SSL证书、路由规则 |
| **Jenkins/GitHub Actions** | CI/CD流水线 | 构建触发、部署状态、日志查看 |
| **Prometheus/Grafana** | 监控告警 | 指标查询、告警配置、Dashboard查看 |
| **Elasticsearch** | 搜索引擎 | MSDS全文检索、索引管理、查询优化 |

---

## 四、实用工具组合建议

### 场景1：新功能开发（PC端）

```
1. requirements-analyzer → 分解需求
2. architecture-designer → 设计技术方案
3. msds-fullstack-developer → 实现前后端代码
4. database-expert → 设计数据库表结构
5. testing-validation-expert → 生成测试用例
6. api-debug-tester → 调试接口
7. code-reviewer → 代码审查
```

### 场景2：性能优化

```
1. performance-optimizer → 分析性能瓶颈
2. database-expert → 优化SQL查询
3. system-tuning-master → 系统级调优
4. devops-monitor → 监控优化效果
```

### 场景3：生产问题排查

```
1. troubleshooting-expert → 定位问题
2. debugging-expert → 深度调试
3. devops-monitor → 查看监控指标
4. database-expert → 检查数据库状态
```

### 场景4：MSDS文档处理

```
1. data-cleaning-expert → 清洗PDF数据
2. msds-completion-expert → 补全缺失信息（已有XML文件）
3. testing-validation-expert → 验证数据质量
4. database-expert → 批量导入数据库
```

---

## 五、项目特定的最佳实践

### 1. 容器开发规范

```yaml
# 使用 Docker MCP 管理开发环境
- 本地编辑代码（Windows + Trae）
- 容器内编译运行（Docker）
- 结果查看在本地浏览器
```

### 2. 代码质量保证

```yaml
# 强制检查清单
- ESLint + Prettier（前端）
- JaCoCo 70%覆盖率（后端）
- Husky + lint-staged（提交前检查）
- 代码审查（PR必须）
```

### 3. 数据库开发规范

```yaml
# MySQL 8.0 最佳实践
- 使用连接池（Druid）
- 索引优化（EXPLAIN分析）
- 分页查询（大数据量）
- 事务管理（Spring @Transactional）
```

---

## 六、总结建议

| 优先级 | 建议 | 预期收益 |
|--------|------|----------|
| **P0** | 启用 `database-expert` + `api-debug-tester` | 提升开发效率，快速定位问题 |
| **P1** | 配置 MySQL + Redis MCP | 直接操作数据库和缓存 |
| **P2** | 启用 `security-architect` | 加强系统安全性 |
| **P3** | 配置监控告警 MCP | 实时掌握系统状态 |
| **P4** | 启用 `performance-optimizer` | 持续性能优化 |

您希望我帮您配置其中哪些工具或工作流吗？