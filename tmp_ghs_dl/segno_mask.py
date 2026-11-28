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

for i, (content, ecc, ver, mask) in enumerate(cases):
    mine = blocks[i]['rows']
    try:
        qr = segno.make(content, error=ecc.lower(), version=ver, mask=mask, boost_error=False, mode='byte')
    except Exception as e:
        print('case', i, 'segno error', e); continue
    ref = [''.join('1' if c else '0' for c in row) for row in qr.matrix]
    print('case', i, 'requestedMask', mask, 'segno.qr.mask =', getattr(qr, 'mask', '?'),
          'version', qr.version, 'error', qr.error, 'identical', ref == mine)
