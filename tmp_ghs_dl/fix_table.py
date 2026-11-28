from qrcode.base import rs_blocks
import qrcode.constants as C
levels = [C.ERROR_CORRECT_L, C.ERROR_CORRECT_M, C.ERROR_CORRECT_Q, C.ERROR_CORRECT_H]
def fmt(x):
    if isinstance(x, list):
        return '{' + ', '.join(fmt(i) for i in x) + '}'
    return str(x)
rows = []
for v in range(1, 41):
    per_level = []
    for lv in levels:
        blocks = rs_blocks(v, lv)
        per_level.append([[int(b.total_count), int(b.data_count)] for b in blocks])
    rows.append(fmt(per_level))
NL = chr(10)
body = (',' + NL).join('        ' + r for r in rows)
table = '{' + NL + body + NL + '    }'
assert '},' in table and table.count('},') >= 39, 'separator check failed'
path = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/util/QrCodeEncoder.java'
src = open(path, encoding='utf-8').read()
marker = 'private static final int[][][] BLOCKS = '
start = src.index(marker)
end = src.index('};', start) + 2
src = src[:start] + marker + table + ';' + src[end:]
open(path, 'w', encoding='utf-8').write(src)
i = src.index(marker)
print(repr(src[i:i+220]))
