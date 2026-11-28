import io

def load(p):
    s = io.open(p, encoding='utf-8', newline='').read()
    nl = chr(13) + chr(10) if (chr(13) + chr(10)) in s else chr(10)
    return s, nl

def save(p, s):
    io.open(p, 'w', encoding='utf-8', newline='').write(s)

# ---------- 1) 路由 ----------
rp = 'msdsPC/ruoyi-MsdsPc-react/react-ui/config/routes.ts'
s, nl = load(rp)
if 'label-pdf' not in s:
    anchor = """      // 企业档案（GB 15258-2009 4.2.8 / 4.2.9 生产者标识与批量回填）"""
    block = """      // 标签 PDF 归档与批量拼版（P2）
      {
        name: 'label-pdf',
        path: '/label/pdf',
        component: './Msds/LabelPdf',
        icon: 'documentation',
      },
"""
    assert anchor in s, 'routes anchor missing'
    s = s.replace(anchor, block.replace(chr(10), nl) + anchor, 1)
    save(rp, s)
    print('ROUTE_ADDED')
else:
    print('ROUTE_EXISTS')

# ---------- 2) 工作台：导出 PDF / 归档 PDF ----------
wp = 'msdsPC/ruoyi-MsdsPc-react/react-ui/src/pages/Msds/Label/index.tsx'
s, nl = load(wp)

old_imp = "import { PrinterOutlined, SaveOutlined, ReloadOutlined } from '@ant-design/icons';"
new_imp = "import { PrinterOutlined, SaveOutlined, ReloadOutlined, FilePdfOutlined, InboxOutlined } from '@ant-design/icons';"
if 'FilePdfOutlined' not in s:
    s = s.replace(old_imp, new_imp, 1)

old_api = """  saveLabelDesign,
  recordLabelPrint,"""
new_api = """  saveLabelDesign,
  recordLabelPrint,
  downloadLabelPdf,
  archiveLabelPdf,"""
if 'downloadLabelPdf' not in s:
    s = s.replace(old_api, new_api, 1)

handlers = """
  const handleExportPdf = async () => {
    if (!active || !data) {
      message.warning('请先选择化学品');
      return;
    }
    if (blockingItems.length > 0) {
      message.error('存在缺失的法定要素：' + blockingItems.map((b) => b.element).join('、'));
      return;
    }
    try {
      await downloadLabelPdf(active.id, templateId, false);
      message.success('标签 PDF 已导出');
    } catch (e) {
      message.error('PDF 导出失败');
    }
  };

  const handleArchivePdf = async () => {
    if (!active || !data) {
      message.warning('请先选择化学品');
      return;
    }
    if (blockingItems.length > 0) {
      message.error('存在缺失的法定要素：' + blockingItems.map((b) => b.element).join('、'));
      return;
    }
    try {
      const res = await archiveLabelPdf({
        msdsId: active.id,
        templateId: templateId,
        editable: editable,
        warnConfirmed: false,
      });
      if (res?.code === 200) {
        message.success('已归档：' + (res?.data?.fileName || '标签 PDF'));
      } else {
        message.error(res?.msg || '归档失败');
      }
    } catch (e) {
      message.error('归档失败');
    }
  };
"""
anchor_h = "  const widthMm = Number(data?.labelWidthMm || 100);"
if 'handleArchivePdf' not in s:
    assert anchor_h in s, 'workbench anchor missing'
    s = s.replace(anchor_h, handlers.replace(chr(10), nl) + nl + anchor_h, 1)

btn_anchor = """                <Button icon={<SaveOutlined />} onClick={handleSave} loading={saving} disabled={!data}>
                  保存方案
                </Button>"""
btn_new = """                <Tooltip title="由后端按 GB 15258-2009 版式生成 PDF（内嵌中文字体与法规原图象形图）">
                  <span>
                    <Button
                      icon={<FilePdfOutlined />}
                      onClick={handleExportPdf}
                      disabled={!data || blockingItems.length > 0}
                    >
                      导出 PDF
                    </Button>
                  </span>
                </Tooltip>
                <Tooltip title="生成 PDF 并归档留痕，可在「标签PDF归档」中下载">
                  <span>
                    <Button
                      icon={<InboxOutlined />}
                      onClick={handleArchivePdf}
                      disabled={!data || blockingItems.length > 0}
                    >
                      归档 PDF
                    </Button>
                  </span>
                </Tooltip>
""" + btn_anchor
if 'FilePdfOutlined' not in s or '归档 PDF' not in s:
    assert btn_anchor in s, 'button anchor missing'
    s = s.replace(btn_anchor, btn_new.replace(chr(10), nl), 1)

save(wp, s)
print('WORKBENCH_OK export=', 'handleExportPdf' in s, 'archive=', 'handleArchivePdf' in s)
