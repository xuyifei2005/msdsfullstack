import json, urllib.request
for mid in (4777, 3057, 3021):
    url = "http://localhost:18081/system/msds/label/public/preview/%d" % mid
    with urllib.request.urlopen(url, timeout=20) as resp:
        d = json.loads(resp.read().decode("utf-8"))
    body = d.get("data") if isinstance(d.get("data"), dict) else d
    c = body.get("compliance") or {}
    miss = c.get("missing") or []
    pend = c.get("pending") or []
    print("id=%s code=%s pass=%s missing=%d pending=%d warn=%d" % (
        mid, d.get("code"), c.get("pass"), len(miss), len(pend), len(c.get("warnings") or [])))
    print("   pending :", [p.get("element") for p in pend])
    print("   blocking:", [m.get("element") for m in miss if m.get("blocking")])
    print("   supplier:", body.get("supplier"))
