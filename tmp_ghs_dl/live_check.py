import json, urllib.request

for mid in (4777, 3057, 3021):
    url = "http://localhost:18081/system/msds/label/public/preview/%d" % mid
    try:
        with urllib.request.urlopen(url, timeout=20) as resp:
            d = json.loads(resp.read().decode("utf-8"))
        c = d.get("compliance") or {}
        miss = c.get("missing") or []
        pend = c.get("pending") or []
        print("id=%s pass=%s missing=%d pending=%d warn=%d" % (
            mid, c.get("pass"), len(miss), len(pend), len(c.get("warnings") or [])))
        print("   pending elements:", [p.get("element") for p in pend])
        print("   blocking elements:", [m.get("element") for m in miss if m.get("blocking")])
    except Exception as e:
        print("id=%s ERROR %s" % (mid, e))
