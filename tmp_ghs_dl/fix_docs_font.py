import io
BT = chr(96)

p = 'CLAUDE.md'
s = io.open(p, encoding='utf-8', newline='').read()
old = '- **容器无任何 CJK 字体**（只有 DejaVu）→ 必须自带字体：内嵌 Noto Sans SC（OFL 1.1）静态 TTF（@@ruoyi-system/src/main/resources/fonts/@@），PDFBox 运行时子集内嵌；不依赖系统字体。'.replace('@@', BT)
new = ('- **容器无任何 CJK 字体**（只有 DejaVu）→ 必须自带字体：内嵌 **Noto Sans SC 可变字体**（OFL 1.1，@@ruoyi-system/src/main/resources/fonts/NotoSansSC-VF.ttf@@，17MB），'
       'PDFBox 运行时子集内嵌；不依赖系统字体。**注意**：@@@expo-google-fonts@@ 的 @@NotoSansSC_400Regular.ttf@@ 虽是 @@.ttf@@ 后缀但实为 **OpenType CFF**（无 loca 表），'
       'PDFBox 报 "@@loca table is mandatory; this an OpenType CFF font@@"；**只有 glyf 结构的真 TrueType 可用**。'
       '没有 Bold 静态 TTF → 用**描边伪粗**：@@setRenderingMode(RenderingMode.FILL_STROKE)@@ + @@setLineWidth(size*0.035)@@。')
assert old in s, 'claude font note not found'
s = s.replace(old, new.replace('@@', BT), 1)
io.open(p, 'w', encoding='utf-8', newline='').write(s)
print('CLAUDE_FIXED')

p2 = 'aboutproject/PRD/PRD_危化品标签打印模块.md'
s2 = io.open(p2, encoding='utf-8', newline='').read()
NL = chr(10)
old2 = '| 1 | 中文字体 | 内嵌 **Noto Sans SC（OFL 1.1）** 静态 TTF（Regular + Bold，'
i = s2.find(old2)
assert i > 0, 'prd font row not found'
j = s2.find(NL, i)
row = ('| 1 | 中文字体 | 内嵌 **Noto Sans SC 可变字体**（OFL 1.1，@@fonts/NotoSansSC-VF.ttf@@），PDFBox 子集内嵌；'
       '@@.ttf@@ 后缀不等于 TrueType——CFF 版 OTF 会报 "@@loca table is mandatory@@"，只有 glyf 结构可用；无粗体字重 → 描边伪粗 |')
s2 = s2[:i] + row.replace('@@', BT) + s2[j:]
io.open(p2, 'w', encoding='utf-8', newline='').write(s2)
print('PRD_FIXED')
