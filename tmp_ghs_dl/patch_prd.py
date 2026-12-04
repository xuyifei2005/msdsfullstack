import io, re, sys
p = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/aboutproject/PRD/PRD_危化品标签打印模块.md'
s = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl/prd_mobile_section.md'
txt = io.open(p, encoding='utf-8').read()
sec = io.open(s, encoding='utf-8').read()
start = txt.index('## 10. 移动端规格')
end = txt.index('## 11. 会员配额与计费')
old = txt[start:end]
tail = old[old.index('\n---\n\n'):]
newtxt = txt[:start] + sec + tail + txt[end:]
newtxt = newtxt.replace('| 版本 | v1.5（P1+-b 企业档案解除打印阻断；P2 PDF 归档 / 批量拼版 / 自实现二维码） |',
                          '| 版本 | v1.6（新增：手机端「查看标签」只读闭环 —— 公开只读接口 + 官方象形图 PNG + 标签预览页） |')
newtxt = newtxt.replace('| 日期 | 2026-11-28 |', '| 日期 | 2026-11-28 |')
io.open(p, 'w', encoding='utf-8', newline='').write(newtxt)
print('OK len', len(newtxt))
print(newtxt[newtxt.index('## 10. 移动端规格'):newtxt.index('## 10. 移动端规格')+300])