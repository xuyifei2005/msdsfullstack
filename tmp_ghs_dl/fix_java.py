import io
p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelPdfServiceImpl.java'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(10)
if 'import java.math.BigDecimal;' not in s:
    s = s.replace('import java.io.InputStream;', 'import java.io.InputStream;' + NL + 'import java.math.BigDecimal;', 1)
s = s.replace('cs.setColor(', 'cs.setNonStrokingColor(')
s = s.replace('cs.setNonStrokingColor(C_BLACK);' + NL + '        cs.setLineWidth(BORDER_MM * MM);',
              'cs.setStrokingColor(C_BLACK);' + NL + '        cs.setNonStrokingColor(C_BLACK);' + NL + '        cs.setLineWidth(BORDER_MM * MM);')
s = s.replace('cs.setNonStrokingColor(C_BLACK);' + NL + '        cs.setLineWidth(0.25f * MM);',
              'cs.setStrokingColor(C_BLACK);' + NL + '        cs.setNonStrokingColor(C_BLACK);' + NL + '        cs.setLineWidth(0.25f * MM);')
old = 'return PDImageXObject.createFromByteArray(doc, in);'
new = ('byte[] bytes = in.readAllBytes();' + NL + '            return PDImageXObject.createFromByteArray(doc, bytes, "png");')
assert old in s, 'createFromByteArray call not found'
s = s.replace(old, new, 1)
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('JAVA_PATCHED bigdecimal=', 'import java.math.BigDecimal;' in s, 'setColor_left=', s.count('cs.setColor('), 'img_fixed=', new in s)
