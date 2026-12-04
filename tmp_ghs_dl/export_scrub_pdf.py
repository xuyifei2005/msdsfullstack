import json, urllib.request, urllib.error, subprocess, time, os

BASE = "http://localhost:18081"
OUT  = r"D:\XUYIFEI\XUPROJECTS\msdsfullstack\tmp_ghs_dl"

def req(path, token=None, method="GET", body=None):
    data = json.dumps(body).encode("utf-8") if body is not None else None
    r = urllib.request.Request(BASE + path, data=data, method=method,
                               headers={"Content-Type": "application/json"})
    if token: r.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(r, timeout=40) as resp:
            return resp.status, resp.read(), resp.headers.get("Content-Type", "")
    except urllib.error.HTTPError as e:
        return e.code, e.read(), ""

def login():
    s, b, _ = req("/captchaImage")
    cap = json.loads(b.decode("utf-8")); uuid = cap["uuid"]
    code = subprocess.check_output(["docker","exec","msdsredis","redis-cli","GET","captcha_codes:"+uuid]).decode().strip()
    if code.startswith('"'): code = code[1:-1]
    s, b, _ = req("/login", method="POST", body={"username":"admin","password":"admin123","code":code,"uuid":uuid})
    return json.loads(b.decode("utf-8")).get("token")

# 等待后端就绪
deadline = time.time() + 300
while time.time() < deadline:
    try:
        s, b, _ = req("/system/msds/label/public/preview/4777")
        if s == 200: break
    except Exception: pass
    time.sleep(4)
else:
    raise SystemExit("backend not ready")

token = login()
print("token:", "ok" if token else "FAIL")

for mid in (3057, 4777):
    s, b, ct = req("/system/msds/label/pdf/%d" % mid, token=token)
    p = os.path.join(OUT, "scrub_%d.pdf" % mid)
    if s == 200 and b[:4] == b"%PDF":
        open(p, "wb").write(b)
        print("id=%d PDF ok bytes=%d -> %s" % (mid, len(b), p))
    else:
        print("id=%d FAIL http=%s ct=%s body=%s" % (mid, s, ct, b[:200]))

# 回填复核（档案为空 → 应 updated=0）
s, b, _ = req("/system/msds/label/supplier/backfill", token=token, method="POST", body={})
print("backfill:", b.decode("utf-8", "replace")[:300])

# 打印日志 / 归档行数复核
for t in ("msds_label_print_log", "msds_label_pdf_archive"):
    q = "SELECT COUNT(*) FROM %s;" % t
    open(os.path.join(OUT, "q.sql"), "w").write(q)
    subprocess.check_call(["docker","cp",os.path.join(OUT,"q.sql"),"msdsmysql:/tmp/q.sql"])
    out = subprocess.check_output(["docker","exec","msdsmysql","sh","-c",
        "mysql -uroot -proot_password --default-character-set=utf8mb4 msds_dev -N -B < /tmp/q.sql"])
    print(t, "=", out.decode().strip().splitlines()[-1])
