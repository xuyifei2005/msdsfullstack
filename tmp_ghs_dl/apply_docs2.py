import io, os

BASE = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack"
SNIP = os.path.join(BASE, "tmp_ghs_dl")
IDX  = os.path.join(BASE, "aboutproject", "PRD", "PRD.md")
CL   = os.path.join(BASE, "CLAUDE.md")

def read(p):
    return io.open(p, encoding="utf-8", newline="").read()

def write(p, s):
    with io.open(p, "w", encoding="utf-8", newline="") as fh:
        fh.write(s)

# ---------- PRD.md ----------
t = read(IDX)
marker = "| v1.14 | 2026-11-28 | AI PM |"
i = t.index(marker)
j = t.index("\n", i)
row = read(os.path.join(SNIP, "prd_index_row.md")).rstrip("\n")
t = t[:j+1] + row + "\n" + t[j+1:]

old_idx = "§10 移动端规格（只读预览页 + 公开只读接口 + 官方象形图 PNG）；P2 PDF 归档与拼版）"
new_idx = "§5.7.1 企业档案「待补录」不阻断打印口径（三态 missing/warnings/pending）；§10 移动端规格（只读预览页 + 公开只读接口 + 官方象形图 PNG）；P2 PDF 归档与拼版）"
if old_idx in t:
    t = t.replace(old_idx, new_idx, 1)
    print("index line updated")
else:
    print("!! index anchor not found")
write(IDX, t)
print("PRD.md ok; last version rows:")
for l in t.split("\n"):
    if l.startswith("| v1.1"):
        print("   ", l[:110])

# ---------- CLAUDE.md ----------
c = read(CL)
anchor = "### Port Mappings"
assert anchor in c, "CLAUDE anchor missing"
block = read(os.path.join(SNIP, "claude_pending.md"))
c = c.replace(anchor, block + anchor, 1)
write(CL, c)
print("CLAUDE.md ok; new headings:")
for l in c.split("\n"):
    if "待补录" in l and l.startswith("#"):
        print("   ", l)
