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

got_s, _ = extract_bytes(segr, ver, mask)
ref, cap, rb = ref_codewords(content, ver, ecc)
first = next((k for k in range(len(ref)) if got_s[k] != ref[k]), -1)
print('seg-vs-ref firstDiff index =', first, ' (data codewords =', cap, ', ECC starts at', cap, ')')
print('ref  around:', ref[max(0,first-4):first+8].hex())
print('seg  around:', got_s[max(0,first-4):first+8].hex())
