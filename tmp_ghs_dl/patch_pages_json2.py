# -*- coding: utf-8 -*-
import io, json, collections

pj = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/pages.json'
txt = io.open(pj, 'rb').read().decode('utf-8')
data = json.loads(txt, object_pairs_hook=collections.OrderedDict)

if any(p.get('path') == 'pages/label/preview' for p in data['pages']):
    print('ALREADY')
else:
    newp = collections.OrderedDict([
        ('path', 'pages/label/preview'),
        ('style', collections.OrderedDict([
            ('navigationBarTitleText', '危化品标签'),
            ('navigationStyle', 'custom'),
        ])),
    ])
    # 插在 pages/document/detail 之前，保持页面顺序可读
    idx = next(i for i, p in enumerate(data['pages']) if p.get('path') == 'pages/document/detail')
    data['pages'].insert(idx, newp)
    out = json.dumps(data, ensure_ascii=False, indent=2)
    io.open(pj, 'w', encoding='utf-8', newline='').write(out + chr(10))
    print('PATCHED, pages =', len(data['pages']))

chk = json.load(io.open(pj, encoding='utf-8'))
paths = [p['path'] for p in chk['pages']]
i = paths.index('pages/label/preview')
print('around:', paths[i-1:i+2])
print('style:', json.dumps(chk['pages'][i], ensure_ascii=False))
print('tabbar ok:', chk['tabBar']['list'][0]['pagePath'])