# -*- coding: utf-8 -*-
import io

pj = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/pages.json'
txt = io.open(pj, 'rb').read().decode('utf-8')
NL = chr(13) + chr(10) if (chr(13) + chr(10)) in txt else chr(10)
print('CRLF:', NL == chr(13) + chr(10))

if 'pages/label/preview' in txt:
    print('ALREADY REGISTERED')
else:
    anchor = '"path": "pages/document/detail"'
    assert anchor in txt, 'anchor missing'
    i = txt.index(anchor)
    start = txt.rindex('{', 0, i)
    lines = [
        '  {',
        '    "path": "pages/label/preview",',
        '    "style": {',
        '      "navigationBarTitleText": "危化品标签",',
        '      "navigationStyle": "custom"',
        '    }',
        '  },',
    ]
    block = NL.join(lines) + NL
    txt = txt[:start] + block + txt[start:]
    io.open(pj, 'w', encoding='utf-8', newline='').write(txt)
    print('PAGES.JSON PATCHED')

txt2 = io.open(pj, encoding='utf-8').read()
i = txt2.index('pages/label/preview')
print(repr(txt2[i-40:i+200]))