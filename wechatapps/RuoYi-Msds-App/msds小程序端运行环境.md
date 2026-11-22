# MSDS小程序端运行环境配置指南
定位：




## 环境概述

本指南详细说明了在Windows环境下编译和运行MSDS微信小程序端所需的所有环境和工具配置。

**项目路径**: `d:\XUYIFEI\XUPROJECTS\msdsfullstack\wechatapps\RuoYi-Msds-App`
**技术栈**: UniApp + Vue2 + uView UI + 微信小程序原生API

## 1. 开发环境要求

### 1.1 系统环境

- **操作系统**: Windows 10/11 (推荐64位)
- **Node.js**: 14.x 或 16.x LTS版本------->具体那个版本？||这里再尝试下使用18.20.0版本编译！
- **npm**: 6.x 或 7.x
- **Git**: 2.x 及以上版本

### 1.2 核心开发工具

#### 必需工具

1. **HBuilderX** (官方推荐IDE)

   - 版本: 3.6.4 或最新版本
   - 下载地址: https://www.dcloud.io/hbuilderx.html
   - 作用: UniApp项目开发、编译、调试、打包
2. **微信开发者工具**

   - 版本: 最新稳定版
   - 下载地址: https://developers.weixin.qq.com/miniprogram/dev/devtools/download.html
   - 作用: 微信小程序预览、调试、上传
3. **Visual Studio Code** (可选)

   - 版本: 最新版
   - 作用: 代码编辑、Git版本控制

### 1.3 依赖管理工具

- **npm**: Node.js自带包管理器
- **yarn**: 可选的替代方案
- **cnpm**: 淘宝镜像源，国内用户推荐

## 2. 环境安装与配置

### 2.1 Node.js安装

#### 安装步骤

1. 访问 https://nodejs.org/
2. 下载LTS版本 (推荐16.x)
3. 运行安装程序，选择默认配置
4. 验证安装:
   ```bash
   node --version
   npm --version
   ```

#### 配置淘宝镜像源

```bash
# 设置npm淘宝镜像
npm config set registry https://registry.npmmirror.com

# 安装cnpm
npm install -g cnpm --registry=https://registry.npmmirror.com
```

### 2.2 HBuilderX安装配置

#### 安装步骤

1. 下载HBuilderX安装包
2. 解压到指定目录 (建议: D:\HBuilderX)
3. 首次启动配置:
   - 设置主题和字体
   - 配置Node.js路径
   - 安装常用插件

#### 必要插件安装

- **uni-app编译器**: 内置
- **微信小程序工具**: 内置
- **Git插件**: 用于版本控制
- **ESLint**: 代码规范检查

### 2.3 微信开发者工具配置

#### 安装步骤

1. 下载稳定版安装包
2. 安装到指定目录
3. 首次启动配置:
   - 登录微信开发者账号
   - 设置项目目录
   - 配置AppID: `wx4929a8cceb740827`

#### 开发设置

- **调试基础库**: 2.19.4 或更高版本
- **上传设置**: 开启代码压缩
- **网络设置**: 配置合法域名白名单

## 3. 项目依赖安装

### 3.1 项目级依赖

#### 进入项目目录

```bash
cd d:\XUYIFEI\XUPROJECTS\msdsfullstack\wechatapps\RuoYi-Msds-App
```

#### 安装npm依赖

```bash
# 安装项目依赖
npm install

# 或使用cnpm加速
npm install --registry=https://registry.npmmirror.com
```

#### 项目当前依赖

- **uview-ui**: ^2.0.38 (UI组件库)
- **uni_modules**: 官方组件库 (已内置)

### 3.2 uni_modules组件

项目已内置以下uni_modules组件:

- uni-badge, uni-breadcrumb, uni-calendar, uni-card, uni-collapse
- uni-combox, uni-countdown, uni-data-checkbox, uni-data-picker
- uni-data-select, uni-dateformat, uni-datetime-picker, uni-drawer
- uni-easyinput, uni-fab, uni-fav, uni-file-picker, uni-forms
- uni-goods-nav, uni-grid, uni-group, uni-icons, uni-indexed-list
- uni-link, uni-list, uni-load-more, uni-nav-bar, uni-notice-bar
- uni-number-box, uni-pagination, uni-popup, uni-rate, uni-row
- uni-scss, uni-search-bar, uni-segmented-control, uni-steps
- uni-swipe-action, uni-swiper-dot, uni-table, uni-tag, uni-title
- uni-tooltip, uni-transition

## 4. 开发环境配置

### 4.1 微信小程序配置

#### manifest.json关键配置

```json
{
  "mp-weixin": {
    "appid": "wx4929a8cceb740827",
    "setting": {
      "urlCheck": false,
      "es6": false,
      "minified": true,
      "postcss": true
    },
    "optimization": {
      "subPackages": true
    },
    "usingComponents": true
  }
}
```

#### 合法域名配置

> 开发/局域网自测阶段**不需要**在微信公众平台配域名：`manifest.json` 里
> `mp-weixin.setting.urlCheck = false`，微信开发者工具勾选「不校验合法域名…」后，
> 明文 HTTP 的局域网地址即可真机调试。只有「上传/正式发布」才必须配 HTTPS 域名。

正式发布时在微信公众平台配置以下域名:

- API接口域名: `https://flymsds.cn` (生产)
- 图片资源域名: `https://flymsds.cn` (生产)

局域网自测地址（开发期，实测有效）:

- PC 端开发者工具: `http://localhost:18081`
- 手机真机（同 Wi-Fi）: `http://192.168.1.215:18081`
- Nginx 备用入口: `http://192.168.1.215:180/prod-api`

### 4.2 项目配置文件

#### config.js配置

实际生效的文件是 `wechatapps/RuoYi-Msds-App/config.js`。`baseUrlList` 会**按顺序探测**，
第一个能连通 `/captchaImage` 的地址会被记住（缓存在 storage 的 `baseUrl` 键）：

```javascript
module.exports = {
  baseUrlList: [
    'http://192.168.1.215:18081',        // ① 手机真机（与电脑同一 Wi-Fi）
    'http://localhost:18081',            // ② PC 端开发者工具 / 模拟器
    'http://192.168.1.215:180/prod-api'  // ③ Nginx 统一入口备用
  ],
  baseUrl: '',   // 留空 = 走上面的自动探测
  // ...
}
```

> 换了 Wi-Fi / IP 变了以后，务必在小程序里点
> 「我的 → 设置 → 网络 → 自动探测最佳地址」清掉旧缓存，否则仍会连上次记住的地址。

#### 环境变量配置

> 本项目**未使用** `.env` 机制，后端地址统一在 `config.js` 的 `baseUrlList` 里配置，
> 改完重新编译即可生效。

## 5. 编译运行流程

### 5.1 HBuilderX编译运行

#### 微信小程序编译步骤

1. 打开HBuilderX
2. 导入项目: `文件 -> 导入 -> 从本地目录导入`
3. 选择项目路径: `d:\XUYIFEI\XUPROJECTS\msdsfullstack\wechatapps\RuoYi-Msds-App`
4. 点击菜单: `运行 -> 运行到小程序模拟器 -> 微信小程序开发者工具`
5. 等待编译完成，自动打开微信开发者工具

#### 真机调试步骤

1. 手机连接电脑
2. 打开微信开发者工具
3. 点击 `预览`按钮生成二维码
4. 使用微信扫描二维码进行真机预览

### 5.2 命令行编译 (可选)

#### 安装uni-app CLI工具

```bash
npm install -g @dcloudio/uni-cli
```

#### 微信小程序编译命令

```bash
# 开发环境编译
npm run dev:mp-weixin

# 生产环境编译
npm run build:mp-weixin
```

#### H5环境编译命令

```bash
# 开发环境
npm run dev:h5

# 生产环境
npm run build:h5
```

## 6. 调试工具使用

### 6.1 HBuilderX调试功能

#### 控制台调试

- **运行日志**: 查看编译日志和运行日志
- **错误提示**: 实时显示语法错误和运行时错误
- **性能监控**: 查看页面渲染性能

#### 断点调试

1. 在代码中设置断点
2. 启动调试模式
3. 查看变量值和执行流程

### 6.2 微信开发者工具调试

#### 调试面板功能

- **Console**: JavaScript控制台调试
- **Sources**: 源码调试和断点设置
- **Network**: 网络请求监控和分析
- **Storage**: 本地存储数据查看
- **AppData**: 页面数据实时查看

#### 性能分析工具

- **启动性能**: 分析小程序启动耗时
- **渲染性能**: 分析页面渲染性能瓶颈
- **内存占用**: 监控内存使用情况

## 7. 常见问题解决

### 7.1 环境配置问题

#### Node.js版本兼容性问题

```bash
# 使用nvm管理Node.js版本
nvm install 16.14.0
nvm use 16.14.0

# 验证版本
node --version  # 应该显示 v16.14.0
```

#### npm权限问题 (Windows)

```bash
# 以管理员身份运行命令提示符
npm config set cache C:\npm-cache --global
npm config set prefix C:\npm-global --global

# 配置环境变量
# 将 C:\npm-global 添加到系统PATH
```

### 7.2 编译错误解决

#### 组件未找到错误

```bash
# 重新安装所有依赖
rm -rf node_modules package-lock.json
npm install

# 重新安装uni_modules
npm run dev:mp-weixin
```

#### 样式编译错误

```bash
# 检查sass-loader版本兼容性
npm install sass-loader@10.1.1 --save-dev
npm install node-sass@6.0.1 --save-dev
```

### 7.3 运行时错误排查

#### 网络请求失败问题

- 检查合法域名配置是否正确
- 检查网络连接是否正常
- 检查SSL证书配置是否有效

#### 本地存储问题排查

```javascript
// 检查存储权限
wx.getSetting({
  success: (res) => {
    console.log('权限设置:', res.authSetting)
  }
})

// 检查存储空间
wx.getStorageInfo({
  success: (res) => {
    console.log('存储信息:', res)
  }
})
```

## 8. 性能优化建议

### 8.1 开发环境优化

#### 编译速度优化

- 使用SSD固态硬盘
- 增加Node.js内存限制: `node --max-old-space-size=4096`
- 配置npm缓存目录到快速磁盘

#### 热更新优化

- 启用HBuilderX热更新功能
- 减少文件监听范围
- 优化webpack配置

### 8.2 生产环境优化

#### 包体积优化

- 开启代码压缩和混淆
- 使用分包加载策略
- 图片资源压缩和WebP格式

#### 启动速度优化

- 减少首屏渲染内容
- 使用懒加载和按需加载
- 优化网络请求策略

## 9. 版本管理与协作

### 9.1 Git配置

```bash
# 初始化Git仓库
git init

# 配置用户信息
git config user.name "Your Name"
git config user.email "your.email@example.com"

# 添加远程仓库
git remote add origin https://gitee.com/your-repo/msds-app.git

# 创建.gitignore文件
echo "unpackage/" >> .gitignore
echo "node_modules/" >> .gitignore
```

### 9.2 分支管理策略

```bash
# 创建功能开发分支
git checkout -b feature/user-management

# 创建发布分支
git checkout -b release/v1.2.0

# 合并到主分支
git checkout master
git merge feature/user-management
```

## 10. 部署发布流程

### 10.1 微信小程序发布流程

1. **代码审查**: 团队内部代码review
2. **版本号更新**: 更新manifest.json中的版本信息
3. **上传代码**: 通过微信开发者工具上传
4. **提交审核**: 在微信公众平台提交审核
5. **发布上线**: 审核通过后正式发布

### 10.2 版本号管理规范

```json
{
  "versionName": "1.2.0",
  "versionCode": 100,
  "description": "安全智库小程序端"
}
```

## 11. 开发工具推荐

### 11.1 必备开发工具

- **HBuilderX**: 3.6.4+ (官方IDE)
- **微信开发者工具**: 最新稳定版
- **Chrome浏览器**: 最新版 (H5调试)
- **Git**: 2.x+ (版本控制)

### 11.2 辅助开发工具

- **Visual Studio Code**: 代码编辑和Git管理
- **Postman**: API接口测试
- **Charles**: 网络抓包分析
- **Photoshop**: 图片资源处理
- **微信开发者工具真机调试**: 真机测试

## 12. 技术支持与文档

### 12.1 官方技术文档

- **UniApp官方文档**: https://uniapp.dcloud.io/
- **uView UI组件库**: https://uviewui.com/
- **微信小程序官方文档**: https://developers.weixin.qq.com/miniprogram/dev/
- **微信开发者工具文档**: https://developers.weixin.qq.com/miniprogram/dev/devtools/

### 12.2 社区支持渠道

- **DCloud问答社区**: https://ask.dcloud.net.cn/
- **GitHub Issues**: 项目问题跟踪
- **微信开发者社区**: https://developers.weixin.qq.com/community/
- **技术交流群**: MSDS小程序开发交流群

### 12.3 常用命令速查

```bash
# 项目初始化
npm install

# 微信小程序开发
npm run dev:mp-weixin

# 微信小程序生产
npm run build:mp-weixin

# H5开发
npm run dev:h5

# H5生产
npm run build:h5

# 代码格式化
npm run lint:fix
```

---

## 13. 手机端局域网真机调试（2026-11-22 实测）

### 13.1 一键体检

在仓库根目录执行（只读体检，不改系统设置）:

```powershell
powershell -ExecutionPolicy Bypass -File .\msdsdocker\lan-mobile-access.ps1
```

脚本会依次输出：本机局域网 IP、`msdsbackend` 容器与端口发布状态、
经局域网 IP 访问 `/captchaImage` 的自测结果、Windows 防火墙三档 profile 的开关状态。

需要放行防火墙端口时（防火墙当前是 Public 且已启用才需要），**以管理员身份**加参数运行:

```powershell
powershell -ExecutionPolicy Bypass -File .\msdsdocker\lan-mobile-access.ps1 -OpenFirewall
```

### 13.2 链路说明

```
手机微信小程序
   │  http://192.168.1.215:18081
   ▼
宿主机 0.0.0.0:18081  ← docker-compose: "18081:8080"
   ▼
msdsbackend 容器 8080 (Spring Boot, SPRING_PROFILES_ACTIVE=dev)
```

`msdsbackend` 的 ports 已是 `18081:8080`（绑定 0.0.0.0），Windows 防火墙三个 profile
当前均为 `Enabled=False`，因此**不需要**额外加规则，局域网直接可达。

备用入口：`msdsnginx` 的 `180 -> 80`，`location /prod-api/` 反代后端，
所以 `http://192.168.1.215:180/prod-api` 可作为第二候选（同样返回 200）。

### 13.3 手机侧操作步骤

1. 手机连**与电脑相同**的 Wi-Fi（访客网络 / 移动数据不行，路由器若开了 AP 隔离也会断）。
2. 手机浏览器打开 `http://192.168.1.215:18081/captchaImage`，
   能看到 `{"code":200,...}` 说明链路通了；打不开先在电脑上跑体检脚本。
3. 微信开发者工具 → 详情 → 本地设置 → 勾选
   **「不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书」**。
   `manifest.json` 的 `mp-weixin.setting.urlCheck` 已是 `false`，HBuilderX 编译时会写进
   生成的 `project.config.json`；若报「不在合法域名列表中」，删掉
   `unpackage/dist/dev/mp-weixin` 重新编译。
4. HBuilderX → 运行 → 运行到小程序模拟器 → 微信开发者工具 → 预览 / 真机调试扫码。
5. 小程序内「我的 → 设置 → 网络」确认「当前后端地址」是 `http://192.168.1.215:18081`，
   不对就点「自动探测最佳地址」或用「自定义后端地址」手填。

### 13.4 常见坑

| 现象 | 原因 | 处理 |
|------|------|------|
| 手机上一直「后端接口连接异常」 | 走了 `localhost:18081`（手机自己的回环） | 点「自动探测最佳地址」；确认 config.js 第 ① 条是局域网 IP |
| 改了 config.js 但行为没变 | `baseUrl` 被缓存在 storage | 设置页点「自动探测最佳地址」清除缓存 |
| 「不在以下 request 合法域名列表中」 | `urlCheck` 没生效 | 勾选开发者工具「不校验合法域名…」；或删 `unpackage` 重编译 |
| 手机浏览器也打不开 | 路由器 AP 隔离 / 手机用了不同 Wi-Fi | 换到同一网段；或用 USB + `adb reverse` 走端口转发 |
| 电脑 IP 变了 | DHCP 重新分配 | 路由器上做 IP 保留；或改 config.js 后重编译 |

---

**文档版本**: v2.1
**最后更新**: 2026年11月
**维护者**: MSDS移动端开发团队
**更新频率**: 每两周更新一次
