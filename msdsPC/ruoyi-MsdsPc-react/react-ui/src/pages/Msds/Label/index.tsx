import React, { useCallback, useEffect, useRef, useState } from 'react';
import { PageContainer } from '@ant-design/pro-components';
import { Button, Space, message, Spin, Tag, Tooltip } from 'antd';
import { PrinterOutlined, SaveOutlined, ReloadOutlined, FilePdfOutlined, InboxOutlined } from '@ant-design/icons';
import ChemicalPicker from './components/ChemicalPicker';
import LabelCanvas from './components/LabelCanvas';
import PropertyPanel from './components/PropertyPanel';
import {
  getLabelPreview,
  getLabelTemplates,
  getLabelDesigns,
  saveLabelDesign,
  recordLabelPrint,
  downloadLabelPdf,
  archiveLabelPdf,
  type ChemicalOption,
  type LabelDTO,
  type LabelEditable,
  type LabelTemplate,
} from '@/services/msds/label';
import './index.less';

const DEFAULT_EDITABLE: LabelEditable = { showQrCode: true };

/** CSS 毫米 → 像素（96dpi）：标签纸面尺寸换算，用于预览缩放后补偿布局盒 */
const MM_TO_PX = 96 / 25.4;

/**
 * 危化品标签打印工作台
 *
 * 左：化学品选择　中：标签画布（所见即所得）　右：模板 / 可编辑区 / 合规校验
 * 打印走浏览器打印（支持标签机自定义纸张），后端只负责法规装配与打印留痕。
 */
const LabelWorkbench: React.FC = () => {
  const [templates, setTemplates] = useState<LabelTemplate[]>([]);
  const [templateId, setTemplateId] = useState<number | undefined>(undefined);
  const [active, setActive] = useState<ChemicalOption | null>(null);
  const [data, setData] = useState<LabelDTO | null>(null);
  const [editable, setEditable] = useState<LabelEditable>(DEFAULT_EDITABLE);
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [scale, setScale] = useState(1);
  const centerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    getLabelTemplates()
      .then((res) => {
        const list = res?.data || [];
        setTemplates(list);
        if (list.length && templateId === undefined) {
          setTemplateId(list[0].id);
        }
      })
      .catch(() => setTemplates([]));
  }, []);

  const loadDesign = useCallback(async (msdsId: number) => {
    try {
      const res = await getLabelDesigns(msdsId);
      const list = res?.data || [];
      if (list.length) {
        const first = list[0];
        try {
          const parsed = first.editableJson ? JSON.parse(first.editableJson) : {};
          setEditable({ ...DEFAULT_EDITABLE, ...parsed });
        } catch (e) {
          setEditable(DEFAULT_EDITABLE);
        }
      } else {
        setEditable(DEFAULT_EDITABLE);
      }
    } catch (e) {
      setEditable(DEFAULT_EDITABLE);
    }
  }, []);

  const loadLabel = useCallback(
    async (opt: ChemicalOption, tid?: number) => {
      setActive(opt);
      setLoading(true);
      try {
        const res = await getLabelPreview(opt.id, tid);
        if (res?.code === 200 && res.data) {
          setData(res.data);
        } else {
          setData(null);
          message.error(res?.msg || '标签数据加载失败');
        }
        await loadDesign(opt.id);
      } catch (e) {
        setData(null);
      } finally {
        setLoading(false);
      }
    },
    [loadDesign],
  );

  useEffect(() => {
    const fit = () => {
      if (!centerRef.current || !data) {
        return;
      }
      const avail = centerRef.current.clientWidth - 40;
      const px = Number(data.labelWidthMm || 100) * 3.7795;
      setScale(Math.min(1.5, Math.max(0.25, avail / px)));
    };
    fit();
    window.addEventListener('resize', fit);
    return () => window.removeEventListener('resize', fit);
  }, [data]);

  const handleTemplateChange = (id: number) => {
    setTemplateId(id);
    if (active) {
      loadLabel(active, id);
    }
  };

  const handleSave = async () => {
    if (!active) {
      message.warning('请先选择化学品');
      return;
    }
    setSaving(true);
    try {
      const res = await saveLabelDesign({
        designName: active.productName + ' 标签方案',
        msdsId: active.id,
        templateId: templateId,
        editableJson: JSON.stringify(editable),
      });
      if (res?.code === 200) {
        message.success('标签方案已保存');
      } else {
        message.error(res?.msg || '保存失败');
      }
    } catch (e) {
      message.error('保存失败');
    } finally {
      setSaving(false);
    }
  };

  const handlePrint = async () => {
    if (!active || !data) {
      message.warning('请先选择化学品');
      return;
    }
    const blocking = (data.compliance?.missing || []).filter((m) => m.blocking);
    if (blocking.length > 0) {
      message.error('存在缺失的法定要素：' + blocking.map((b) => b.element).join('、'));
      return;
    }
    try {
      const res = await recordLabelPrint({
        msdsId: active.id,
        templateId: templateId,
        printCount: 1,
        labelSize: data.labelWidthMm + 'x' + data.labelHeightMm + 'mm',
        warnConfirmed: (data.compliance?.warnings || []).length > 0 ? 1 : 0,
      });
      if (res?.code !== 200) {
        message.error(res?.msg || '打印记录写入失败');
        return;
      }
    } catch (e) {
      return;
    }
    document.body.classList.add('label-printing');
    setTimeout(() => {
      window.print();
      document.body.classList.remove('label-printing');
    }, 60);
  };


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

  const widthMm = Number(data?.labelWidthMm || 100);
  const heightMm = Number(data?.labelHeightMm || 100);
  const blockingItems = (data?.compliance?.missing || []).filter((m) => m.blocking);

  return (
    <PageContainer title="危化品标签打印" subTitle="依据 GB 15258-2009《化学品安全标签编写规定》">
      <style>{'@page { size: ' + widthMm + 'mm ' + heightMm + 'mm; margin: 0; }'}</style>
      <div className="label-app-root">
        <div className="label-workbench">
          <div className="label-workbench-left">
            <div className="label-col-title">选择化学品</div>
            <ChemicalPicker onSelect={(opt) => loadLabel(opt, templateId)} activeId={active?.id} />
          </div>

          <div className="label-workbench-center" ref={centerRef}>
            <div className="label-toolbar">
              <Space>
                <Tooltip
                  title={
                    blockingItems.length > 0
                      ? '存在缺失的法定要素：' + blockingItems.map((b) => b.element).join('、') + '，补录后方可打印'
                      : '在浏览器打印对话框中选择与标签尺寸一致的纸张规格，缩放 100%、边距设为「无」'
                  }
                >
                  <span>
                    <Button
                      type="primary"
                      icon={<PrinterOutlined />}
                      onClick={handlePrint}
                      disabled={!data || blockingItems.length > 0}
                    >
                      打印标签
                    </Button>
                  </span>
                </Tooltip>
                <Tooltip title="由后端按 GB 15258-2009 版式生成 PDF（内嵌中文字体与法规原图象形图）">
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
                <Button icon={<SaveOutlined />} onClick={handleSave} loading={saving} disabled={!data}>
                  保存方案
                </Button>
                <Button
                  icon={<ReloadOutlined />}
                  onClick={() => active && loadLabel(active, templateId)}
                  disabled={!active}
                >
                  重新装配
                </Button>
                {data?.simplified ? <Tag color="cyan">简化标签</Tag> : null}
                <Tag>{widthMm} × {heightMm} mm</Tag>
              </Space>
            </div>
            <Spin spinning={loading} className="label-canvas-spin">
              <div className="label-canvas-holder">
                {/* 外层按「缩放后的视觉尺寸」占位，内层用 transform 缩放，避免溢出压住下方提示 */}
                <div
                  className="label-canvas-scale"
                  style={{
                    width: widthMm * MM_TO_PX * scale,
                    height: heightMm * MM_TO_PX * scale,
                  }}
                >
                  <div
                    className="label-canvas-inner"
                    style={{ transform: 'scale(' + scale + ')', transformOrigin: 'top left' }}
                  >
                    <LabelCanvas data={data} editable={editable} />
                  </div>
                </div>
              </div>
            </Spin>
            <div className="label-tip">
              <Tooltip title="打印时可在浏览器打印对话框中选择标签机对应的纸张尺寸与边距">
                <span>提示：打印时请在浏览器打印设置中将缩放设为 100%、边距设为「无」，纸张选择与标签尺寸一致的规格。</span>
              </Tooltip>
            </div>
          </div>

          <div className="label-workbench-right">
            <PropertyPanel
              data={data}
              editable={editable}
              onEditableChange={setEditable}
              templates={templates}
              templateId={templateId}
              onTemplateChange={handleTemplateChange}
            />
          </div>
        </div>
      </div>

      <div className="label-print-root">
        <LabelCanvas data={data} editable={editable} forPrint />
      </div>
    </PageContainer>
  );
};

export default LabelWorkbench;
