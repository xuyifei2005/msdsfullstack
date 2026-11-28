from qrcode.base import rs_blocks
import qrcode.constants as C
levels = [C.ERROR_CORRECT_L, C.ERROR_CORRECT_M, C.ERROR_CORRECT_Q, C.ERROR_CORRECT_H]
lines = []
for v in range(1, 41):
    per_level = []
    for lv in levels:
        blocks = rs_blocks(v, lv)
        per_level.append([[int(b.total_count), int(b.data_count)] for b in blocks])
    def fmt(x):
        if isinstance(x, list):
            return '{' + ', '.join(fmt(i) for i in x) + '}'
        return str(x)
    cells = ', '.join(fmt(c) for c in per_level)
    lines.append('        {' + cells + '}')
open('tmp_ghs_dl/rs_table.txt','w',encoding='utf-8').write('{,' + chr(10) + ',' + chr(10).join(lines) + '}')
print('ROWS=40')
print(lines[0])
print(lines[29])
