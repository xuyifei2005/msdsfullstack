# -*- coding: utf-8 -*-
import json, urllib.request, io

def get(url):
    req = urllib.request.Request(url, headers={'User-Agent': 'test'})
    with urllib.request.urlopen(req, timeout=25) as r:
        return r.status, r.read()

base = 'http://localhost:18081'

# 1) 匿名访问标签预览
st, body = get(base + '/system/msds/label/public/preview/3057')
d = json.loads(body.decode('utf-8'))
lab = d['data']
print('HTTP', st, 'code', d['code'])
print('name', lab['productName'], '| signal', lab['signalWord'])
print('pictograms', [(p['code'], p['name']) for p in lab['pictograms']])
print('hazardStatements', lab['hazardStatements'])
print('supplier', json.dumps(lab['supplier'], ensure_ascii=False))
print('qrUrl', lab['msdsQrUrl'])
c = lab['compliance']
print('compliance pass', c['pass'], 'missing', len(c['missing']), 'warnings', len(c['warnings']))
for m in c['missing']:
    print('   MISSING', m['element'], m['clause'], 'blocking=', m['blocking'])

# 2) 确认未落库：要素行的 rule_version / update_time 不应被本次请求改动
st2, body2 = get(base + '/system/msds/label/public/preview/4777')
d2 = json.loads(body2.decode('utf-8'))
print('4777 name', d2['data']['productName'], 'pictos', [p['code'] for p in d2['data']['pictograms']])

# 3) 二维码 PNG
st3, png = get(base + '/system/msds/label/public/qr/3057.png')
open(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl/mobile_qr.png', 'wb').write(png)
print('QR HTTP', st3, 'bytes', len(png), 'magic', png[:8])

# 4) 象形图 svgUrl 是 PC 静态路径，移动端用本地 PNG（已在小程序 static/images/ghs）