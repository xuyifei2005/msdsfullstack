import io
from PIL import Image
import zxingcpp

cases = []
with io.open('tmp_ghs_dl/qr_cases.tsv', encoding='utf-8') as f:
    for line in f:
        line = line.rstrip('\n')
        if not line.strip(): continue
        p = line.split('\t')
        cases.append((p[0], p[1], int(p[2]), int(p[3])))

blocks = []
cur = None
with io.open('tmp_ghs_dl/qr_out.txt', encoding='utf-8') as f:
    for line in f:
        line = line.strip()
        if line.startswith('###CASE'):
            cur = {'rows': [], 'header': line}; blocks.append(cur)
        elif line and set(line) <= set('01'):
            cur['rows'].append(line)

ok = 0
for i, (content, ecc, ver, mask) in enumerate(cases):
    rows = blocks[i]['rows']
    n = len(rows)
    scale = 8
    quiet = 4
    size = (n + quiet*2) * scale
    img = Image.new('L', (size, size), 255)
    px = img.load()
    for y in range(n):
        for x in range(n):
            if rows[y][x] == '1':
                for dy in range(scale):
                    for dx in range(scale):
                        px[(x+quiet)*scale+dx, (y+quiet)*scale+dy] = 0
    img.save('tmp_ghs_dl/qr_case_%d.png' % i)
    res = zxingcpp.read_barcode(img)
    decoded = res.text if res else None
    good = (decoded == content)
    if good: ok += 1
    print('case', i, blocks[i]['header'], 'size', n, 'DECODE', 'OK' if good else 'FAIL',
          repr((decoded or '')[:40]))
print('DECODED_OK', ok, '/', len(cases))
