import io
p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/MsdsLabelPdfController.java'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(10)
broken = '        response.setHeader("Content-Disposition", "attachment; filename="" + encoded + ""; filename*=UTF-8''"' + NL + '                + encoded);'
good = '        response.setHeader("Content-Disposition",' + NL + '                "attachment; filename=\\" + encoded + \\"; filename*=UTF-8''" + encoded);'
assert broken in s, 'broken header line not found'
s = s.replace(broken, good, 1)
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('HEADER_FIXED')
print([l for l in s.split(NL) if 'Content-Disposition' in l or 'attachment' in l])
