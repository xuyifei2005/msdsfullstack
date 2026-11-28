import urllib.request, urllib.parse, json, subprocess, sys, os, time

BASE = 'http://localhost:18081'

def http(url, data=None, headers=None, method=None, raw=False):
    req = urllib.request.Request(url, data=data, headers=headers or {}, method=method)
    with urllib.request.urlopen(req, timeout=300) as r:
        body = r.read()
        return body if raw else json.loads(body.decode('utf-8'))

for _ in range(60):
    try:
        http(BASE + '/captchaImage')
        break
    except Exception:
        time.sleep(3)

caps = http(BASE + '/captchaImage')
uuid = caps.get('uuid')
raw = subprocess.check_output(['docker','exec','msdsredis','redis-cli','GET','captcha_codes:' + uuid]).decode('utf-8','ignore')
code = ''.join(ch for ch in raw if ch.isdigit())
payload = json.dumps({'username':'admin','password':'admin123','code':code,'uuid':uuid}).encode('utf-8')
login = http(BASE + '/login', data=payload, headers={'Content-Type':'application/json'})
token = login.get('token')
print('LOGIN_OK' if token else 'LOGIN_FAIL')
if not token: sys.exit(1)
H = {'Authorization': 'Bearer ' + token}
J = {'Authorization': 'Bearer ' + token, 'Content-Type': 'application/json'}

# 1) 企业档案列表
lst = http(BASE + '/system/msds/label/supplier/list', headers=H)
print('SUPPLIER_LIST', json.dumps(lst, ensure_ascii=False)[:200])

# 2) 新增企业档案（对应库内真实单位名）
sup = {
    'supplierName': '高纯化工有限公司',
    'shortName': '高纯化工',
    'address': '山东省济南市高新区化工园区科技路 18 号',
    'zipCode': '250100',
    'phone': '0531-88880000',
    'emergencyPhone': '0531-88880001',
    'isDefault': 0,
    'isActive': 1,
    'remark': 'P1+-b 回填验证档案',
}
add = http(BASE + '/system/msds/label/supplier', data=json.dumps(sup, ensure_ascii=False).encode('utf-8'), headers=J, method='POST')
print('SUPPLIER_ADD', json.dumps(add, ensure_ascii=False)[:200])

# 3) 批量回填
bf = http(BASE + '/system/msds/label/supplier/backfill', data=b'{}', headers=J, method='POST')
print('BACKFILL', json.dumps(bf, ensure_ascii=False)[:300])

# 4) 找一条属于该单位的化学品并检查合规
chems = http(BASE + '/system/msds/label/chemicals', headers=H)
print('CHEM_ROWS', chems.get('total'))

# 5) PDF 生成
for mid in [4777, 3021]:
    comp = http(BASE + '/system/msds/label/compliance/' + str(mid), headers=H)
    c = comp.get('data') or {}
    missing = [m.get('element') for m in (c.get('missing') or [])]
    print('MSDS', mid, 'pass=', c.get('pass'), 'missing=', missing[:8])
    for warn in (False, True):
        try:
            u = BASE + '/system/msds/label/pdf/' + str(mid) + ('?warnConfirmed=true' if warn else '')
            data = http(u, headers=H, raw=True)
            fn = 'tmp_ghs_dl/label_%d%s.pdf' % (mid, '_warn' if warn else '')
            open(fn, 'wb').write(data)
            head = data[:5]
            print('  PDF warn=%s' % warn, fn, len(data), 'bytes', 'PDF' if head == b'%PDF-' else 'NOT-PDF')
        except urllib.error.HTTPError as e:
            print('  PDF_ERR warn=%s' % warn, e.code, e.read().decode('utf-8','ignore')[:160])
