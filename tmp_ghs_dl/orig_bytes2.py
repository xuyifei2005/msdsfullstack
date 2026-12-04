import re

p = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases\jfkjmsds20260310\msds_dev.sql"
data = open(p, "rb").read()
n = len(data)

# exact CREATE TABLE for msds_main
idxs = [m.start() for m in re.finditer(rb"CREATE TABLE[^\n]{0,80}`msds_main`", data)]
print("create_table hits:", len(idxs))
for ci in idxs[:3]:
    seg = data[ci:ci+20000].decode("utf-8","replace")
    end = seg.find("\n)")
    cols = []
    for line in seg[:end].split("\n")[1:]:
        s = line.strip()
        if s.startswith("`"): cols.append(s.split("`")[1])
    print("  cols:", len(cols), "company_name in:", "company_name" in cols)
    if "company_name" in cols:
        print("  col order:", cols)

# msds_main INSERT region
ins = data.find(b"INSERT INTO `msds_main`")
print("insert offset:", ins)
region = data[ins: ins+20_000_000]
print("region 高纯:", region.count("高纯".encode()), " 45678910:", region.count(b"45678910"), " 88888888:", region.count(b"88888888"))

for t in [3057, 4307, 5138, 3900, 3246]:
    st = region.find(("(" + str(t) + ",").encode())
    if st == -1:
        print("\nid=%s NOT FOUND in region" % t); continue
    seg = region[st:st+4000]
    cut = seg.find(b"),(")
    if cut != -1: seg = seg[:cut+2]
    print("\n--- RAW id=%s (len %d) ---" % (t, len(seg)))
    print(seg.decode("utf-8","replace")[:1500])
