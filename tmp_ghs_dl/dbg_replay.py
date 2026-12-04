# -*- coding: utf-8 -*-
import io
p = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl/test_preview_replay.js'
t = io.open(p, encoding='utf-8').read()

old = "  for (const id of [3057, 4777]) {",
new = "  const raw0 = await fetchJson('/system/msds/label/public/preview/3057');" + chr(10) +
       "  console.log('RAW keys', Object.keys(raw0), 'data type', typeof raw0.data, 'code', raw0.code);" + chr(10) +
       "  for (const id of [3057, 4777]) {",
assert old in t
t = t.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8', newline='').write(t)
print('patched')