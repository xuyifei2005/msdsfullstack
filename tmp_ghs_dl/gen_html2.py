# -*- coding: utf-8 -*-
import io, json, os, base64

d = json.load(io.open(os.path.join(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl', 'label_data.json'), encoding='utf-8'))
ghs_dir = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/static/images/ghs'

def ghs_uri(code):
    with open(os.path.join(ghs_dir, code + '.png'), 'rb') as f:
        return 'data:image/png;base64,' + base64.b64encode(f.read()).decode()

qr_uri = 'data:image/png;base64,' + base64.b64encode(open(os.path.join(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl', 'mobile_qr.png'), 'rb').read()).decode()

SIGNAL = {'danger': '危险', 'warning': '警告', 'notice': '注意', 'none': ''}
sig = SIGNAL.get(d.get('signalWord'), '')

p = d.get('precautionary') or {}
prec_parts = []
if p.get('prevention'): prec_parts.append('预防：' + '；'.join(p['prevention']))
if p.get('response'): prec_parts.append('事故响应：' + '；'.join(p['response']))
if p.get('storage'): prec_parts.append('安全储存：' + '；'.join(p['storage']))
if p.get('disposal'): prec_parts.append('废弃处置：' + '；'.join(p['disposal']))
prec = ' '.join(prec_parts)

ff = d.get('fireFighting') or {}
fire_parts = []
if ff.get('suitable'): fire_parts.append('适用：' + ff['suitable'])
if ff.get('unsuitable'): fire_parts.append('禁用：' + ff['unsuitable'])
fire = '　'.join(fire_parts)

un = d.get('unNumber'); cn = d.get('cnNumber')
nums = []
if un:
    nums.append(un if un.strip().upper().startswith('UN') else 'UN No. ' + un)
if cn: nums.append('CN No. ' + cn)
number = '　'.join(nums)

sup = d.get('supplier') or {}
c = d.get('compliance') or {}

def esc(s):
    return (s or '').replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')

issues = []
for m in (c.get('missing') or []):
    tag = '<span class="tag">阻断</span>' if m.get('blocking') else ''
    issues.append('<div class="issue"><span class="el">' + esc(m.get('element')) + '</span>'
                  '<span class="cl">' + esc(m.get('clause')) + '</span>' + tag +
                  '<span class="d">' + esc(m.get('detail')) + '</span></div>')
for wn in (c.get('warnings') or []):
    issues.append('<div class="issue"><span class="el">' + esc(wn.get('element')) + '</span>'
                  '<span class="cl">' + esc(wn.get('clause')) + '</span>' +
                  '<span class="d">' + esc(wn.get('detail')) + '</span></div>')
issues_html = chr(10).join(issues)

pictos = []
for pc in (d.get('pictograms') or [])[:2]:
    pictos.append('<div class="picto"><img src="' + ghs_uri(pc['code']) + '"/>'
                   '<span>' + esc(pc.get('name')) + '</span></div>')
pictos_html = ''.join(pictos)

ok = bool(c.get('pass'))
card_cls = 'pass-card ok' if ok else 'pass-card'
hd_t = '要素齐备' if ok else '要素缺失'
status_html = ('法定要素齐备，可在电脑端打印工作台打印。' if ok else
                '下列法定要素缺失，手机端仅供查看，<span class="hl">不可打印</span>，请到电脑端打印工作台补录后打印。')

conf_map = {'high': '高', 'mid': '中', 'low': '低'}
conf = conf_map.get(d.get('confidence'), '未登记')
src_map = {'MANUAL': '人工确认要素', 'AUTO_RULE': '规则引擎推导'}
src = src_map.get(d.get('elementSource'), '未登记')
confirmed_cls = '' if d.get('confirmed') else ' blank'
confirmed_txt = '已确认' if d.get('confirmed') else '未确认'

sup_lines = []
sup_lines.append('<span class="lb-val">' + esc(sup.get('name') or '本档未登记生产企业名称') + '</span>')
if sup.get('address'): sup_lines.append('<span class="lb-val">' + esc(sup['address']) + '</span>')
if sup.get('zipCode'): sup_lines.append('<span class="lb-val">邮编 ' + esc(sup['zipCode']) + '</span>')
if sup.get('phone'): sup_lines.append('<span class="lb-val">电话 ' + esc(sup['phone']) + '</span>')
if sup.get('emergencyPhone'): sup_lines.append('<span class="lb-val">应急咨询电话 ' + esc(sup['emergencyPhone']) + '</span>')
sup_html = chr(10).join(sup_lines)

css = io.open(os.path.join(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl', 'label_preview.css'), encoding='utf-8').read()

html = []
html.append('<!DOCTYPE html>')
html.append('<html lang="zh-CN"><head><meta charset="utf-8"/>')
html.append('<title>危化品标签 · 移动端预览稿</title>')
html.append('<style>')
html.append(css)
html.append('</style></head><body>')
html.append('<div class="phone">')
html.append('  <div class="nav"><span class="back">&#8592;</span><div><div class="t">危化品标签</div><div class="e">SAFETY LABEL</div></div></div>')
html.append('  <div class="content">')
html.append('    <div class="' + card_cls + '">')
html.append('      <div class="hd"><span class="t">' + hd_t + '</span><span class="e">GB 15258-2009</span></div>')
html.append('      <div class="bd">')
html.append('        <span class="status">' + status_html + '</span>')
html.append(issues_html)
html.append('      </div>')
html.append('    </div>')
html.append('    <div class="label">')
html.append('      <div class="lb-head"><div class="lb-head-text">')
html.append('        <span class="lb-name">' + esc(d.get('productName')) + '</span>')
html.append('        <span class="lb-en">' + esc(d.get('productEnglishName')) + '</span>')
html.append('        <span class="lb-meta">分子式 ' + esc(d.get('molecularFormula')) + '</span>')
html.append('        <span class="lb-meta">CAS ' + esc(d.get('casNumber')) + '</span>')
html.append('      </div><div class="pictos">' + pictos_html + '</div></div>')
html.append('      <div class="lb-signal"><span class="sig-' + esc(d.get('signalWord')) + '">' + esc(sig) + '</span></div>')
html.append('      <div class="lb-block"><span class="lb-key">危险性说明</span><span class="lb-val">' + esc('；'.join(d.get('hazardStatements') or [])) + '</span></div>')
html.append('      <div class="lb-block"><span class="lb-key">防范措施</span><span class="lb-val">' + esc(prec) + '</span></div>')
html.append('      <div class="lb-block"><span class="lb-key">灭火</span><span class="lb-val">' + esc(fire) + '</span></div>')
html.append('      <div class="lb-block"><span class="lb-key">编号</span><span class="lb-val">' + esc(number) + '</span></div>')
html.append('      <div class="lb-block"><span class="lb-key">生产企业</span>')
html.append(sup_html)
html.append('      </div>')
html.append('      <div class="lb-foot"><div class="lb-foot-text">')
html.append('        <span class="lb-prompt">' + esc(d.get('msdsPrompt') or '请向供应商索取安全技术说明书') + '</span>')
html.append('        <span class="lb-src">' + esc(d.get('standardRef') or 'GB 15258-2009') + '</span>')
html.append('      </div><img class="lb-qr" src="' + qr_uri + '"/></div>')
html.append('    </div>')
html.append('    <div class="sec-head"><span class="t">溯源</span><span class="l">TRACE</span></div>')
html.append('    <div class="plate">')
html.append('      <div class="ledger"><span class="k">要素来源</span><span class="v">' + src + '</span></div>')
html.append('      <div class="ledger"><span class="k">规则版本</span><span class="v">' + esc(d.get('ruleVersion')) + '</span></div>')
html.append('      <div class="ledger"><span class="k">置信度</span><span class="v">' + conf + '</span></div>')
html.append('      <div class="ledger"><span class="k">人工确认</span><span class="v' + confirmed_cls + '">' + confirmed_txt + '</span></div>')
html.append('      <div class="ledger"><span class="k">标签尺寸</span><span class="v">' + str(d.get('labelWidthMm')) + ' mm × ' + str(d.get('labelHeightMm')) + ' mm</span></div>')
html.append('    </div>')
html.append('    <div class="fig-cap"><span class="n">GB 15258-2009</span><span>移动端只读预览 · 打印请在电脑端</span></div>')
html.append('  </div>')
html.append('</div></body></html>')

out = os.path.join(r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/tmp_ghs_dl', 'label_preview_visual.html')
io.open(out, 'w', encoding='utf-8').write(chr(10).join(html))
print('WROTE', out)