# -*- coding: utf-8 -*-
import io

p = r'D:/XUYIFEI/XUPROJECTS/msdsfullstack/aboutproject/PRD/PRD.md'
t = io.open(p, encoding='utf-8').read()

# 1) 版本历史追加 v1.14
anchor = '| v1.13 | 2026-11-28 | AI PM | 危化品标签打印 PRD 升 v1.5：**P1+-b 企业档案**
i = t.index(anchor)
end = t.index(chr(10), i) + 1
row = ('| v1.14 | 2026-11-28 | AI PM | 危化品标签打印 PRD 升 v1.6：**手机端「查看标签」只读闭环** —— '
       '新增移动端公开只读接口（`/system/msds/label/public/**`，匿名可访问、走 `buildLabelReadOnly` 不落库）、'
       '官方象形图 PNG 缩放版进小程序 `static/images/ghs/`（9 张共 75.8KB）、'
       '`pages/label/preview` 只读预览页（GB 黑白红框法规区 + 合规缺失项提示 + 详情页/工作台双入口）|'
       chr(10))
if 'v1.14' not in t:
    t = t[:end] + row + t[end:]
    print('VERSION ROW ADDED')
else:
    print('VERSION ROW EXISTS')

# 2) 索引行补 §10
old_idx = '§5.7 企业档案表；§8.4 PDF 接口；P2 PDF 归档与拼版）'
new_idx = '§5.7 企业档案表；§8.4 PDF 接口；§10 移动端规格（只读预览页 + 公开只读接口 + 官方象形图 PNG））'
if old_idx in t:
    t = t.replace(old_idx, new_idx, 1)
    print('INDEX UPDATED')
else:
    print('INDEX ANCHOR MISSING')

io.open(p, 'w', encoding='utf-8', newline='').write(t)
print('PRD.md DONE, len', len(t))