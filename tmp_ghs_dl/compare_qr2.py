import io, segno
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
        if line.startswith('###CASE'): cur={'rows':[]}; blocks.append(cur)
        elif line and set(line) <= set('01'): cur['rows'].append(line)

ok = 0
for i, (content, ecc, ver, mask) in enumerate(cases):
    mine = blocks[i]['rows']
    qr = segno.make(content, error=ecc.lower(), version=ver, mask=mask, boost_error=False, mode='byte')
    ref = [''.join('1' if c else '0' for c in row) for row in qr.matrix]
    same = (mine == ref)
    if same: ok += 1
    print('case', i, 'ver', ver, 'ecc', ecc, 'mask', mask, 'IDENTICAL' if same else 'DIFF')
print('IDENTICAL_TOTAL', ok, '/', len(cases))
