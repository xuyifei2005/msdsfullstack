# -*- coding: utf-8 -*-
import io, os, base64, json, urllib.request

base_css = io.open(os.path.join(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl', 'label_preview.css'), encoding='utf-8').read()

picker_css = base_css + chr(10) + [
  ".picker { padding-top: 12px; }",
  ".picker .plate { margin-top: 12px; }",
  ".psearch { display: flex; align-items: center; margin: 12px 0 4px; padding: 0 10px; background: #FFFDF8; border: 1px solid #DCD5C4; border-radius: 2px; }",
  ".psearch input { flex: 1; min-width: 0; height: 42px; font-size: 14px; color: #1C1B18; background: transparent; border: none; }",
  ".psearch .go { padding-left: 8px; }",
  ".pdoc { display: flex; align-items: center; padding: 11px 0; border-bottom: 1px solid #DCD5C4; }",
  ".pdoc .col { flex: 1; min-width: 0; }",
  ".pdoc .nm { display: block; font-family: \"Songti SC\", serif; font-size: 15px; letter-spacing: .5px; }",
  ".pdoc .sub { display: block; margin-top: 4px; font-family: Consolas, monospace; font-size: 10px; color: #8C8677; }",
].join(chr(10))

html = []
html.append('<!DOCTYPE html>')
html.append('<html lang="zh-CN"><head><meta charset="utf-8"/>')
html.append('<title>标签预览 · 选化学品（工作台入口）</title>')
html.append('<style>' + picker_css + '</style></head><body>')
html.append('<div class="phone">')
html.append('  <div class="nav"><span class="back">&#8592;</span><div><div class="t">危化品标签</div><div class="e">SAFETY LABEL</div></div></div>')
html.append('  <div class="content">')
html.append('    <div class="picker">')
html.append('      <div class="plate"><span class="plate-k" style="display:block;font-family:Consolas,monospace;font-size:10px;letter-spacing:1px;color:#8C8677">SELECT · 选择化学品</span>')
html.append('      <span class="plate-v" style="display:block;margin-top:5px;font-size:13px;line-height:1.6">输入中文名、别名或 CAS 号，检索后点选即可查看其法定标签要素。</span></div>')
html.append('      <div class="psearch"><input placeholder="中文名 / 别名 / CAS NO"/><span class="go">&#128269;</span></div>')

rows = []
for it in json.load(io.open(os.path.join(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl', 'pick_rows.json'), encoding='utf-8')):
    rows.append('<div class="pdoc"><div class="col"><span class="nm">' + it['productName'] + '</span>'
                 '<span class="sub">CAS ' + (it.get('casNumber') or '未登记') + '</span></div><span>&#8250;</span></div>')
html.append(chr(10).join(rows))
html.append('    </div>')
html.append('  </div>')
html.append('</div></body></html>')

out = os.path.join(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl', 'label_picker_visual.html')
io.open(out, 'w', encoding='utf-8').write(chr(10).join(html))
print('WROTE', out)