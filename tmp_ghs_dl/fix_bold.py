import io
p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelPdfServiceImpl.java'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(10)
targets = [
 'L.drawText(dto.getProductEnglishName(), L.font, 2.4f * MM, C_TEXT, textW, L.left, true);',
 'L.drawText(dto.getMolecularFormula(), L.font, 2.4f * MM, C_TEXT, textW, L.left, true);',
 'L.drawText("补充说明：" + extra, L.font, 2.2f * MM, new Color(0x33, 0x41, 0x55), L.width, L.left, true);',
 'L.drawText(addr.toString(), L.font, 2.2f * MM, C_TEXT, leftW, cx, true);',
 'L.drawText("联系电话：" + sup.getPhone(), L.font, 2.2f * MM, C_TEXT, leftW, cx, true);',
 'L.drawText("应急咨询电话：" + sup.getEmergencyPhone(), L.font, 2.2f * MM, C_DANGER, leftW, cx, true);',
 'L.drawText(prompt, L.font, 1.8f * MM, C_MUTED, qrSide, qrX, true);',
 'L.drawText(dto.getMsdsPrompt(), L.font, 2f * MM, C_MUTED, cw, cx, true);',
]
for t in targets:
    if t in s:
        s = s.replace(t, t[:-len('true);')] + 'false);', 1)
    else:
        print('MISS', t[:60])
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('BOLD_FLAGS_FIXED true_count=', s.count(', true);'), 'false_count=', s.count(', false);'))
