# -*- coding: utf-8 -*-
import json, urllib.request, urllib.error, subprocess, time

BASE = 'http://localhost:18081'

def raw(url, data=None, headers=None):
    req = urllib.request.Request(url, data=data, headers=headers or {})
    try:
        with urllib.request.urlopen(req, timeout=25) as r:
            return r.status, r.read()
    except urllib.error.HTTPError as e:
        return e.code, e.read()

def getj(path):
    st, b = raw(BASE + path)
    try:
        return json.loads(b.decode('utf-8'))
    except Exception:
        return {'raw': b[:200]}

print('=== A. 企业档案缺失 -> 不阻断（pass=True）===')
for mid in [4777, 3057, 3021]:
    d = getj('/system/msds/label/public/preview/%d' % mid)
    c = d['data']['compliance']
    print('  %-6d %-22s pass=%-5s missing=%d pending=%d' % (mid, d['data']['productName'][:20], c['pass'], len(c['missing']), len(c['pending'])))

print('')
print('=== B. 打印链路是否放行（PC 端导出 PDF，无 warnConfirmed）===')
# 登录拿 token
def q(sql):
    p = subprocess.run(['docker','exec','msdsmysql','sh','-c',
        'mysql -uroot -proot_password msds_dev -N -e "' + sql + '"'],
        capture_output=True, text=True)
    return p.stdout.strip()

uuid = 'v-' + str(int(time.time()*1000))
cap = getj('/captchaImage?uuid=' + uuid)
uuid = cap.get('uuid', uuid)
code = None
for _ in range(15):
    p = subprocess.run(['docker','exec','msdsredis','redis-cli','GET','captcha_codes:' + uuid], capture_output=True, text=True)
    v = (p.stdout or '').strip().strip('"')
    if v and v.isdigit():
        code = v; break
    time.sleep(1)
body = json.dumps({'username':'admin','password':'admin123','code':code,'uuid':uuid}).encode()
st, b = raw(BASE + '/login', body, {'Content-Type':'application/json'})
token = json.loads(b.decode('utf-8'))['token']
AUTH = {'Authorization': 'Bearer ' + token}
print('  login OK')

for mid in [4777, 3057]:
    st, b = raw(BASE + '/system/msds/label/pdf/%d' % mid, None, AUTH)
    kind = 'PDF' if b[:4] == b'%PDF' else b[:120].decode('utf-8','replace')
    print('  export PDF id=%-6d http=%s bytes=%-7d %s' % (mid, st, len(b), kind if not b[:4]==b'%PDF' else 'PDF OK'))

print('')
print('=== C. 真正的法定要素缺失是否仍阻断（抽样）===')
blocked = 0; passed = 0; pend = 0
ids = [r for r in q('SELECT id FROM msds_main LIMIT 40').split() if r.isdigit()][:40]
for mid in ids:
    d = getj('/system/msds/label/public/preview/' + mid)
    if d.get('code') != 200:
        continue
    c = d['data']['compliance']
    if c['pass']:
        passed += 1
    else:
        blocked += 1
    if c.get('pending'):
        pend += 1
print('  抽样 %d 条：可打印 %d / 阻断 %d / 含待补录 %d' % (len(ids), passed, blocked, pend))

print('')
print('=== D. 阻断项仍然只含真正的法定要素（不应出现企业档案 5 项）===')
allnames = set()
for mid in ids:
    d = getj('/system/msds/label/public/preview/' + mid)
    if d.get('code') == 200:
        for m in d['data']['compliance']['missing']:
            allnames.add(m['element'])
print('  全部 blocking 要素集合:', sorted(allnames))
bad = [n for n in allnames if n in ('生产企业名称','生产企业地址','生产企业邮编','生产企业电话','应急咨询电话')]
print('  企业档案项误入 blocking:', bad if bad else 'NONE (正确)')

print('')
print('=== E. 打印留痕表未被污染 ===')
print('  msds_label_print_log :', q('SELECT COUNT(*) FROM msds_label_print_log'))
print('  msds_label_pdf_archive:', q('SELECT COUNT(*) FROM msds_label_pdf_archive'))