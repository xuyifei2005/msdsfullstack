# -*- coding: utf-8 -*-
import io
p = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl/test_preview_replay.js'
t = io.open(p, encoding='utf-8').read()
anchor = "const VUE = path.join("
assert anchor in t
t = t.replace(anchor, "global.__fetch = fetchJson;" + chr(10) + chr(10) + anchor, 1)
io.open(p, 'w', encoding='utf-8', newline='').write(t)
print('patched')