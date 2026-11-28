import urllib.request, urllib.parse, json, subprocess, sys, os, time

BASE = 'http://localhost:18081'

def http(url, data=None, headers=None, method=None, raw=False):
    req = urllib.request.Request(url, data=data, headers=headers or {}, method=method)
    with urllib.request.urlopen(req, timeout=300) as r:
        body = r.read()
        return body if raw else json.loads(body.decode('utf-8'))

for _ in range(40):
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

ids = [int(x) for x in sys.argv[1:]] or [4777]
for mid in ids:
    try:
        comp = http(BASE + '/system/msds/label/compliance/' + str(mid), headers=H)
        c = comp.get('data') or {}
        missing = [(m.get('element'), m.get('clause')) for m in (c.get('missing') or [])]
        print('MSDS', mid, 'pass=', c.get('pass'), 'missing=', missing[:9])
    except Exception as e:
        print('MSDS', mid, 'compliance error', e)
    for warn in (False, True):
        try:
            u = BASE + '/system/msds/label/pdf/' + str(mid) + ('?warnConfirmed=true' if warn else '')
            data = http(u, headers=H, raw=True)
            fn = 'tmp_ghs_dl/label_%d%s.pdf' % (mid, '_warn' if warn else '')
            open(fn, 'wb').write(data)
            print('  PDF_OK warn=%s' % warn, fn, len(data), 'bytes')
        except urllib.error.HTTPError as e:
            print('  PDF_ERR warn=%s' % warn, e.code, e.read().decode('utf-8','ignore')[:220])
        except Exception as e:
            print('  PDF_ERR warn=%s' % warn, e)
