import io, json, subprocess, os, re

BASE = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack"
CUR  = os.path.join(BASE, "wechatapps", "RuoYi-Msds-App", "pages.json")

head_txt = subprocess.check_output(
    ["git", "show", "HEAD:wechatapps/RuoYi-Msds-App/pages.json"],
    cwd=BASE).decode("utf-8")
cur_txt = io.open(CUR, encoding="utf-8", newline="").read()

hj = json.loads(head_txt)
cj = json.loads(cur_txt)

def keys(o, prefix=""):
    out = []
    if isinstance(o, dict):
        for k in o: out.append(prefix + k)
    elif isinstance(o, list):
        out.append(prefix + "[]len=%d" % len(o))
    return out

print("HEAD top keys:", list(hj.keys()))
print("CUR  top keys:", list(cj.keys()))

hp = {p.get("path"): p for p in hj.get("pages", [])}
cp = {p.get("path"): p for p in cj.get("pages", [])}
print("pages count HEAD=%d CUR=%d" % (len(hp), len(cp)))
print("added  :", [k for k in cp if k not in hp])
print("removed:", [k for k in hp if k not in cp])
print("changed:", [k for k in hp if k in cp and hp[k] != cp[k]])
print("globalStyle same:", hj.get("globalStyle") == cj.get("globalStyle"))
for k in hj:
    if k != "pages" and hj.get(k) != cj.get(k):
        print("  top diff:", k)

print("\nNEW page object:")
print(json.dumps(cp.get("pages/label/preview"), ensure_ascii=False, indent=2))
print("\norder (CUR):", [p.get("path") for p in cj.get("pages", [])][:12])
print("order (HEAD):", [p.get("path") for p in hj.get("pages", [])][:12])

# where is label/preview in CUR order?
i = [p.get("path") for p in cj.get("pages", [])].index("pages/label/preview")
print("\nCUR neighbors:", [p.get("path") for p in cj.get("pages", [])][max(0,i-2):i+3])
