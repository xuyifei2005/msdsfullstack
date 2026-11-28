import io
BT = chr(96)
p = 'CLAUDE.md'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(13) + chr(10)

block = '''### 危化品标签 · P1+-b 企业档案 + P2 PDF 归档（2026-11-28）

**P1+-b 企业档案（解除 §4.2.8 / §4.2.9 打印阻断）**

- 新表 @@msds_label_supplier@@（单位名称唯一 + 简称 + 地址/邮编/电话/应急咨询电话 + @@is_default@@ 兜底 + @@is_active@@），菜单 2310「企业档案」（路由 @@/label/supplier@@）。
- 回填算法 @@MsdsLabelSupplierServiceImpl#backfillToMsds@@：游标扫全表 → 精确名 → 简称包含 → 默认档案兜底。
- **只填占位值**（无资料/未登记/不详/暂无/待补充/未知/n-a/na/null/无/--/-），已有真实值一律不覆盖；**不在标签上编造未登记的企业信息**。
- §4.2.8 四项（名称/地址/邮编/电话）+ §4.2.9 一项（应急咨询电话）全部是打印阻断项；未匹配到档案的化学品继续阻断（正确行为，须人工补录）。

**P2 PDF 归档 / 批量拼版 / 自实现二维码**

- @@MsdsLabelPdfServiceImpl@@（PDFBox 2.0.29，ruoyi-system 已声明依赖）：页 = 标签尺寸，边框外 ≥3mm、边框 1mm，象形图 ≥15mm 居右，警示词三色（危险 #c00000 / 警告 #e36c0a / 注意 #1b4f8c），正文 7.1→5.0pt 自适应降级。
- **容器无任何 CJK 字体**（只有 DejaVu）→ 必须自带字体：内嵌 Noto Sans SC（OFL 1.1）静态 TTF（@@ruoyi-system/src/main/resources/fonts/@@），PDFBox 运行时子集内嵌；不依赖系统字体。
- **PDFBox 不能渲染 SVG** → 象形图改用 Commons 渲染的 UNECE 官方 SVG 位图（@@resources/ghs/GHSxx.png@@，1280px），仍是法规原图，不是自绘。
- **二维码自实现** @@QrCodeEncoder@@（ISO/IEC 18004，零第三方依赖）：字节模式 + UTF-8 ECI、版本 1~40 自动选择、GF(256) Reed-Solomon、8 掩码择优、格式/版本 BCH；PDF 内以矢量方块绘制。
- 归档表 @@msds_label_pdf_archive@@（文件落 @@ruoyi.profile/msds/label/pdf/{yyyyMM}/@@，带 SHA-256），菜单 2315「标签PDF归档」（路由 @@/label/pdf@@）。
- 拼版两种模式：@@a4@@（A4 自动行列排布）、@@roll@@（卷标连续纸，页宽 = 标签宽）。
- PDF 接口与前端打印按钮**同样受合规阻断**，仅显式 @@warnConfirmed=true@@ 才允许带警示输出。

**本轮踩坑（别再踩）**

1. **PDFBox 2.x 与 3.x API 不同**：@@setColor@@ 已删 → 用 @@setNonStrokingColor@@ / @@setStrokingColor@@；@@PDImageXObject.createFromByteArray@@ 只有 @@(doc, byte[], name)@@ 三参版（没有 InputStream 版）；@@PDPageContentStream@@ 的 addRect/fill/stroke/setFont 与 @@PDFont.getStringWidth@@ **都抛 IOException**，必须 @@throws IOException@@ 或 try-catch。
2. **前端源文件整文件覆盖会截断**：只写「尾部片段」再 write 回去会把文件前半截丢掉；且 CRLF 会被写成 LF。改前端 TS 用 Python 以 @@newline=''@@ 读写，或用 @@tools.edit@@ 精确替换。
3. **RS 分块表不要手打**：ISO 18004 表 13-22 的「每块总码字数/数据码字数」用 @@qrcode.base.rs_blocks@@ 生成后注入 Java 常量，避免手抄错。
4. **二维码交叉校验别拿矩阵逐位比对**：segno 会做模式优化（numeric/alphanumeric）与 padding 差异，比对必然不等。正确做法是**独立解码器解回来**：@@pip install zxing-cpp@@，矩阵渲染成 PNG 后解码比对原文（本轮 9/9 通过，含中文 UTF-8、v26 两组分块、v7+ 版本信息、8 种掩码）。
5. **Windows 容器无外网**：容器内 @@curl github.com@@ 超时；但宿主机可通 @@upload.wikimedia.org@@ / @@cdn.jsdelivr.net@@ / @@pypi.org@@ → 资源在**宿主机**下载后 @@docker cp@@ 进容器。
'''

anchor = '### Port Mappings'
assert anchor in s, 'anchor missing'
block = block.replace(chr(10), NL)
s = s.replace(anchor, block + NL + anchor, 1)
s = s.replace('@@', BT)
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('CLAUDE_UPDATED len=', len(s))
