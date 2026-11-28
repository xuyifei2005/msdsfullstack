import io
p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelPdfServiceImpl.java'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(10)
old = '            PDFont bold = loadFont(doc, "/fonts/NotoSansSC-Bold.ttf");' + NL + '            PDFont regular = loadFont(doc, "/fonts/NotoSansSC-Regular.ttf");'
assert old in s, 'batch font load not found'
s = s.replace(old, '            PDFont cjk = loadFont(doc, "/fonts/NotoSansSC-VF.ttf");', 1)
s = s.replace('RenderingMode.FILL_AND_STROKE', 'RenderingMode.FILL_STROKE')
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('FIXED cjk_loads=', s.count('loadFont(doc, "/fonts/NotoSansSC-VF.ttf")'), 'fillstroke=', s.count('FILL_STROKE'), 'old_font_refs=', s.count('NotoSansSC-Bold'))
