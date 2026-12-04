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

print('=== 1. 移动端公开接口（匿名） ===')
for path in ['/system/msds/label/public/preview/3057',
             '/system/msds/label/public/preview/4777',
             '/system/msds/label/public/qr/3057.png']:
    st, body = raw(BASE + path)
    ct = 'png' if body[:4] == b'\x89PNG' else 'json'
    print('  %-52s -> %s (%s, %d bytes)' % (path, st, ct, len(body)))

print('')
print('=== 2. 写接口仍受保护（移动端不得有写路径） ===')
for path, method in [('/system/msds/label/design', 'POST'),
                     ('/system/msds/label/print-log', 'POST'),
                     ('/system/msds/label/public/preview/3057', 'POST')]:
    st, body = raw(BASE + path, b'{}', {'Content-Type': 'application/json'})
    ok = st != 200
    print('  %-46s %s -> %s %s' % (path, method, st, 'BLOCKED_OK' if ok else '!!! ALLOWED'))

print('')
print('=== 3. PC 端带权限接口仍需登录（未被新接口旁路） ===')
st, body = raw(BASE + '/system/msds/label/preview/3057')
print('  /system/msds/label/preview/3057 ->', st, '(401/403 = 正确)')

print('')
print('=== 4. 不落库复核（三次请求前后对比） ===')
def q(sql):
    p = subprocess.run(['docker','exec','msdsmysql','sh','-c',
        'mysql -uroot -proot_password msds_dev -N -e "' + sql + '"'],
        capture_output=True, text=True)
    return p.stdout.strip()

before = q('SELECT COUNT(*), IFNULL(MAX(update_time),0) FROM msds_label_element')
for _ in range(3):
    raw(BASE + '/system/msds/label/public/preview/3057')
after = q('SELECT COUNT(*), IFNULL(MAX(update_time),0) FROM msds_label_element')
print('  before:', before)
print('  after :', after)
print('  NO_WRITE_OK' if before == after else '  !!! WROTE')

print('')
print('=== 5. 企业档案表与归档表未被污染 ===')
print('  msds_label_supplier     :', q('SELECT COUNT(*) FROM msds_label_supplier'))
print('  msds_label_pdf_archive  :', q('SELECT COUNT(*) FROM msds_label_pdf_archive'))