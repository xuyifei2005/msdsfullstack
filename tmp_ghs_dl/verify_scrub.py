import json, urllib.request, random

BASE = "http://localhost:18081/system/msds/label/public/preview/"
IDS_37 = [3057,3058,3059,3246,3247,3248,3249,3250,3251,3252,3253,3254,3256,3263,3264,3862,3894,
          3900,3908,3909,3910,3911,3912,3913,3914,3915,3917,3918,3919,3920,3921,3923,3929,
          4282,4307,4318,5138]
IDS_REAL = [3026,3202,3206,4803,4814,5065,5166]
IDS_BLANK = [4777,3021]

def get(mid):
    with urllib.request.urlopen(BASE + str(mid), timeout=25) as resp:
        d = json.loads(resp.read().decode("utf-8"))
    return d.get("data") if isinstance(d.get("data"), dict) else d

BAD = ["高纯", "88888888", "99999999", "4567891", "12345678", "87654321", "高纯路", "创新路168号"]

print("=== A. 上游脱敏组 37 条（期望：五项全待补录，supplier 字段无脱敏值）===")
bad_hits = 0
pend_hist = {}
for mid in IDS_37:
    b = get(mid)
    s = b.get("supplier") or {}
    c = b.get("compliance") or {}
    pend = c.get("pending") or []
    pend_hist[len(pend)] = pend_hist.get(len(pend), 0) + 1
    blob = json.dumps(s, ensure_ascii=False)
    hit = [x for x in BAD if x in blob]
    if hit or len(pend) != 5:
        bad_hits += 1
        print("  !! id=%s pend=%d %s hit=%s" % (mid, len(pend), [p.get("element") for p in pend], hit))
print("  37 条结果：pending 分布=%s，异常=%d" % (pend_hist, bad_hits))

print("\n=== B. 真实企业数据组 7 条（期望：名称/地址照印，结构性假号码转待补录）===")
for mid in IDS_REAL:
    b = get(mid)
    s = b.get("supplier") or {}
    c = b.get("compliance") or {}
    pend = [p.get("element") for p in (c.get("pending") or [])]
    print("  id=%-5s name=%-18s addr=%-22s phone=%-14s emerg=%-14s pending=%s" % (
        mid, s.get("name"), (s.get("address") or "")[:20], s.get("phone"), s.get("emergencyPhone"), pend))

print("\n=== C. 无资料组（期望 pending=5）===")
for mid in IDS_BLANK:
    b = get(mid)
    c = b.get("compliance") or {}
    print("  id=%-5s pass=%s pending=%d %s" % (mid, c.get("pass"), len(c.get("pending") or []),
        [p.get("element") for p in (c.get("pending") or [])]))

print("\n=== D. 随机抽样 60 条（期望：supplier 内不出现任何脱敏值）===")
random.seed(20261201)
sample = random.sample(range(1, 2846), 60)
hits = 0
pmiss = 0
for mid in sample:
    try:
        b = get(mid)
    except Exception as e:
        print("  !! id=%s %s" % (mid, e)); continue
    s = b.get("supplier") or {}
    blob = json.dumps(s, ensure_ascii=False)
    hit = [x for x in BAD if x in blob]
    if hit:
        hits += 1
        print("  !! id=%s 仍印出脱敏值 %s -> %s" % (mid, hit, blob))
    if s.get("name") or s.get("address"):
        c = b.get("compliance") or {}
        if not (c.get("pending") or []):
            pmiss += 1
print("  抽样 60 条：脱敏值残留=%d，有企业信息却无待补录=%d" % (hits, pmiss))
