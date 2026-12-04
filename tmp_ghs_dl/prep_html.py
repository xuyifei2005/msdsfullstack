# -*- coding: utf-8 -*-
import io, json, urllib.request, base64, os

def get_json(p):
    req = urllib.request.Request('http://localhost:18081' + p)
    with urllib.request.urlopen(req, timeout=25) as r:
        return json.loads(r.read().decode('utf-8'))

def get_bytes(p):
    req = urllib.request.Request('http://localhost:18081' + p)
    with urllib.request.urlopen(req, timeout=25) as r:
        return r.read()

ghs_dir = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/static/images/ghs'

def ghs_b64(code):
    with open(os.path.join(ghs_dir, code + '.png'), 'rb') as f:
        return 'data:image/png;base64,' + base64.b64encode(f.read()).decode()

qr_b64 = 'data:image/png;base64,' + base64.b64encode(get_bytes('/system/msds/label/public/qr/3057.png')).decode()

data = get_json('/system/msds/label/public/preview/3057')['data']
io.open(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl/label_data.json', 'w', encoding='utf-8').write(json.dumps(data, ensure_ascii=False))

print('saved data, name =', data['productName'])
print('pictograms =', [p['code'] for p in data['pictograms']])
print('ghs b64 lens =', [len(ghs_b64(p['code'])) for p in data['pictograms']])
print('qr b64 len =', len(qr_b64))