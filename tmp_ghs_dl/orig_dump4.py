import io

p = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases\jfkjmsds20260310\msds_dev.sql"
txt = io.open(p, encoding="utf-8", errors="replace").read()
n = len(txt)
print("FILE LEN:", n)

# --- columns from a small slice (avoid O(n^2) regex) ---
k = txt.find("msds_main")
cpos = txt.rfind("CREATE TABLE", 0, k)
slice_ = txt[cpos:cpos + 40000]
cols = []
for line in slice_.split("\n")[1:]:
    s = line.strip()
    if s.startswith(")"): break
    if s.startswith("`"):
        cols.append(s.split("`")[1])
idx = {c: i for i, c in enumerate(cols)}
print("COLCOUNT:", len(cols))
print("HAS:", {c: (c in idx) for c in ["id","product_name","company_name","company_address","zip_code","contact_phone","emergency_phone"]})

def row_vals(s, start):
    out = []; cur = []; inq = False; esc = False; i = start + 1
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

targets = {3057, 3900, 4307, 5138, 3246, 3913, 4265, 3908, 4282}
found = {}
pos = 0
ins = "INSERT INTO `msds_main`"
while True:
    p0 = txt.find(ins, pos)
    if p0 == -1: break
    vpos = txt.find("VALUES", p0) + 6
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
        nxt = txt.find("(", endp)
        if nxt == -1 or nxt - endp > 200000: break
        vpos = nxt
    pos = p0 + 1

for kk in sorted(found):
    print("\nORIGINAL id=%s" % kk)
    for a, b in found[kk].items():
        print("   %-18s %s" % (a, b))
print("\nNOT FOUND:", targets - set(found))
print("dump count 高纯:", txt.count("高纯"), " 88888888:", txt.count("88888888"), " 45678910:", txt.count("45678910"))
