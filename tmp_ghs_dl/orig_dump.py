import io, os, re, json

base = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases"
cand = []
for root, dirs, files in os.walk(base):
    for f in files:
        if f.lower().endswith(".sql"):
            p = os.path.join(root, f)
            sz = os.path.getsize(p)
            if sz > 5_000_000:
                cand.append((sz, p))
cand.sort(reverse=True)
print("BIG DUMPS:")
for sz, p in cand:
    print("  ", sz, p)

p = cand[0][1]
txt = io.open(p, encoding="utf-8", errors="replace").read()
print("\nFILE:", p, len(txt))

# column order from CREATE TABLE
m = re.search(r"CREATE TABLE[^\n]*`msds_main`\s*\((.*?)\)\s*[^;]*;", txt, re.S)
cols = []
if m:
    for line in m.group(1).splitlines():
        line = line.strip().rstrip(",")
        mm = re.match(r"`([a-zA-Z0-9_]+)`\s", line)
        if mm:
            cols.append(mm.group(1))
print("COLCOUNT:", len(cols))
idx = {c: i for i, c in enumerate(cols)}
print("HAS company_name:", "company_name" in idx, "zip:", "zip_code" in idx)

def split_vals(s):
    out = []
    cur = []
    inq = False
    esc = False
    i = 0
    while i < len(s):
        ch = s[i]
        if inq:
            if esc:
                cur.append(ch); esc = False
            elif ch == "\\":
                cur.append(ch); esc = True
            elif ch == "'":
                inq = False; cur.append(ch)
            else:
                cur.append(ch)
        else:
            if ch == "'":
                inq = True; cur.append(ch)
            elif ch == ",":
                out.append("".join(cur).strip()); cur = []
            elif ch == ")":
                out.append("".join(cur).strip()); cur = []
                return out
            else:
                cur.append(ch)
        i += 1
    return out

targets = {3057, 3900, 4307, 5138, 3246, 3913, 4265}
found = {}
for m2 in re.finditer(r"INSERT INTO `msds_main`[^V]*VALUES\s*", txt):
    start = m2.end()
    pos = start
    while True:
        if pos >= len(txt) or txt[pos] != "(":
            break
        vals = split_vals(txt[pos:])
        pos += 1
        if len(vals) > 3:
            idv = vals[0].strip("'")
            try:
                idv = int(idv)
            except Exception:
                idv = None
            if idv in targets and idv not in found:
                def g(c):
                    j = idx.get(c)
                    if j is None or j >= len(vals):
                        return "<nocol>"
                    return vals[j].strip("'")
                found[idv] = {c: g(c) for c in ["id","product_name","company_name","company_address","zip_code","contact_phone","emergency_phone"]}
        nxt = txt.find("(", pos)
        if nxt == -1 or nxt - pos > 200000:
            break
        pos = nxt

for k in sorted(found):
    print("\nORIGINAL id=%s" % k)
    for kk, vv in found[k].items():
        print("   %-18s %s" % (kk, vv))
missing = targets - set(found)
print("\nNOT FOUND:", missing)
