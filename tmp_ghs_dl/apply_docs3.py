import io, os

BASE = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack"
SNIP = os.path.join(BASE, "tmp_ghs_dl")
PRD  = os.path.join(BASE, "aboutproject", "PRD", "PRD_危化品标签打印模块.md")
IDX  = os.path.join(BASE, "aboutproject", "PRD", "PRD.md")
CL   = os.path.join(BASE, "CLAUDE.md")
BT   = chr(96)

def read(p):
    return io.open(p, encoding="utf-8", newline="").read()

def write(p, s):
    with io.open(p, "w", encoding="utf-8", newline="") as fh:
        fh.write(s)

def snip(n):
    return read(os.path.join(SNIP, n)).rstrip("\n").replace("@BT@", BT)

t = read(PRD)
applied = []

def rep(old, new, tag):
    global t
    old = old.replace("@BT@", BT)
    if old not in t:
        print("!! ANCHOR NOT FOUND:", tag)
        return
    t = t.replace(old, new, 1)
    applied.append(tag)

rep("| 版本 | v1.7（新增：企业档案「待补录」不阻断打印 —— 合规三态 missing / warnings / pending + 缺项印「（待补录）」） |",
    "| 版本 | v1.8（新增：上游脱敏占位值识别 —— 企业档案五项命中脱敏值即按未登记处理，印「（待补录）」而非假值） |", "header-version")

rep("缺项处显式印「（待补录）」，真正的法规要素（象形图、危险性说明、警示词等）缺失仍照常阻断 |",
    snip("prd_hdr_status.md"), "header-status")

rep("| **上游数据集自带的脱敏占位值** | **37** | 照实印出（见下） |",
    "| **上游数据集自带的脱敏占位值** | **37** | **v1.8 起识别为占位 → 五项全落 @BT@pending@BT@，印「（待补录）」** |", "572-table")

rep("> ⚠️ 业务风险：这些是**脱敏占位**而非真实联系方式，印到实物标签上等于印了假地址与假应急电话。整改路径：在「企业档案」页维护真实企业信息后，用 @BT@PUT /system/msds/label/supplier/msds/{msdsId}@BT@ 对这 37 条**逐条覆盖**（批量回填只补占位值，不会覆盖这批已有值）；覆盖后标签自动印出真实值，不再出现上游占位内容。",
    "> ⚠️ 业务风险：这些是**脱敏占位**而非真实联系方式，印到实物标签上等于印了假地址与假应急电话。**v1.8 起已由代码识别并拦截**（见 §5.7.3），标签改印「（待补录）」；整改路径：企业档案页维护真实企业信息后，走 @BT@POST /system/msds/label/supplier/backfill@BT@（批量）或 @BT@PUT /system/msds/label/supplier/msds/{msdsId}@BT@（单条）覆盖，覆盖后标签自动印出真实值。", "572-note")

rep("\n\n### 5.8", "\n\n" + snip("prd_573.md") + "\n\n### 5.8", "573-insert")
rep("\n\n---\n\n## 14. 验收口径", snip("prd_p1pf.md").rstrip("\n") + "\n\n---\n\n## 14. 验收口径", "p1pf-insert")
rep("\n\n---\n\n## 15. 风险与对策", snip("prd_145.md").rstrip("\n") + "\n\n---\n\n## 15. 风险与对策", "145-insert")

marker = "| 2026-12-01 | v1.7 |"
i = t.index(marker)
j = t.index("\n", i)
t = t[:j+1] + snip("prd_s17_v18.md") + "\n" + t[j+1:]
applied.append("s17-v18")
write(PRD, t)
print("PRD applied:", applied)

# ---- PRD.md ----
t = read(IDX)
marker = "| v1.15 | 2026-12-01 | AI PM |"
i = t.index(marker)
j = t.index("\n", i)
t = t[:j+1] + snip("prd_idx_v16.md") + "\n" + t[j+1:]
old_idx = "§5.7.1 企业档案「待补录」不阻断打印口径（三态 missing/warnings/pending）"
new_idx = "§5.7.1 企业档案「待补录」不阻断打印口径（三态 missing/warnings/pending）；§5.7.3 上游脱敏占位值识别"
if old_idx in t:
    t = t.replace(old_idx, new_idx, 1)
    print("PRD.md index updated")
else:
    print("!! PRD.md index anchor missing")
write(IDX, t)
print("PRD.md ok")

# ---- CLAUDE.md ----
c = read(CL)
anchor = "### Port Mappings"
assert anchor in c
c = c.replace(anchor, snip("claude_scrub.md") + anchor, 1)
write(CL, c)
print("CLAUDE.md ok")
