import io
p = 'msdsPC/ruoyi-MsdsPc-react/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/MsdsLabelPdfServiceImpl.java'
s = io.open(p, encoding='utf-8', newline='').read()
s = s.replace("""            float originX, float originY, float wMm, float hMm)
    {""", """            float originX, float originY, float wMm, float hMm) throws IOException
    {""", 1)
s = s.replace("""            Map<String, Object> editable, float frameBottom, float cx, float cw)
    {""", """            Map<String, Object> editable, float frameBottom, float cx, float cw) throws IOException
    {""", 1)
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('THROWS_OK drawLabel=', 'float hMm) throws IOException' in s, 'drawFooter=', 'float cx, float cw) throws IOException' in s)
