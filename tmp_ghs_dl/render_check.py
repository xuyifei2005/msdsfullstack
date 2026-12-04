import fitz, json, os, sys, io
base = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack"
out  = os.path.join(base, "tmp_ghs_dl")
files = ["label_4777_pending_all.pdf", "label_3057_pending_partial.pdf"]
report = []
for f in files:
    p = os.path.join(out, f)
    doc = fitz.open(p)
    item = {"file": f, "pages": doc.page_count, "page_sizes": [], "texts": [], "images": []}
    for i, page in enumerate(doc):
        r = page.rect
        item["page_sizes"].append([round(r.width,1), round(r.height,1)])
        t = page.get_text("text")
        item["texts"].append(t)
        imgs = page.get_images(full=True)
        item["images"].append(len(imgs))
        pix = page.get_pixmap(dpi=150)
        png = os.path.join(out, f.replace(".pdf", "_p%d.png" % (i+1)))
        pix.save(png)
        item.setdefault("png", []).append(png)
    doc.close()
    report.append(item)

with io.open(os.path.join(out, "pdf_render_report.json"), "w", encoding="utf-8") as fh:
    fh.write(json.dumps(report, ensure_ascii=False, indent=2))

for it in report:
    print("=== " + it["file"] + " pages=" + str(it["pages"]) + " size=" + str(it["page_sizes"]) + " imgs=" + str(it["images"]))
    for i, t in enumerate(it["texts"]):
        print("--- page " + str(i+1) + " textlen=" + str(len(t)) + " pending_marks=" + str(t.count("待补录")))
        for line in t.splitlines():
            if line.strip():
                print("   | " + line)
