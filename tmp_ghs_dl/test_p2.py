import urllib.request, json, subprocess, time, os
import fitz

BASE = 'http://localhost:18081'

def http(url, data=None, headers=None, method=None, raw=False):
    req = urllib.request.Request(url, data=data, headers=headers or {}, method=method)
    with urllib.request.urlopen(req, timeout=300) as r:
        body = r.read()
        return body if raw else json.loads(body.decode('utf-8'))

for _ in range(80):
    try:
        http(BASE + '/captchaImage'); break
    except Exception: time.sleep(3)

caps = http(BASE + '/captchaImage'); uuid = caps.get('uuid')
raw = subprocess.check_output(['docker','exec','msdsredis','redis-cli','GET','captcha_codes:' + uuid]).decode('utf-8','ignore')
code = ''.join(ch for ch in raw if ch.isdigit())
login = http(BASE + '/login', data=json.dumps({'username':'admin','password':'admin123','code':code,'uuid':uuid}).encode('utf-8'), headers={'Content-Type':'application/json'})
token = login['token']
H = {'Authorization': 'Bearer ' + token}
J = {'Authorization': 'Bearer ' + token, 'Content-Type': 'application/json'}
print('LOGIN_OK')

mid = 3057

# 1) 单张 PDF（含二维码）
data = http(BASE + '/system/msds/label/pdf/' + str(mid), headers=H, raw=True)
open('tmp_ghs_dl/final_single.pdf','wb').write(data)
doc = fitz.open('tmp_ghs_dl/final_single.pdf')
page = doc[0]
pix = page.get_pixmap(dpi=200); pix.save('tmp_ghs_dl/final_single.png')
print('SINGLE_PDF bytes=', len(data), 'pages=', doc.page_count, 'size_pt=', round(page.rect.width,1), round(page.rect.height,1))
print('TEXT_TAIL:', page.get_text().strip().replace(chr(10),' | ')[-260:])
imgs = page.get_images()
print('IMAGES_ON_PAGE:', len(imgs))
doc.close()

# 2) A4 拼版
ids = [3057, 3058, 3246, 3247]
b1 = http(BASE + '/system/msds/label/pdf/batch', data=json.dumps({'msdsIds': ids, 'mode': 'a4'}).encode('utf-8'), headers=J, method='POST', raw=True)
if b1[:5] == b'%PDF-':
    open('tmp_ghs_dl/final_a4.pdf','wb').write(b1)
    d = fitz.open('tmp_ghs_dl/final_a4.pdf')
    p0 = d[0]; px = p0.get_pixmap(dpi=110); px.save('tmp_ghs_dl/final_a4.png')
    print('A4_PDF bytes=', len(b1), 'pages=', d.page_count, 'page_pt=', round(p0.rect.width,1), round(p0.rect.height,1), '-> png', px.width, px.height)
    d.close()
else:
    print('A4_ERR', b1[:300])

# 3) 卷标连续纸
b2 = http(BASE + '/system/msds/label/pdf/batch', data=json.dumps({'msdsIds': ids, 'mode': 'roll'}).encode('utf-8'), headers=J, method='POST', raw=True)
if b2[:5] == b'%PDF-':
    open('tmp_ghs_dl/final_roll.pdf','wb').write(b2)
    d = fitz.open('tmp_ghs_dl/final_roll.pdf')
    p0 = d[0]; px = p0.get_pixmap(dpi=110); px.save('tmp_ghs_dl/final_roll.png')
    print('ROLL_PDF bytes=', len(b2), 'pages=', d.page_count, 'page_pt=', round(p0.rect.width,1), round(p0.rect.height,1))
    d.close()
else:
    print('ROLL_ERR', b2[:300])

# 4) 归档
ar = http(BASE + '/system/msds/label/pdf/archive', data=json.dumps({'msdsId': mid, 'editable': {'batchNo':'B20261128-01','productionDate':'2026-11-28','shift':'白班','showQrCode':True}}).encode('utf-8'), headers=J, method='POST')
print('ARCHIVE', json.dumps(ar, ensure_ascii=False)[:400])

# 5) 归档列表
al = http(BASE + '/system/msds/label/pdf/archive/list', headers=H)
print('ARCHIVE_LIST total=', al.get('total'), json.dumps(al.get('rows', [])[:1], ensure_ascii=False)[:300])
