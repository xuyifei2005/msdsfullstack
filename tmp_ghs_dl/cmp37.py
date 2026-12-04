import io, re

rows = []
for line in io.open(r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\tmp_ghs_dl\db37.tsv", encoding="utf-8", errors="replace"):
    line = line.rstrip("\n").rstrip("\r")
    if not line.strip(): continue
    rows.append(line.split("\t"))
print("DB rows:", len(rows))

data = open(r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases\jfkjmsds20260310\msds_dev.sql", "rb").read()
n = len(data)
ins = data.find(b"INSERT INTO `msds_main`")
region = data[ins:]

# column order (28 cols) from dump
k = data.find(b"msds_main"); cpos = data.rfind(b"CREATE TABLE", 0, k)
sl = data[cpos:cpos+40000].decode("utf-8","replace")
cols = []
for line in sl.split("\n")[1:]:
    s = line.strip()
    if s.startswith(")"): break
    if s.startswith("`"): cols.append(s.split("`")[1])
idx = {c:i for i,c in enumerate(cols)}
want = ["id","company_name","company_address","zip_code","contact_phone","emergency_phone"]

def row_bytes(start):
    out=[];cur=bytearray();inq=False;esc=False;i=start+1
    while i < len(region):
        ch = region[i:i+1]
        if inq:
            if esc: cur += ch; esc=False
            elif ch == b"\\": cur += ch; esc=True
            elif ch == b"'": inq=False; cur += ch
            else: cur += ch
        else:
            if ch == b"'": inq=True; cur += ch
            elif ch == b",": out.append(bytes(cur).decode("utf-8","replace").strip()); cur=bytearray()
            elif ch == b")": out.append(bytes(cur).decode("utf-8","replace").strip()); return out,i
            else: cur += ch
        i += 1
    return out,i

mismatch = 0
notfound = 0
for r in rows:
    idv = int(r[0])
    st = region.find(("(" + str(idv) + ",").encode())
    if st == -1:
        print("NOT IN DUMP:", idv); notfound += 1; continue
    vals, _ = row_bytes(st)
    orig = [vals[idx[c]].strip("'") if idx.get(c) is not None and idx[c] < len(vals) else "" for c in want]
    db   = [r[0], r[1], r[2], r[3], r[4], r[5]]
    if orig != db:
        mismatch += 1
        print("MISMATCH id=%s" % idv)
        for c, o, d in zip(want, orig, db):
            if o != d: print("   %-16s dump=%r db=%r" % (c, o, d))
print("\nSUMMARY: total=%d mismatch=%d notfound=%d" % (len(rows), mismatch, notfound))
