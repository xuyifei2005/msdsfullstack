import io
p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelPdfServiceImpl.java'
s = io.open(p, encoding='utf-8', newline='').read()
NL = chr(10)

helper = '''    /** 文本宽度（PDFBox 2.x 的 getStringWidth 抛 IOException，统一兜底为 0） */
    private static float textWidth(PDFont font, String text, float size)
    {
        try
        {
            return font.getStringWidth(text) / 1000f * size;
        }
        catch (IOException e)
        {
            return 0f;
        }
    }

'''
anchor = '    /**' + NL + '     * 版式游标（cs 为 null 时仅测算高度，不落笔）' + NL + '     */'
if 'private static float textWidth' not in s:
    assert anchor in s, 'layout anchor missing'
    s = s.replace(anchor, helper.replace(chr(10), NL) + anchor, 1)
s = s.replace('float keyW = bold.getStringWidth(key) / 1000f * size;', 'float keyW = textWidth(bold, key, size);')
s = s.replace('if (font.getStringWidth(candidate) / 1000f * size > maxWidth && line.length() > 0)',
              'if (textWidth(font, candidate, size) > maxWidth && line.length() > 0)')
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('WIDTH_FIXED helper=', 'textWidth(bold, key, size)' in s, 'wrap=', 'textWidth(font, candidate, size)' in s)
