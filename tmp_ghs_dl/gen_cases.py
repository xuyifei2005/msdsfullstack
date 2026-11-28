import qrcode.base as base, qrcode.constants as C
levels = {'L':C.ERROR_CORRECT_L,'M':C.ERROR_CORRECT_M,'Q':C.ERROR_CORRECT_Q,'H':C.ERROR_CORRECT_H}
def cap(v, lv):
    return sum(rb.data_count for rb in base.rs_blocks(v, levels[lv]))
def pick(nbytes, lv, minver=1):
    for v in range(minver, 41):
        if (4 + 8 + nbytes*8) <= cap(v, lv)*8:
            return v
    return None

cases = [
    ("http://localhost:18081/msds/3021", "M", 3, 0),
    ("http://localhost:18081/msds/3021", "M", 3, 5),
    ("MSDS-2026-1128-0001", "L", 2, 2),
    ("A"*100, "Q", None, 3),
    ("chemicalsafetylabel-2026", "H", 7, 4),
    ("x"*300, "L", 12, 1),
    ("\u5371\u5316\u54c1\u6807\u7b7e-\u786c\u9178-\u6d4b\u8bd5", "M", 3, 1),
    ("B"*1100, "L", None, 6),
    ("C"*60, "Q", None, 4),
]
final = []
for content, lv, ver, mask in cases:
    if ver is None:
        ver = pick(len(content.encode('utf-8')), lv, 26 if lv=="L" and len(content)>1000 else 1)
    final.append((content, lv, ver, mask))
    print('case ver', ver, lv, 'len', len(content), 'cap', cap(ver, lv))
open('tmp_ghs_dl/qr_cases.tsv','w',encoding='utf-8').write(chr(10).join(chr(9).join([c,l,str(v),str(m)]) for c,l,v,m in final) + chr(10))
