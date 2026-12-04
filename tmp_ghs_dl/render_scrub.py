import fitz, os
OUT = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\tmp_ghs_dl"
for f in ("scrub_3057.pdf", "scrub_4777.pdf"):
    p = os.path.join(OUT, f)
    doc = fitz.open(p)
    for i, page in enumerate(doc):
        t = page.get_text("text")
        print("=== %s page%d  pending_marks=%d" % (f, i+1, t.count("待补录")))
        for line in t.splitlines():
            if line.strip() and ("：" in line or "待补录" in line):
                print("   | " + line)
        pix = page.get_pixmap(dpi=150)
        png = p.replace(".pdf", "_p%d.png" % (i+1))
        pix.save(png)
        print("   -> " + png)
    doc.close()
