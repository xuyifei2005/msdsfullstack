import io, shutil, os

fdir = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/resources/fonts'
outdir = 'tmp_ghs_dl/fonts_backup'
os.makedirs(outdir, exist_ok=True)
for name in ['NotoSansSC-Regular.ttf', 'NotoSansSC-Bold.ttf']:
    src = os.path.join(fdir, name)
    if os.path.exists(src):
        shutil.move(src, os.path.join(outdir, name))
        print('MOVED_OUT', name)
shutil.copy('tmp_ghs_dl/NotoSansSC-VF.ttf', os.path.join(fdir, 'NotoSansSC-VF.ttf'))
print('FONT_DIR', os.listdir(fdir))

p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelPdfServiceImpl.java'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(10)

s = s.replace('import org.apache.pdfbox.pdmodel.font.PDFont;',
              'import org.apache.pdfbox.pdmodel.font.PDFont;' + NL + 'import org.apache.pdfbox.pdmodel.font.PDType0Font.RenderingMode;', 1)
s = s.replace('PDFont bold = loadFont(doc, "/fonts/NotoSansSC-Bold.ttf");' + NL + '            PDFont regular = loadFont(doc, "/fonts/NotoSansSC-Regular.ttf");',
              'PDFont cjk = loadFont(doc, "/fonts/NotoSansSC-VF.ttf");', 1)
s = s.replace('PDFont bold = loadFont(doc, "/fonts/NotoSansSC-Bold.ttf");' + NL + '        PDFont regular = loadFont(doc, "/fonts/NotoSansSC-Regular.ttf");',
              'PDFont cjk = loadFont(job_font_placeholder);', 1)
s = s.replace('PDFont cjk = loadFont(job_font_placeholder);', 'PDFont cjk = loadFont(doc, "/fonts/NotoSansSC-VF.ttf");', 1)
s = s.replace('new Layout(cs, bold, regular)', 'new Layout(cs, cjk)')
s = s.replace('new Layout(null, bold, regular)', 'new Layout(null, cjk)')
s = s.replace('drawLabel(doc, cs, dto, editable, bold, regular, ', 'drawLabel(doc, cs, dto, editable, cjk, cjk, ')
s = s.replace('L.bold', 'L.font').replace('L.regular', 'L.font')
s = s.replace('final PDFont bold;' + NL + '        final PDFont regular;', 'final PDFont font;')
s = s.replace('Layout(PDPageContentStream cs, PDFont bold, PDFont regular)' + NL + '        {' + NL + '            this.cs = cs;' + NL + '            this.bold = bold;' + NL + '            this.regular = regular;',
              'Layout(PDPageContentStream cs, PDFont font)' + NL + '        {' + NL + '            this.cs = cs;' + NL + '            this.font = font;')
s = s.replace('float drawText(String text, PDFont font, float size, Color color, float maxWidth, float x)',
              'float drawText(String text, PDFont font, float size, Color color, float maxWidth, float x, boolean bold)')
s = s.replace('cs.setFont(font, size);' + NL + '                        cs.setNonStrokingColor(color);',
              'cs.setFont(font, size);' + NL + '                        cs.setNonStrokingColor(color);' + NL + '                        cs.setStrokingColor(color);' + NL + '                        if (bold)' + NL + '                        {' + NL + '                            cs.setRenderingMode(RenderingMode.FILL_AND_STROKE);' + NL + '                            cs.setLineWidth(Math.max(0.15f, size * 0.035f));' + NL + '                        }' + NL + '                        else' + NL + '                        {' + NL + '                            cs.setRenderingMode(RenderingMode.FILL);' + NL + '                        }')
s = s.replace('cs.setFont(bold, size);' + NL + '                    cs.setNonStrokingColor(C_BLACK);',
              'cs.setFont(font, size);' + NL + '                    cs.setNonStrokingColor(C_BLACK);' + NL + '                    cs.setStrokingColor(C_BLACK);' + NL + '                    cs.setRenderingMode(RenderingMode.FILL_AND_STROKE);' + NL + '                    cs.setLineWidth(Math.max(0.15f, size * 0.035f));')
s = s.replace('float keyW = textWidth(bold, key, size);', 'float keyW = textWidth(font, key, size);')
s = s.replace('drawText(value, regular, size, color, valW, left);', 'drawText(value, font, size, color, valW, left, false);')

lines = s.split(NL)
for i, line in enumerate(lines):
    if 'L.drawText(' in line and 'boolean bold' not in line:
        st = line.rstrip()
        if st.endswith(');'):
            lines[i] = st[:-2] + ', true);'
s = NL.join(lines)
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('JAVA_PATCHED font_refs=', s.count('L.font'), 'renderMode=', s.count('FILL_AND_STROKE'), 'drawText_calls=', s.count('L.drawText('))
