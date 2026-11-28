import io
p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelPdfServiceImpl.java'
s = io.open(p, encoding='utf-8', newline='').read()
s = s.replace('import org.apache.pdfbox.pdmodel.font.PDTextRenderingMode;',
              'import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;', 1)
s = s.replace('PDTextRenderingMode.FILL_AND_STROKE', 'RenderingMode.FILL_AND_STROKE')
s = s.replace('PDTextRenderingMode.FILL;', 'RenderingMode.FILL;')
s = s.replace('drawLabel(doc, cs, dto, editable, cjk, cjk, ', 'drawLabel(doc, cs, dto, editable, cjk, ')
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('FIXED import=', 'graphics.state.RenderingMode' in s, 'calls=', s.count('drawLabel(doc, cs, dto, editable, cjk,'))
