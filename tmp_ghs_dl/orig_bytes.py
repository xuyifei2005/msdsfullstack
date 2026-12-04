import io

p = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases\jfkjmsds20260310\msds_dev.sql"
data = open(p, "rb").read()
n = len(data)
print("FILE LEN:", n)

# 高纯 / 88888888 / 45678910 counts (bytes)
for label, s in [("高纯", "高纯"), ("88888888", "88888888"), ("45678910", "45678910"), ("025-", "025-")]:
    print("  count %-10s = %d" % (label, data.count(s.encode("utf-8"))))

# columns from small slice
k = data.find(b"msds_main")
cpos = data.rfind(b"CREATE TABLE", 0, k)
sl = data[cpos:cpos+40000].decode("utf-8", "replace")
cols = []
for line in sl.split("\n")[1:]:
    s = line.strip()
    if s.startswith(")"): break
    if s.startswith("`"): cols.append(s.split("`")[1])
idx = {c: i for i, c in enumerate(cols)}
print("COLCOUNT:", len(cols), "HAS company_name:", "company_name" in idx)

def row_bytes(start):
    out = []; cur = bytearray(); inq = False; esc = False
    i = start + 1
    while i < n:
        ch = data[i:i+1]
        if inq:
            if esc: cur += ch; esc = False
            elif ch == b"\\": cur += ch; esc = True
            elif ch == b"'": inq = False; cur += ch
            else: cur += ch
        else:
            if ch == b"'": inq = True; cur += ch
            elif ch == b",": out.append(bytes(cur).decode("utf-8","replace").strip()); cur = bytearray()
            elif ch == b")": out.append(bytes(cur).decode("utf-8","replace").strip()); return out, i
            else: cur += ch
        i += 1
    return out, i

targets = [3057, 4307, 5138, 3900, 3246, 3908, 4282, 3248]
for t in targets:
    marker = ("(" + str(t) + ",").encode()
    st = data.find(marker)
    if st == -1:
        print("\nid=%s NOT FOUND" % t); continue
    vals, endp = row_bytes(st)
    def g(c):
        j = idx.get(c)
        return vals[j] if (j is not None and j < len(vals)) else "<nocol>"
    print("\nORIGINAL id=%s" % t)
    for c in ["id","product_name","company_name","company_address","zip_code","contact_phone","emergency_phone"]:
        print("   %-18s %s" % (c, g(c)))
