import io, os, sys

BASE = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack"
PRD  = os.path.join(BASE, "aboutproject", "PRD", "PRD_危化品标签打印模块.md")
SNIP = os.path.join(BASE, "tmp_ghs_dl")

def read(p):
    return io.open(p, encoding="utf-8", newline="").read()

def write(p, s):
    with io.open(p, "w", encoding="utf-8", newline="") as fh:
        fh.write(s)

txt = read(PRD)
applied = []

def rep(old, new, tag):
    global txt
    if old not in txt:
        print("!! ANCHOR NOT FOUND:", tag)
        return
    txt = txt.replace(old, new, 1)
    applied.append(tag)

# 1) §5.7.1 + §5.7.2  -> insert before "### 5.8"
rep("\n\n### 5.8", "\n\n" + read(os.path.join(SNIP, "prd_571.md")).rstrip("\n") + "\n\n### 5.8", "5.7.1/5.7.2")

# 2) §8.3 compliance: missing 增加 detail
rep('    "missing": [{"element":"危险性说明","clause":"4.2.3","blocking":true}],',
    '    "missing": [{"element":"危险性说明","clause":"4.2.3","blocking":true,"detail":"..."}],',
    "8.3 missing.detail")

# 3) §8.3 compliance: 增加 pending
rep('    "warnings": [{"element":"禁用灭火剂","clause":"4.2.5","blocking":false}]\n  }',
    '    "warnings": [{"element":"禁用灭火剂","clause":"4.2.5","blocking":false}],\n    "pending": [{"element":"生产企业地址","clause":"4.2.8","blocking":false,"detail":"待企业档案补录"}]\n  }',
    "8.3 pending")

# 4) §13 新增 P1+-e -> 插到 "## 14. 验收口径" 之前
rep("\n\n## 14. 验收口径",
    read(os.path.join(SNIP, "prd_p1pe.md")).rstrip("\n") + "\n\n---\n\n## 14. 验收口径",
    "13 P1+-e")

# 5) §14.4 -> 插到 2026-11-28 验收结果 之后
anchor = "**2026-11-28 验收结果**：单张标签 PDF 已实际生成并渲染成位图目视校验——中文（名称/危险性说明/防范措施/生产企业信息）正常显示无乱码，警示词三色正确，象形图为法规原图位图，二维码可被 zxing 独立解码。"
rep(anchor, anchor + "\n" + read(os.path.join(SNIP, "prd_144.md")).rstrip("\n"), "14.4")

# 6) §17 变更记录: 在 v1.5 行后插入 v1.6 / v1.7
marker = "| 2026-11-28 | v1.5 | **P1+-b 企业档案 + P2 PDF**"
rep(marker, marker + "\n" + read(os.path.join(SNIP, "prd_s17.md")).rstrip("\n"), "17 changelog")

write(PRD, txt)
print("APPLIED:", applied)
print("version line:", [l for l in txt.split("\n") if l.startswith("| 版本")][0])
print("headings added:", [l for l in txt.split("\n") if l.startswith("#### 5.7") or l.startswith("### P1+-e") or l.startswith("### 14.4")])
