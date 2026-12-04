import json, urllib.request, urllib.error, subprocess, time

BASE = "http://localhost:18081"

def post(path, body, token=None):
    data = json.dumps(body).encode("utf-8")
    req = urllib.request.Request(BASE + path, data=data, headers={"Content-Type": "application/json"})
    if token: req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            return json.loads(r.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return {"httpError": e.code, "body": e.read().decode("utf-8", "replace")[:400]}

def put(path, body, token):
    data = json.dumps(body).encode("utf-8")
    req = urllib.request.Request(BASE + path, data=data, headers={"Content-Type": "application/json"}, method="PUT")
    req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            return json.loads(r.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return {"httpError": e.code, "body": e.read().decode("utf-8", "replace")[:400]}

def get(path, token=None):
    req = urllib.request.Request(BASE + path)
    if token: req.add_header("Authorization", "Bearer " + token)
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.loads(r.read().decode("utf-8"))

# ---- 登录（验证码从 redis 取）----
cap = get("/captchaImage")
uuid = cap["uuid"]
code = subprocess.check_output(
    ["docker", "exec", "msdsredis", "redis-cli", "GET", "captcha_codes:" + uuid]
).decode("utf-8").strip()
if code.startswith('"') and code.endswith('"'): code = code[1:-1]
login = post("/login", {"username": "admin", "password": "admin123", "code": code, "uuid": uuid})
token = login.get("token")
print("login:", login.get("code"), "token len:", len(token or ""))

if not token:
    raise SystemExit("login failed: " + json.dumps(login, ensure_ascii=False)[:300])

def label(mid):
    d = get("/system/msds/label/public/preview/%d" % mid)
    return d.get("data") if isinstance(d.get("data"), dict) else d

print("\n=== 1. 补录前 3057 ===")
b = label(3057)
print("  supplier:", json.dumps(b.get("supplier"), ensure_ascii=False))
print("  pending:", [p.get("element") for p in (b.get("compliance") or {}).get("pending") or []])

print("\n=== 2. 模拟业务侧补录真实企业信息（单条补录接口）===")
test = {"supplierName": "验证测试企业（临时）", "address": "江苏省苏州市测试区验证路1号",
        "zipCode": "215000", "phone": "0512-66881234", "emergencyPhone": "0512-66889999"}
r = put("/system/msds/label/supplier/msds/3057", test, token)
print("  PUT ->", json.dumps(r, ensure_ascii=False)[:200])

print("\n=== 3. 补录后 3057（期望：印出真实值，pending 清零）===")
b = label(3057)
print("  supplier:", json.dumps(b.get("supplier"), ensure_ascii=False))
print("  pending:", [p.get("element") for p in (b.get("compliance") or {}).get("pending") or []])
print("  pass:", (b.get("compliance") or {}).get("pass"))

print("\n=== 4. 假值拒绝校验（结构性假号码应被拒）===")
bad = put("/system/msds/label/supplier/msds/3057", {"phone": "000-00000000"}, token)
print("  PUT 假号码 ->", json.dumps(bad, ensure_ascii=False)[:200])

print("\n=== 5. 批量回填（档案为空，应为无副作用 no-op）===")
bf = post("/system/msds/label/supplier/backfill", {}, token)
print("  backfill ->", json.dumps(bf, ensure_ascii=False)[:300])
