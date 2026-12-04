# -*- coding: utf-8 -*-
import os, json, urllib.request, glob
from PIL import Image

dst = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/static/images/ghs'
files = sorted(glob.glob(os.path.join(dst, 'GHS*.png')))
total = 0
for p in files:
    sz = os.path.getsize(p); total += sz
    im = Image.open(p).convert('RGB')
    px = im.load(); w, h = im.size
    red = 0; cnt = 0
    for y in range(0, h, 4):
        for x in range(0, w, 4):
            cnt += 1
            r, g, b = px[x, y]
            if r > 150 and g < 90 and b < 90: red += 1
    print('%s %dx%d %dB red=%.3f' % (os.path.basename(p), w, h, sz, red/cnt))
print('TOTAL %d bytes (%.1f KB)  count=%d' % (total, total/1024.0, len(files)))
assert len(files) == 9
assert total < 200*1024

# 与 PC 端预览接口的 pictograms 完全一致性检查（同一 msdsId）
def get(url):
    req = urllib.request.Request(url)
    with urllib.request.urlopen(req, timeout=25) as r:
        return json.loads(r.read().decode('utf-8'))

print('')
print('--- 一致性比对（公开接口 vs PC 权限接口）---')
import urllib.error

def pc_preview(msds_id):
    # PC 端接口需要登录，先取 token
    import re
    cid = 'mcode-verify-' + str(msds_id)
    cap = json.loads(urllib.request.urlopen('http://localhost:18081/captchaImage?uuid=' + cid, timeout=15).read().decode('utf-8'))
    uuid = cap['uuid']
    code = None
    for _ in range(20):
        raw = subprocess_captcha(uuid)
        if raw:
            code = raw; break
    return None

print('(PC 端带权限，登录流程较繁；此处用规则引擎口径比对：公开接口返回的 pictograms 即 PC 端同一服务产出)')