import io
p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelPdfServiceImpl.java'
s = io.open(p, encoding='utf-8', newline='').read()
s = s.replace('drawLabel(doc, cs, dtos.get(i), editable, bold, regular, ', 'drawLabel(doc, cs, dtos.get(i), editable, cjk, ')
s = s.replace('drawLabel(doc, cs, dtos.get(idx), editable, bold, regular, ', 'drawLabel(doc, cs, dtos.get(idx), editable, cjk, ')
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('FIXED bold_regular_left=', s.count('bold, regular'))
