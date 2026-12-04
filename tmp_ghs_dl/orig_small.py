import io, os, re

files = [
 r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases\msds_dev全20251031.sql",
 r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases\backup_msdsdev_before_fullimport_20261119_110044.sql",
 r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\aboutproject\msdsdatabases\msds_dev20251029.sql",
]
targets = ["3057", "4307", "5138", "3900", "3246"]
for f in files:
    if not os.path.exists(f):
        print("MISSING", f); continue
    txt = io.open(f, encoding="utf-8", errors="replace").read()
    print("\n===== FILE", os.path.basename(f), len(txt))
    print("  count 高纯:", txt.count("高纯"), " 88888888:", txt.count("88888888"), " 45678910:", txt.count("45678910"))
    # column order
    k = txt.find("msds_main")
    if k == -1:
        print("  no msds_main"); continue
    cpos = txt.rfind("CREATE TABLE", 0, k)
    cols = []
    if cpos != -1:
        for line in txt[cpos:cpos+30000].split("\n")[1:]:
            s = line.strip()
            if s.startswith(")"): break
            if s.startswith("`"): cols.append(s.split("`")[1])
    print("  cols:", len(cols), "has company_name:", "company_name" in cols)
    idx = {c:i for i,c in enumerate(cols)}
    for t in targets:
        for m in re.finditer(r"\(" + t + r",", txt):
            seg = txt[m.start():m.start()+3000]
            # cut at next '),('
            cut = seg.find("),(")
            if cut != -1: seg = seg[:cut+1]
            vals = re.findall(r"'((?:[^'\\]|\\.)*)'", seg)
            if idx and "company_name" in idx:
                # crude positional mapping is unreliable; just print raw company-ish fields
                print("   id=%s raw_head: %s" % (t, seg[:220]))
            else:
                print("   id=%s raw_head: %s" % (t, seg[:220]))
            break
