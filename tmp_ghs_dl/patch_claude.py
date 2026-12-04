# -*- coding: utf-8 -*-
import io

claude = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/CLAUDE.md'
sec_file = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl/claude_mobile_section.md'

t = io.open(claude, encoding='utf-8').read()
sec = io.open(sec_file, encoding='utf-8').read()

if '危化品标签 · 移动端「查看标签」只读闭环' in t:
    print('ALREADY PRESENT')
else:
    anchor = '### Port Mappings'
    i = t.index(anchor)
    t = t[:i] + sec + t[i:]
    io.open(claude, 'w', encoding='utf-8', newline='').write(t)
    print('CLAUDE.md PATCHED, len', len(t))

chk = io.open(claude, encoding='utf-8').read()
i = chk.index('危化品标签 · 移动端「查看标签」只读闭环')
print(chk[i-80:i+120])