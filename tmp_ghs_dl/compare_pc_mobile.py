# -*- coding: utf-8 -*-
import json, urllib.request, subprocess, time

BASE = 'http://localhost:18081'

def raw(url, data=None, headers=None):
    req = urllib.request.Request(url, data=data, headers=headers or {})
    try:
        with urllib.request.urlopen(req, timeout=25) as r:
            return r.status, r.read().decode('utf-8', 'replace')
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode('utf-8', 'replace')

# 1) 取验证码
uuid = 'mcode-' + str(int(time.time()))
st, cap = raw(BASE + '/captchaImage?uuid=' + uuid)
capj = json.loads(cap)
uuid = capj['uuid']

code = None
for _ in range(15):
    p = subprocess.run(['docker','exec','msdsredis','redis-cli','GET','captcha_codes:' + uuid],
                       capture_output=True, text=True)
    v = (p.stdout or '').strip().strip('"')
    if v and v.isdigit():
        code = v; break
    time.sleep(1)
assert code, 'captcha not found'
print('captcha code', code)

# 2) 登录
body = json.dumps({'username':'admin','password':'admin123','code':code,'uuid':uuid}).encode('utf-8')
st, resp = raw(BASE + '/login', body, {'Content-Type':'application/json'})
lj = json.loads(resp)
assert lj.get('code') == 200, lj
token = lj['token']
print('login OK')

AUTH = {'Authorization': 'Bearer ' + token}

def label_preview(msds_id, path):
    st, r = raw(BASE + path.format(msds_id), None, AUTH)
    return json.loads(r)

print('')
print('--- 公开接口 vs PC 权限接口 一致性比对 ---')
allok = True
for mid in [3057, 4777, 3021, 9999]:
    pub = label_preview(mid, '/system/msds/label/public/preview/{0}')
    pc  = label_preview(mid, '/system/msds/label/preview/{0}')
    if pub.get('code') != 200:
        print(mid, 'public code', pub.get('code'), pub.get('msg'), '(PC:', pc.get('code'), ')')
        if pc.get('code') == 200: allok = False
        continue
    a = pub['data']; b = pc.get('data')
    if not b:
        print(mid, 'PC failed', pc.get('msg')); allok = False; continue
    same_pic = [p['code'] for p in a['pictograms']] == [p['code'] for p in b['pictograms']]
    same_haz = a['hazardStatements'] == b['hazardStatements']
    same_sig = a['signalWord'] == b['signalWord']
    same_comp = a['compliance']['pass'] == b['compliance']['pass']
    ok = same_pic and same_haz and same_sig and same_comp
    allok = allok and ok
    print('%s %s pic=%s haz=%s sig=%s comp=%s  name=%s' % (
        mid, 'MATCH' if ok else 'DIFF',
        [p['code'] for p in a['pictograms']],
        same_haz, same_sig, same_comp, a['productName']))
print('')
print('CONSISTENCY_OK' if allok else 'CONSISTENCY_FAILED')