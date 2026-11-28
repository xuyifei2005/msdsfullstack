import io, segno
exec(open('tmp_ghs_dl/diag2_qr.py', encoding='utf-8').read().split('cases = []')[0])

content, ecc, ver, mask = 'http://localhost:18081/msds/3021', 'M', 3, 0
blocks = []
cur = None
with io.open('tmp_ghs_dl/qr_out.txt', encoding='utf-8') as f:
    for line in f:
        line = line.strip()
        if line.startswith('###CASE'): cur={'rows':[]}; blocks.append(cur)
        elif line and set(line) <= set('01'): cur['rows'].append(line)
mine = [[c == '1' for c in row] for row in blocks[0]['rows']]

qr = segno.make(content, error='m', version=ver, mask=mask, boost_error=False, mode='byte')
segr = [[bool(c) for c in row] for row in qr.matrix]

print('  MINE                                   SEGNO                                   DIFF')
for y in range(len(mine)):
    a = ''.join('#' if mine[y][x] else '.' for x in range(len(mine)))
    b = ''.join('#' if segr[y][x] else '.' for x in range(len(segr)))
    d = ''.join('X' if mine[y][x] != segr[y][x] else '.' for x in range(len(mine)))
    print(a, ' ', b, ' ', d)

got_s, _ = extract_bytes(segr, ver, mask)
got_m, _ = extract_bytes(mine, ver, mask)
ref, cap, rb = ref_codewords(content, ver, ecc)
print('segnO extracted == ref ?', got_s == ref)
print('mine extracted == ref ?', got_m == ref)
print('ref head', ref[:12].hex())
print('seg head', got_s[:12].hex())
print('mine head', got_m[:12].hex())
