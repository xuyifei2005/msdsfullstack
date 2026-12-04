import json, urllib.request, time, sys

BASE = "http://localhost:18081/system/msds/label/public/preview/"
deadline = time.time() + 240
while time.time() < deadline:
    try:
        with urllib.request.urlopen(BASE + "4777", timeout=8) as r:
            if r.status == 200:
                print("backend ready after %.1fs" % (240 - (deadline - time.time())))
                break
    except Exception as e:
        last = e
    time.sleep(4)
else:
    print("NOT READY"); sys.exit(1)

with urllib.request.urlopen(BASE + "4777", timeout=20) as r:
    d = json.loads(r.read().decode("utf-8"))
b = d.get("data") if isinstance(d.get("data"), dict) else d
print("code=%s  supplier=%s" % (d.get("code"), json.dumps(b.get("supplier"), ensure_ascii=False)))
print("compliance=%s" % json.dumps(b.get("compliance"), ensure_ascii=False))
