## 10. 移动端规格（v1.6 细化：手机端「查看标签」只读闭环）

### 10.1 定位与边界

手机端是**标签的查看与核验端**，与 PC 端分工：

| | PC 端（现有） | 手机端（本期新增） |
|---|---|---|
| 角色 | 打印工作台：编辑可编辑区、打印、导出 PDF、归档 | 只读预览：核对标签法定要素是否齐备 |
| 编辑 | 批号/日期/班次/容器编号/附加说明 | 一律只读 |
| 打印/导出 | 浏览器打印 + PDF + 归档 | 不提供（小程序无打印能力，也避免与 PC 抢职责） |
| 权限 | 需 system:msds:label:* BS 权限 | 匿名可读（公开只读接口） |

**关键约束**：移动端**不新建**标签数据源、不落库、不改法规要素，全部走后端同一套装配服务
（IMsdsLabelService），保证「手机看到的 = PC 打印的」。移动端只是把同一份 LabelDTO 用小程序版式渲染出来。

### 10.2 后端：新增移动端公开只读接口

现有 /system/msds/label/** 全部带 @PreAuthorize('system:msds:label:*')，小程序注册用户**没有 BS 菜单权限**，
直接调会 403。因此新增**独立控制器**，类上 @Anonymous，只暴露只读能力：

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | /system/msds/label/public/preview/{msdsId} | 标签预览 DTO（锁定区 + 合规校验），不含可编辑区 |
| GET | /system/msds/label/public/qr/{msdsId}.png | MSDS 二维码 PNG（小程序 image 组件直接渲染） |

- 控制器：MsdsLabelPublicController（ruoyi-admin），类上 @Anonymous，**方法上不加任何 @PreAuthorize**
  （只读接口；写接口不在此处，避免绕过 PC 端的权限与配额体系）。
- **不落库**：移动端调用不得触发规则引擎写库。buildLabel 内部 resolveElement 在要素缺失或规则版本过期时会
  upsertMsdsLabelElement 落库 —— 移动端接口必须走**不落库的装配路径**（见 10.2.1）。
- 二维码 PNG：复用自研 QrCodeEncoder（零第三方依赖），用 BufferedImage + ImageIO 输出 PNG
  （容器内 java.desktop 模块可用，已确认 java.desktop@17.0.15）。内容与 PDF 中的一致：
  sys_config.msds.label.qr.base + msdsId。
- 响应加短缓存（Cache-Control: max-age=300），标签要素随人工修订会变，不做强缓存。

#### 10.2.1 只读装配（不落库）

IMsdsLabelService 增加只读方法，避免匿名请求写库：

    MsdsLabelDTO buildLabelReadOnly(Long msdsId, Long templateId);

实现口径：复用 buildLabel 的全部装配逻辑，唯一差异是 resolveElement 命中「要素缺失或规则版本过期」时
**只推导不 upsert**（结果照样返回给前端，仅不落库）。人工确认过的要素照常优先使用。

### 10.3 象形图资源（PNG，法规原图）

小程序**不支持内联 SVG**（uni-app/微信小程序均不渲染内联 svg 标记），因此象形图必须用 **PNG 静态资源**：

- 路径：wechatapps/RuoYi-Msds-App/static/images/ghs/GHS01.png … GHS09.png
- 来源：**与 PC 端完全同源** —— ruoyi-system/src/main/resources/ghs/GHSxx.png（Commons 渲染的 UNECE 官方位图，
  1280×1280，白底 + 红色菱形边框 + 黑色符号），由 UNECE 官方 EPS 经 Wikimedia Commons 镜像渲染。
- **禁止自绘**：不得用 CSS 画菱形、不得用 uni-icons 代替象形图。来源登记见 react-ui/public/ghs/README.md。
- 体积：单张 33–83 KB，合计约 464 KB；小程序主包限 2 MB。**处理办法**：按需缩放到 256×256
  （Pillow LANCZOS 重采样，仍是同一张官方位图，非重绘），单张降到 10–25 KB，合计约 150 KB。
  小程序 image 组件用 mode="aspectFit" 渲染，视觉无差别。
- 详情页现有的**自绘图标**（ghsIcons computed 用 uni-icons 猜 GHS01/02/05/06/08/09）**不是法定象形图**，
  标签页不得沿用这套猜法 —— 标签页的象形图**只认后端返回的 pictograms[]**（规则引擎 v9 产出，已做配套性保护）。

### 10.4 移动端页面

| 页面 | 路径 | 作用 |
|---|---|---|
| 标签预览 | pages/label/preview | 只读渲染 GB 15258 标签 + 合规提示；支持 ?id=<msdsId> |

- **不新增「标签列表」页**：入口化学品的挑选复用既有检索链路，移动端只做一个「预览」页，职责单一。
- 版式：按 GB 15258-2009 标签要素分区渲染（名称/英文名/分子式 → 象形图（右上，最多 2 个）→ 警示词 →
  危险性说明 → 防范措施 → 灭火 → 编号 → 供应商与应急 → 二维码 + 提示语）。
- **法规区保持 GB 黑白红框**，不套 L2 主题色；页面外壳（导航栏、合规提示条、说明块）沿用 L2「实验室准入证」口径。
- **合规提示必须显式**：
  - compliance.pass === true → 学术蓝「法定要素齐备，可打印」；
  - 否则逐条列出 missing[]（要素名 + 条款号 + 是否阻断）与 warnings[]，明确告知手机端**不可打印**，
    请到 PC 端打印工作台处理。
- **缺项文案**：后端 clean() 已把「无资料/未登记/-」等占位值转 null，前端对 null 显示
  「本档未登记」而不是空白或编造值。

### 10.5 入口

| 入口 | 位置 | 行为 |
|---|---|---|
| 详情页 | pages/detail/index 快捷操作区新增「标签」 | navigateTo('/pages/label/preview?id=' + id) |
| 工作台 | pages/work/index 常用服务新增「标签预览」 | 进入标签预览页（页内选化学品） |

工作台入口的「选化学品」在标签预览页内嵌搜索框实现（复用公共检索接口），路径最短。

### 10.6 二维码在小程序内的展示

- 预览页的二维码用 image 组件，src = <baseUrl>/system/msds/label/public/qr/{id}.png；
- baseUrl 取 @/config 的 baseUrl。**注意**：config.baseUrl 初始为空，由 utils/request.js 的
  ensureBaseUrl() 探测后回填 → 预览页必须**先请求一次接口**再取 baseUrl 拼二维码 URL，
  不能假设它一开始就有值。
- 域名白名单：微信小程序正式发布要求 request 与 downloadFile 域名备案；当前 baseUrlList 已是
  http://192.168.1.215:18081 等内网地址，属**开发/局域网调试**形态，正式上线前需换 HTTPS 正式域名
  并在小程序后台配置 **request + downloadFile** 合法域名（二维码图片走 downloadFile）。

### 10.7 分享与保存

- onShareAppMessage：分享标签预览落地页（/pages/label/preview?id=xxx），标题带化学品名。
- onShareTimeline：同上。
- 「保存到相册」：**本期不做**。小程序 canvas 生成标签长图需要另写一套 canvas 渲染（含中文排版），
  与本期的「只读预览」目标不匹配；且保存相册需 scope.writePhotosAlbum 授权与隐私协议声明。二期再评估。

### 10.8 本期不做（明确边界）

- 不做移动端编辑可编辑区（批号/日期等）→ 编辑在 PC 端。
- 不做移动端打印 / 导出 PDF / 归档 → 在 PC 端。
- 不做移动端保存标签图片到相册。
- 不做移动端保存标签方案（msds_label_design）。
- 不新增任何数据表，不改规则引擎版本，不改 PC 端接口。

### 10.9 验收标准

1. GET /system/msds/label/public/preview/{msdsId} 匿名可访问，返回 LabelDTO，且**不新增** msds_label_element 行。
2. GET /system/msds/label/public/qr/{msdsId}.png 返回合法 PNG，用 zxing-cpp 独立解码得到
   sys_config.msds.label.qr.base + msdsId 的 URL。
3. 9 张象形图 PNG 均在 static/images/ghs/，可被 PIL 打开且含红色边框（红像素占比 > 5%），
   体积合计 < 200 KB。
4. pages/label/preview 页面在 pages.json 注册；详情页与工作台入口可达。
5. 移动端显示的象形图**集合与顺序**与 PC 端同一 msdsId 的标签预览一致（直接比对 pictograms[].code）。
6. 合规不通过时，移动端显式列出缺失项且标注「不可打印」。

---
