# -*- coding: utf-8 -*-
import zxingcpp, io, json, urllib.request
from PIL import Image

im = Image.open(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl/mobile_qr.png')
print('qr png size', im.size)
res = zxingcpp.read_barcodes(im)
for r in res:
    print('DECODED ->', r.text, '| format', r.format)
assert res, 'decode failed'
assert res[0].text == 'http://localhost:3000/msds/detail/3057', res[0].text
print('QR MATCH OK')

# 不落库验证：记录请求前后 msds_label_element 的行数与 update_time
import subprocess
def q(sql):
    p = subprocess.run(['docker','exec','msdsmysql','sh','-c',
        'mysql -uroot -proot_password msds_dev -N -e "' + sql + '"'],
        capture_output=True, text=True)
    return p.stdout.strip()

before = q('SELECT COUNT(*), MAX(update_time) FROM msds_label_element')
print('before:', before)

for i in (3057, 4777, 3057):
    req = urllib.request.Request('http://localhost:18081/system/msds/label/public/preview/' + str(i))
    urllib.request.urlopen(req, timeout=25).read()

after = q('SELECT COUNT(*), MAX(update_time) FROM msds_label_element')
print('after :', after)
print('NO_WRITE_OK' if before == after else 'WROTE SOMETHING!')