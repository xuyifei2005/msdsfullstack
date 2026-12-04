import io, re

p = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases\jfkjmsds20260310\msds_dev.sql"
txt = io.open(p, encoding="utf-8", errors="replace").read()
n = len(txt)
print("FILE LEN:", n)

m = re.search(r"CREATE TABLE[^\n]*`msds_main`\s*\((.*?)\n\)[^\n]*", txt, re.S)
cols = []
for line in m.group(1).splitlines():
    mm = re.match(r"\s*`([a-zA-Z0-9_]+)`", line)
    if mm: cols.append(mm.group(1))
idx = {c: i for i, c in enumerate(cols)}
print("COLCOUNT:", len(cols), "HAS:", {c: (c in idx) for c in ["id","company_name","company_address","zip_code","contact_phone","emergency_phone"]})

def row_vals(s, start):
    """start points at '('. Parse one tuple without slicing."""
    out = []; cur = []; inq = False; esc = False
    i = start + 1
    while i < n:
        ch = s[i]
        if inq:
            if esc: cur.append(ch); esc = False
            elif ch == "\\": cur.append(ch); esc = True
            elif ch == "'": inq = False; cur.append(ch)
            else: cur.append(ch)
        else:
            if ch == "'": inq = True; cur.append(ch)
            elif ch == ",": out.append("".join(cur).strip()); cur = []
            elif ch == ")": out.append("".join(cur).strip()); return out, i
            else: cur.append(ch)
        i += 1
    return out, i

targets = {3057, 3900, 4307, 5138, 3246, 3913, 4265, 3908, 4282, 5138}
found = {}
pos = txt.find("INSERT INTO `msds_main`")
while pos != -1:
    vpos = txt.find("VALUES", pos)
    if vpos == -1: break
    vpos += 6
    while vpos < n and txt[vpos] in " \r\n\t": vpos += 1
    while vpos < n and txt[vpos] == "(":
        vals, endp = row_vals(txt, vpos)
        try: idv = int(vals[0].strip("'"))
        except Exception: idv = None
        if idv in targets and idv not in found:
            def g(c):
                j = idx.get(c)
                return vals[j].strip("'") if (j is not None and j < len(vals)) else "<nocol>"
            found[idv] = {c: g(c) for c in ["id","product_name","company_name","company_address","zip_code","contact_phone","emergency_phone"]}
        # next row
        nxt = txt.find("(", endp)
        if nxt == -1 or nxt - endp > 100000: break
        vpos = nxt
    pos = txt.find("INSERT INTO `msds_main`", pos + 1)

for k in sorted(found):
    print("\nORIGINAL id=%s" % k)
    for kk, vv in found[k].items():
        print("   %-18s %s" % (kk, vv))
print("\nNOT FOUND:", targets - set(found))
print("total_high_pure_in_dump:", txt.count("高纯"))
print("total_88888888_in_dump:", txt.count("88888888"))
