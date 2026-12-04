import io, os, re

p = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases\jfkjmsds20260310\msds_dev.sql"
txt = io.open(p, encoding="utf-8", errors="replace").read()
print("FILE:", p, len(txt))

m = re.search(r"CREATE TABLE[^\n]*`msds_main`\s*\((.*?)\n\) ENGINE", txt, re.S)
cols = []
if m:
    for line in m.group(1).splitlines():
        line = line.strip().rstrip(",")
        mm = re.match(r"`([a-zA-Z0-9_]+)`", line)
        if mm:
            cols.append(mm.group(1))
print("COLCOUNT:", len(cols))
if not cols:
    m = re.search(r"CREATE TABLE[^\n]*`msds_main`\s*\((.*?)\);", txt, re.S)
    if m:
        for line in m.group(1).splitlines():
            line = line.strip().rstrip(",")
            mm = re.match(r"`([a-zA-Z0-9_]+)`", line)
            if mm:
                cols.append(mm.group(1))
idx = {c: i for i, c in enumerate(cols)}
print("cols:", cols[:12], "...")
print("HAS:", {c: (c in idx) for c in ["id","product_name","company_name","company_address","zip_code","contact_phone","emergency_phone"]})

def split_vals(s):
    out = []; cur = []; inq = False; esc = False; i = 0
    while i < len(s):
        ch = s[i]
        if inq:
            if esc: cur.append(ch); esc = False
            elif ch == "\\": cur.append(ch); esc = True
            elif ch == "'": inq = False; cur.append(ch)
            else: cur.append(ch)
        else:
            if ch == "'": inq = True; cur.append(ch)
            elif ch == ",": out.append("".join(cur).strip()); cur = []
            elif ch == ")": out.append("".join(cur).strip()); return out
            else: cur.append(ch)
        i += 1
    return out

targets = {3057, 3900, 4307, 5138, 3246, 3913, 4265, 3908}
found = {}
for m2 in re.finditer(r"INSERT INTO `msds_main`.*?VALUES\s*", txt, re.S):
    pos = m2.end()
    while pos < len(txt) and txt[pos] == "(":
        vals = split_vals(txt[pos:])
        pos += 1
        if len(vals) > 3:
            try:
                idv = int(vals[0].strip("'"))
            except Exception:
                idv = None
            if idv in targets and idv not in found:
                def g(c):
                    j = idx.get(c)
                    if j is None or j >= len(vals): return "<nocol>"
                    return vals[j].strip("'")
                found[idv] = {c: g(c) for c in ["id","product_name","company_name","company_address","zip_code","contact_phone","emergency_phone"]}
        nxt = txt.find("(", pos)
        if nxt == -1 or nxt - pos > 500000: break
        pos = nxt

for k in sorted(found):
    print("\nORIGINAL id=%s" % k)
    for kk, vv in found[k].items():
        print("   %-18s %s" % (kk, vv))
print("\nNOT FOUND:", targets - set(found))
