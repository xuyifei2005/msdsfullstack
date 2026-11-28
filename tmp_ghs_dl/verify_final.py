import urllib.request, json, subprocess, time
import fitz, zxingcpp
from PIL import Image

BASE = 'http://localhost:18081'

def http(url, data=None, headers=None, method=None, raw=False):
    req = urllib.request.Request(url, data=data, headers=headers or {}, method=method)
    with urllib.request.urlopen(req, timeout=300) as r:
        body = r.read()
        return body if raw else json.loads(body.decode('utf-8'))

for _ in range(90):
    try:
        http(BASE + '/captchaImage'); break
    except Exception: time.sleep(3)

caps = http(BASE + '/captchaImage'); uuid = caps.get('uuid')
raw = subprocess.check_output(['docker','exec','msdsredis','redis-cli','GET','captcha_codes:' + uuid]).decode('utf-8','ignore')
code = ''.join(ch for ch in raw if ch.isdigit())
login = http(BASE + '/login', data=json.dumps({'username':'admin','password':'admin123','code':code,'uuid':uuid}).encode('utf-8'), headers={'Content-Type':'application/json'})
H = {'Authorization': 'Bearer ' + login['token']}
J = {'Authorization': 'Bearer ' + login['token'], 'Content-Type': 'application/json'}
print('LOGIN_OK')

mid = 3057
comp = http(BASE + '/system/msds/label/compliance/' + str(mid), headers=H)
c = comp.get('data') or {}
print('COMPLIANCE', mid, 'pass=', c.get('pass'), 'missing=', [m.get('element') for m in (c.get('missing') or [])])

# 带警示输出（当前库内企业信息未补齐，属预期阻断场景）
data = http(BASE + '/system/msds/label/pdf/' + str(mid) + '?warnConfirmed=true', headers=H, raw=True)
open('tmp_ghs_dl/verify_single.pdf','wb').write(data)
doc = fitz.open('tmp_ghs_dl/verify_single.pdf')
page = doc[0]
pix = page.get_pixmap(dpi=200); pix.save('tmp_ghs_dl/verify_single.png')
print('SINGLE_PDF bytes=', len(data), 'page_pt=', round(page.rect.width,1), round(page.rect.height,1))
rect = page.rect
clip = fitz.Rect(rect.width*0.60, rect.height*0.60, rect.width, rect.height)
p2 = page.get_pixmap(dpi=300, clip=clip); p2.save('tmp_ghs_dl/verify_qr.png')
res = zxingcpp.read_barcode(Image.open('tmp_ghs_dl/verify_qr.png'))
print('QR_IN_PDF:', res.text if res else None)
doc.close()

# 阻断场景（未带警示）
try:
    bad = http(BASE + '/system/msds/label/pdf/' + str(mid), headers=H, raw=True)
    print('BLOCKED_RAW_HEAD:', bad[:40])
except urllib.error.HTTPError as e:
    print('BLOCKED_OK', e.code, e.read().decode('utf-8','ignore')[:120])

# 卷标连续纸（修复后：每页一张标签）
ids = [3057, 3058, 3246, 3247]
roll = http(BASE + '/system/msds/label/pdf/batch', data=json.dumps({'msdsIds': ids, 'mode': 'roll', 'warnConfirmed': True}).encode('utf-8'), headers=J, method='POST', raw=True)
if roll[:5] == b'%PDF-':
    open('tmp_ghs_dl/verify_roll.pdf','wb').write(roll)
    d = fitz.open('tmp_ghs_dl/verify_roll.pdf')
    p0 = d[0]
    px = p0.get_pixmap(dpi=150); px.save('tmp_ghs_dl/verify_roll.png')
    print('ROLL_PDF bytes=', len(roll), 'pages=', d.page_count, 'page_pt=', round(p0.rect.width,1), round(p0.rect.height,1))
    d.close()

a4 = http(BASE + '/system/msds/label/pdf/batch', data=json.dumps({'msdsIds': ids, 'mode': 'a4', 'warnConfirmed': True}).encode('utf-8'), headers=J, method='POST', raw=True)
if a4[:5] == b'%PDF-':
    open('tmp_ghs_dl/verify_a4.pdf','wb').write(a4)
    d = fitz.open('tmp_ghs_dl/verify_a4.pdf')
    p0 = d[0]
    px = p0.get_pixmap(dpi=120); px.save('tmp_ghs_dl/verify_a4.png')
    print('A4_PDF bytes=', len(a4), 'pages=', d.page_count, 'page_pt=', round(p0.rect.width,1), round(p0.rect.height,1))
    d.close()
