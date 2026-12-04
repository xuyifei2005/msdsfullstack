# -*- coding: utf-8 -*-
import json, urllib.request, subprocess, time, io

BASE = 'http://localhost:18081'

def raw(url, data=None, headers=None):
    req = urllib.request.Request(url, data=data, headers=headers or {})
    with urllib.request.urlopen(req, timeout=30) as r:
        return r.read()

def getj(path):
    return json.loads(raw(BASE + path).decode('utf-8'))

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
token = json.loads(raw(BASE + '/login', body, {'Content-Type':'application/json'}).decode('utf-8'))['token']
AUTH = {'Authorization': 'Bearer ' + token}

for mid, tag in [(4777, 'pending_all'), (3057, 'pending_partial')]:
    pdf = raw(BASE + '/system/msds/label/pdf/%d' % mid, None, AUTH)
    p = os.path.join(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl', 'label_%d_%s.pdf' % (mid, tag)) if False else None

import os
p = os.path.join(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl', 'label_%d_%s.pdf' % (mid, tag))
open(p, 'wb').write(pdf)
print('wrote', p, len(pdf), 'bytes')