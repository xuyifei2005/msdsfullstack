import io
p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelPdfServiceImpl.java'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(10)
s = s.replace('import org.apache.pdfbox.pdmodel.font.PDType0Font.RenderingMode;',
              'import org.apache.pdfbox.pdmodel.font.PDTextRenderingMode;', 1)
s = s.replace('RenderingMode.FILL_AND_STROKE', 'PDTextRenderingMode.FILL_AND_STROKE')
s = s.replace('RenderingMode.FILL;', 'PDTextRenderingMode.FILL;')
s = s.replace('Map<String, Object> editable, PDFont bold, PDFont regular,',
              'Map<String, Object> editable, PDFont cjk,')
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('FIXED import=', 'PDTextRenderingMode' in s, 'sig=', 'Map<String, Object> editable, PDFont cjk,' in s)
