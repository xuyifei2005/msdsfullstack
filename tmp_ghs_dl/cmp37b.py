import io, re

rows = []
for line in io.open(r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\tmp_ghs_dl\db37.tsv", encoding="utf-8", errors="replace"):
    line = line.rstrip("\r\n")
    if not line.strip(): continue
    rows.append(line.split("\t"))

data = open(r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases\jfkjmsds20260310\msds_dev.sql", "rb").read()
# correct CREATE TABLE detection (same as proven script)
m = re.search(rb"CREATE TABLE[^\n]{0,80}`msds_main`", data)
sl = data[m.start():m.start()+40000].decode("utf-8","replace")
cols = []
for line in sl.split("\n")[1:]:
    s = line.strip()
    if s.startswith(")"): break
    if s.startswith("`"): cols.append(s.split("`")[1])
idx = {c:i for i,c in enumerate(cols)}
print("COLS:", len(cols), "| company_name idx:", idx.get("company_name"), "| contact_phone idx:", idx.get("contact_phone"))
assert len(cols) == 28, cols

ins = data.find(b"INSERT INTO `msds_main`")
region = data[ins:]

def row_bytes(start):
    out=[];cur=bytearray();inq=False;esc=False;i=start+1;R=len(region)
    while i < R:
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

want = ["company_name","company_address","zip_code","contact_phone","emergency_phone"]
mismatch = 0
for r in rows:
    idv = int(r[0])
    st = region.find(("(" + str(idv) + ",").encode())
    vals, _ = row_bytes(st)
    orig = []
    for c in want:
        j = idx[c]
        v = vals[j] if j < len(vals) else ""
        v = v.strip("'")
        if v == "NULL": v = ""
        orig.append(v)
    db = [r[1], r[2], r[3], r[4], r[5]]
    if orig != db:
        mismatch += 1
        print("MISMATCH %s: dump=%s | db=%s" % (idv, orig, db))
print("\nSUMMARY total=%d mismatch=%d" % (len(rows), mismatch))
