import urllib.request, json, subprocess, time, os, sys
import fitz

BASE = 'http://localhost:18081'

def http(url, data=None, headers=None, method=None, raw=False):
    req = urllib.request.Request(url, data=data, headers=headers or {}, method=method)
    with urllib.request.urlopen(req, timeout=300) as r:
        body = r.read()
        return body if raw else json.loads(body.decode('utf-8'))

for _ in range(60):
    try:
        http(BASE + '/captchaImage'); break
    except Exception: time.sleep(3)

caps = http(BASE + '/captchaImage'); uuid = caps.get('uuid')
raw = subprocess.check_output(['docker','exec','msdsredis','redis-cli','GET','captcha_codes:' + uuid]).decode('utf-8','ignore')
code = ''.join(ch for ch in raw if ch.isdigit())
login = http(BASE + '/login', data=json.dumps({'username':'admin','password':'admin123','code':code,'uuid':uuid}).encode('utf-8'), headers={'Content-Type':'application/json'})
H = {'Authorization': 'Bearer ' + login['token']}

# 找已回填单位的化学品
q = "USE msds_dev; SELECT id, product_name FROM msds_main WHERE company_name = '高纯化工有限公司' LIMIT 8;"
open('tmp_ghs_dl/q_ids.sql','w',encoding='utf-8').write(q)
subprocess.run(['docker','cp','tmp_ghs_dl/q_ids.sql','msdsmysql:/tmp/q_ids.sql'], check=False)
out = subprocess.check_output(['docker','exec','msdsmysql','sh','-c','mysql -uroot -proot_password msds_dev -N < /tmp/q_ids.sql 2>/dev/null']).decode('utf-8','ignore')
ids = []
for line in out.strip().split(chr(10)):
    if line.strip():
        parts = line.split(chr(9))
        ids.append((int(parts[0]), parts[1]))
print('CANDIDATES', ids[:8])

best = None
for mid, name in ids:
    comp = http(BASE + '/system/msds/label/compliance/' + str(mid), headers=H)
    c = comp.get('data') or {}
    missing = [m.get('element') for m in (c.get('missing') or [])]
    print('MSDS', mid, name, 'pass=', c.get('pass'), 'missing=', missing[:6])
    if c.get('pass') and best is None:
        best = (mid, name)

if best:
    mid, name = best
    data = http(BASE + '/system/msds/label/pdf/' + str(mid), headers=H, raw=True)
    fn = 'tmp_ghs_dl/label_pass.pdf'
    open(fn, 'wb').write(data)
    doc = fitz.open(fn)
    page = doc[0]
    pix = page.get_pixmap(dpi=200)
    pix.save('tmp_ghs_dl/label_pass.png')
    print('PDF_OK', mid, name, len(data), 'bytes; page size pt=', page.rect.width, page.rect.height, '-> png', pix.width, 'x', pix.height)
    # 文本抽取（验证中文可提取）
    txt = page.get_text().strip().replace(chr(10), ' | ')
    print('TEXT:', txt[:400])
    doc.close()
else:
    print('NO_PASSING_CANDIDATE')
