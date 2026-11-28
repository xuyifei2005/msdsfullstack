import io, segno
import qrcode.base as base, qrcode.util as util
from qrcode.util import BitBuffer
import qrcode.constants as C

def align_positions(version, n):
    if version == 1: return []
    num_align = version // 7 + 2
    step = 26 if version == 32 else (version * 4 + num_align * 2 + 1) // (num_align * 2 - 2) * 2
    res = [0] * num_align
    res[0] = 6
    pos = n - 7
    for i in range(num_align - 1, 0, -1):
        res[i] = pos
        pos -= step
    return res

def mask_cond(mask, x, y):
    return [ (x+y)%2==0, y%2==0, x%3==0, (x+y)%3==0, (x//3+y//2)%2==0,
             x*y%2 + x*y%3 == 0, (x*y%2 + x*y%3)%2==0, ((x+y)%2 + x*y%3)%2==0 ][mask]

def function_map(version, n):
    func = [[False]*n for _ in range(n)]
    def mark(x,y):
        if 0<=x<n and 0<=y<n: func[y][x]=True
    for (ox,oy) in [(0,0),(n-7,0),(0,n-7)]:
        for dy in range(-1,8):
            for dx in range(-1,8): mark(ox+dx,oy+dy)
    for i in range(n): mark(6,i); mark(i,6)
    pos = align_positions(version, n)
    L = len(pos)
    for i,pi in enumerate(pos):
        for j,pj in enumerate(pos):
            if (i==0 and j==0) or (i==0 and j==L-1) or (i==L-1 and j==0): continue
            for dy in range(-2,3):
                for dx in range(-2,3): mark(pi+dx,pj+dy)
    for i in range(9): mark(8,i); mark(i,8)
    for i in range(8): mark(n-1-i,8); mark(8,n-1-i)
    if version >= 7:
        for i in range(18):
            a = n-11+i%3; b = i//3
            mark(a,b); mark(b,a)
    return func

def extract_bytes(matrix, version, mask):
    n = len(matrix)
    func = function_map(version, n)
    bits = []
    right = n-1
    while right >= 1:
        if right == 6: right = 5
        for vert in range(n):
            for j in range(2):
                x = right-j
                upward = ((right+1) & 2) == 0
                y = (n-1-vert) if upward else vert
                if not func[y][x]:
                    bit = matrix[y][x]
                    if mask_cond(mask, x, y): bit = not bit
                    bits.append(1 if bit else 0)
        right -= 2
    out = bytearray()
    for i in range(0, len(bits)//8*8, 8):
        b = 0
        for j in range(8): b = (b<<1) | bits[i+j]
        out.append(b)
    return bytes(out), len(bits)

def ref_codewords(content, version, ecc_char):
    lv = {'l':C.ERROR_CORRECT_L,'m':C.ERROR_CORRECT_M,'q':C.ERROR_CORRECT_Q,'h':C.ERROR_CORRECT_H}[ecc_char.lower()]
    rs_blocks = base.rs_blocks(version, lv)
    cap = sum(rb.data_count for rb in rs_blocks)
    bb = BitBuffer()
    raw = content.encode('utf-8')
    bb.put(0b0100, 4)
    bb.put(len(raw), 8 if version <= 9 else 16)
    for b in raw:
        bb.put(b, 8)
    capbits = cap*8
    bb.put(0, min(4, capbits - len(bb)))
    while len(bb) % 8: bb.put(0, 1)
    pad = 0xEC
    while len(bb.buffer) < cap:
        bb.buffer.append(pad); pad ^= 0xEC ^ 0x11
    return bytes(util.create_bytes(bb, rs_blocks)), cap, rs_blocks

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
    mine = [[c == '1' for c in row] for row in blocks[i]['rows']]
    got, nbits = extract_bytes(mine, ver, mask)
    ref, cap, rs_blocks = ref_codewords(content, ver, ecc)
    first = -1
    for k in range(min(len(got), len(ref))):
        if got[k] != ref[k]:
            first = k; break
    blkinfo = [(rb.total_count, rb.data_count) for rb in rs_blocks]
    print('case', i, 'ver', ver, 'ecc', ecc, 'bits', nbits, 'got', len(got), 'ref', len(ref),
          'cap', cap, 'blocks', blkinfo, 'firstDiff', first)
    if first >= 0:
        print('   got', got[max(0,first-2):first+5].hex(), 'ref', ref[max(0,first-2):first+5].hex())
