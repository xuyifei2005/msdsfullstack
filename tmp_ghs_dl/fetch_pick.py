# -*- coding: utf-8 -*-
import json, urllib.request
req = urllib.request.Request('http://localhost:18081/system/msds/public/list?productName=' + urllib.parse.quote('硫酸') + '&pageNum=1&pageSize=5')
import urllib.parse
req = urllib.request.Request('http://localhost:18081/system/msds/public/list?productName=' + urllib.parse.quote('硫酸') + '&pageNum=1&pageSize=5')
d = json.loads(urllib.request.urlopen(req, timeout=25).read().decode('utf-8'))
rows = [{'productName': r.get('productName'), 'casNumber': r.get('casNumber')} for r in (d.get('rows') or [])]
import io
io.open(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl/pick_rows.json', 'w', encoding='utf-8').write(json.dumps(rows, ensure_ascii=False))
print('rows', len(rows), [r['productName'] for r in rows])