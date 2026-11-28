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
        if line.startswith('###CASE'):
            cur = {'rows': []}; blocks.append(cur)
        elif line and set(line) <= set('01'):
            cur['rows'].append(line)

for i, (content, ecc, ver, mask) in enumerate(cases):
    mine = blocks[i]['rows']
    matches = []
    for m in range(8):
        qr = segno.make(content, error=ecc.lower(), version=ver, mask=m, boost_error=False)
        ref = [''.join('1' if c else '0' for c in row) for row in qr.matrix]
        if ref == mine:
            matches.append(m)
    # 函数图形区域（定位/校正/分隔/时序）是否一致
    qr0 = segno.make(content, error=ecc.lower(), version=ver, mask=0, boost_error=False)
    ref0 = [''.join('1' if c else '0' for c in row) for row in qr0.matrix]
    n = len(mine)
    def region_diff(pts):
        d = 0
        for (x, y) in pts:
            if mine[y][x] != ref0[y][x]: d += 1
        return d
    fp = []
    for (ox, oy) in [(0,0),(n-7,0),(0,n-7)]:
        for dy in range(-1,8):
            for dx in range(-1,8):
                x,y = ox+dx, oy+dy
                if 0<=x<n and 0<=y<n: fp.append((x,y))
    timing = [(i2,6) for i2 in range(n)] + [(6,i2) for i2 in range(n)]
    print('case',i,'ecc',ecc,'ver',ver,'forcedMask',mask,'-> segnoMaskMatch',matches,
          'finderDiff', region_diff(fp), 'timingDiff', region_diff(timing))
