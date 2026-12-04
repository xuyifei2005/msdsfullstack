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

