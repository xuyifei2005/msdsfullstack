import React, { useCallback, useEffect, useRef, useState } from 'react';
import { PageContainer } from '@ant-design/pro-components';
import type { ProColumns, ActionType } from '@ant-design/pro-components';
import { ProTable } from '@ant-design/pro-components';
import {
  Button,
  Card,
  Col,
  Drawer,
  Form,
  Input,
  message,
  Progress,
  Row,
  Select,
  Space,
  Statistic,
  Tag,
  Tooltip,
} from 'antd';
import { ReloadOutlined, ThunderboltOutlined, EditOutlined } from '@ant-design/icons';
import {
  batchInferLabelElements,
  getLabelElementStatistics,
  getLabelPendingElements,
  inferLabelElement,
  saveLabelElement,
  type LabelElement,
  type LabelElementStatistics,
} from '@/services/msds/label';

/** GB 15258-2009 象形图清单（与 public/ghs 下的 SVG 一一对应） */
const PICTOGRAMS = [
  { value: 'GHS01', label: 'GHS01 爆炸物' },
  { value: 'GHS02', label: 'GHS02 易燃' },
  { value: 'GHS03', label: 'GHS03 氧化性' },
  { value: 'GHS04', label: 'GHS04 压缩气体' },
  { value: 'GHS05', label: 'GHS05 腐蚀' },
  { value: 'GHS06', label: 'GHS06 急性毒性' },
  { value: 'GHS07', label: 'GHS07 感叹号' },
  { value: 'GHS08', label: 'GHS08 健康危害' },
  { value: 'GHS09', label: 'GHS09 环境危害' },
];

const SIGNAL_OPTIONS = [
  { value: 'danger', label: '危险' },
  { value: 'warning', label: '警告' },
  { value: 'notice', label: '注意' },
  { value: 'none', label: '无警示词' },
];

const CONFIDENCE_META: Record<string, { text: string; color: string }> = {
  low: { text: '低置信度', color: 'red' },
  mid: { text: '中置信度', color: 'orange' },
  high: { text: '高置信度', color: 'green' },
};

const confidenceTag = (confidence?: string) => {
  const meta = CONFIDENCE_META[confidence || ''];
  return meta ? <Tag color={meta.color}>{meta.text}</Tag> : <Tag>未评估</Tag>;
};

const signalText = (word?: string) => {
  if (word === 'danger') return '危险';
  if (word === 'warning') return '警告';
  // GB 15258-2009 §4.2.2 三词体系：危险 / 警告 / 注意
  if (word === 'notice') return '注意';
  if (word === 'none') return '无';
  return '-';
};

/** JSON 字符串 → 行数组（每行一条法规语句） */
const toLines = (json?: string): string[] => {
  if (!json) return [];
  try {
    const arr = JSON.parse(json);
    return Array.isArray(arr) ? arr.filter(Boolean) : [];
  } catch (e) {
    return json ? [json] : [];
  }
};

/** 行数组 → JSON 字符串 */
const toJson = (lines: string[]): string =>
  JSON.stringify(lines.map((l) => l.trim()).filter(Boolean));

/** P 语句 JSON → 四段数组 */
const parsePrecautionary = (json?: string) => {
  const empty = {
    prevention: [] as string[],
    response: [] as string[],
    storage: [] as string[],
    disposal: [] as string[],
  };
  if (!json) return empty;
  try {
    const obj = JSON.parse(json);
    return {
      prevention: Array.isArray(obj.prevention) ? obj.prevention : [],
      response: Array.isArray(obj.response) ? obj.response : [],
      storage: Array.isArray(obj.storage) ? obj.storage : [],
      disposal: Array.isArray(obj.disposal) ? obj.disposal : [],
    };
  } catch (e) {
    return empty;
  }
};

/**
 * 法规要素补录工作台
 *
 * <p>GB 15258-2009 的警示词、象形图、危险性说明(H)、防范措施(P) 由规则引擎批量推导，
 * 本页负责：批量推导、低置信度队列复核、人工确认锁定（确认后规则引擎不再覆盖）。</p>
 */
const LabelElementWorkbench: React.FC = () => {
  const actionRef = useRef<ActionType>();
  const [form] = Form.useForm();
  const [stats, setStats] = useState<LabelElementStatistics>({});
  const [inferring, setInferring] = useState(false);
  const [progress, setProgress] = useState<{ done: number; total: number }>();
  const [editorOpen, setEditorOpen] = useState(false);
  const [current, setCurrent] = useState<LabelElement | null>(null);
  const [saving, setSaving] = useState(false);

  const loadStats = useCallback(async () => {
    try {
      const res = await getLabelElementStatistics();
      setStats(res?.data || {});
    } catch (e) {
      setStats({});
    }
  }, []);

  useEffect(() => {
    loadStats();
  }, [loadStats]);

  /** 批量推导：游标式循环调用，直到后端返回 done */
  const runBatchInfer = async () => {
    setInferring(true);
    setProgress({ done: 0, total: 0 });
    let afterId: number | undefined;
    let done = 0;
    let total = 0;
    try {
      for (;;) {
        const res = await batchInferLabelElements(afterId, 200);
        const data = res?.data;
        if (!data) {
          message.error(res?.msg || '批量推导失败');
          break;
        }
        total = data.total || total;
        done += (data.inferred || 0) + (data.skipped || 0) + (data.upToDate || 0);
        setProgress({ done, total });
        afterId = data.lastId;
        if (data.done) {
          message.success(`批量推导完成：共 ${total} 条，本次处理 ${done} 条`);
          break;
        }
      }
      await loadStats();
      actionRef.current?.reload();
    } catch (e) {
      message.error('批量推导中断');
    } finally {
      setInferring(false);
    }
  };

  const openEditor = (row: LabelElement) => {
    setCurrent(row);
    setEditorOpen(true);
    const p = parsePrecautionary(row.precautionaryStatements);
    form.setFieldsValue({
      signalWord: row.signalWord || 'warning',
      pictogramCodes: row.pictogramCodes ? row.pictogramCodes.split(',').filter(Boolean) : [],
      // TextArea 的 value 必须是字符串：数组直接塞进去会被 React 用逗号连成一行
      hazardLines: toLines(row.hazardStatements).join('\n'),
      prevention: p.prevention.join('\n'),
      response: p.response.join('\n'),
      storage: p.storage.join('\n'),
      disposal: p.disposal.join('\n'),
      fireFightingNote: row.fireFightingNote,
    });
  };

  const handleSave = async () => {
    if (!current) return;
    const values = await form.validateFields();
    const lines = (v?: string) =>
      (v || '')
        .split('\n')
        .map((x) => x.trim())
        .filter(Boolean);
    setSaving(true);
    try {
      const res = await saveLabelElement({
        msdsId: current.msdsId,
        signalWord: values.signalWord,
        pictogramCodes: (values.pictogramCodes || []).join(','),
        hazardStatements: toJson(lines(values.hazardLines)),
        precautionaryStatements: JSON.stringify({
          prevention: lines(values.prevention),
          response: lines(values.response),
          storage: lines(values.storage),
          disposal: lines(values.disposal),
        }),
        fireFightingNote: values.fireFightingNote,
      });
      if (res?.code === 200) {
        message.success('已保存并人工确认，规则引擎不再覆盖该条要素');
        setEditorOpen(false);
        await loadStats();
        actionRef.current?.reload();
      } else {
        message.error(res?.msg || '保存失败');
      }
    } catch (e) {
      message.error('保存失败');
    } finally {
      setSaving(false);
    }
  };

  const handleForceInfer = async (row: LabelElement) => {
    if (!row.msdsId) return;
    const res = await inferLabelElement(row.msdsId, true);
    if (res?.code === 200) {
      message.success('已按当前规则重新推导');
      await loadStats();
      actionRef.current?.reload();
    } else {
      message.error(res?.msg || '推导失败');
    }
  };

  const columns: ProColumns<LabelElement>[] = [
    {
      title: '名称 / CAS',
      dataIndex: 'keyword',
      hideInTable: true,
      fieldProps: { placeholder: '化学品名称 / CAS 号' },
    },
    {
      title: '化学品',
      dataIndex: 'productName',
      width: 250,
      hideInSearch: true,
      render: (_, row) => (
        <div>
          <div style={{ fontWeight: 500 }}>{row.productName || `ID ${row.msdsId}`}</div>
          <div style={{ fontSize: 12, color: '#8c8677' }}>CAS {row.casNumber || '-'}</div>
        </div>
      ),
    },
    {
      title: '危险性类别',
      dataIndex: 'hazardCategory',
      width: 160,
      hideInSearch: true,
      render: (_, row) => row.hazardCategory || <span style={{ color: '#bfb9a8' }}>未登记</span>,
    },
    {
      title: '置信度',
      dataIndex: 'confidence',
      width: 110,
      valueType: 'select',
      valueEnum: {
        low: { text: '低置信度' },
        mid: { text: '中置信度' },
        high: { text: '高置信度' },
      },
      render: (_, row) => confidenceTag(row.confidence),
    },
    {
      title: '警示词',
      dataIndex: 'signalWord',
      width: 90,
      hideInSearch: true,
      render: (_, row) => {
        const text = signalText(row.signalWord);
        if (text === '危险') return <Tag color="red">{text}</Tag>;
        if (text === '警告') return <Tag color="orange">{text}</Tag>;
        if (text === '注意') return <Tag color="blue">{text}</Tag>;
        return <Tag>{text}</Tag>;
      },
    },
    {
      title: '象形图',
      dataIndex: 'pictogramCodes',
      width: 120,
      hideInSearch: true,
      render: (_, row) => {
        const codes = (row.pictogramCodes || '').split(',').filter(Boolean);
        if (!codes.length) return <span style={{ color: '#bfb9a8' }}>未确定</span>;
        return (
          <Space size={4}>
            {codes.map((code) => (
              <Tooltip key={code} title={code}>
                <img src={`/ghs/${code}.svg`} alt={code} style={{ width: 22, height: 22 }} />
              </Tooltip>
            ))}
          </Space>
        );
      },
    },
    {
      title: '规则版本',
      dataIndex: 'ruleVersion',
      width: 150,
      hideInSearch: true,
      render: (_, row) => <span style={{ fontSize: 12 }}>{row.ruleVersion || '-'}</span>,
    },
    {
      title: '操作',
      valueType: 'option',
      width: 190,
      hideInSearch: true,
      render: (_, row) => [
        <Button key="edit" type="link" size="small" icon={<EditOutlined />} onClick={() => openEditor(row)}>
          补录确认
        </Button>,
        <Button key="infer" type="link" size="small" icon={<ReloadOutlined />} onClick={() => handleForceInfer(row)}>
          重新推导
        </Button>,
      ],
    },
  ];

  return (
    <PageContainer title="法规要素补录" subTitle="GB 15258-2009 警示词 / 象形图 / H / P 要素的批量推导与人工确认">
      <Row gutter={12} style={{ marginBottom: 12 }}>
        <Col span={4}>
          <Card size="small">
            <Statistic title="在册化学品" value={stats.chemicalTotal || 0} />
          </Card>
        </Col>
        <Col span={4}>
          <Card size="small">
            <Statistic title="已推导要素" value={stats.elementTotal || 0} />
          </Card>
        </Col>
        <Col span={4}>
          <Card size="small">
            <Statistic title="已人工确认" value={stats.confirmed || 0} valueStyle={{ color: '#1B4F8C' }} />
          </Card>
        </Col>
        <Col span={4}>
          <Card size="small">
            <Statistic title="待确认" value={stats.pending || 0} valueStyle={{ color: '#E36C0A' }} />
          </Card>
        </Col>
        <Col span={4}>
          <Card size="small">
            <Statistic title="低置信度" value={stats.lowConfidence || 0} valueStyle={{ color: '#C00000' }} />
          </Card>
        </Col>
        <Col span={4}>
          <Card size="small">
            <Statistic title="缺象形图" value={stats.noPictogram || 0} />
          </Card>
        </Col>
      </Row>

      <ProTable<LabelElement>
        actionRef={actionRef}
        rowKey="msdsId"
        columns={columns}
        size="small"
        search={{ labelWidth: 70 }}
        options={{ reload: true, setting: true }}
        toolBarRender={() => [
          <Button
            key="infer"
            type="primary"
            icon={<ThunderboltOutlined />}
            loading={inferring}
            onClick={runBatchInfer}
          >
            批量推导
          </Button>,
        ]}
        request={async (params) => {
          const res = await getLabelPendingElements({
            current: params.current,
            pageSize: params.pageSize,
            confidence: params.confidence || undefined,
            keyword: params.keyword || undefined,
          });
          return { data: res?.rows || [], total: res?.total || 0, success: res?.code === 200 };
        }}
        pagination={{ defaultPageSize: 20, showSizeChanger: true, showTotal: (t) => `共 ${t} 条` }}
      />

      {progress ? (
        <Card size="small" style={{ marginTop: 12 }}>
          <Progress
            percent={progress.total ? Math.round((progress.done / progress.total) * 100) : 0}
            active={inferring}
            format={() => `${progress.done} / ${progress.total}`}
          />
        </Card>
      ) : null}

      <Drawer
        title={`法规要素补录：${current?.productName || ''}`}
        width={720}
        open={editorOpen}
        onClose={() => setEditorOpen(false)}
        extra={
          <Space>
            <Button onClick={() => setEditorOpen(false)}>取消</Button>
            <Button type="primary" loading={saving} onClick={handleSave}>
              保存并确认
            </Button>
          </Space>
        }
      >
        <Form form={form} layout="vertical">
          <Row gutter={12}>
            <Col span={12}>
              <Form.Item label="CAS 号">
                <Input value={current?.casNumber || '未登记'} disabled />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item label="危险性类别">
                <Input value={current?.hazardCategory || '未登记'} disabled />
              </Form.Item>
            </Col>
          </Row>
          <Row gutter={12}>
            <Col span={12}>
              <Form.Item label="警示词" name="signalWord">
                <Select options={SIGNAL_OPTIONS} />
              </Form.Item>
            </Col>
            <Col span={12}>
              <Form.Item
                label={
                  <span>
                    象形图
                    <Tooltip title="GB 15258-2009：每种化学品最多 2 个标志">
                      <span style={{ color: '#8c8677', marginLeft: 4, fontWeight: 400 }}>（最多 2 个）</span>
                    </Tooltip>
                  </span>
                }
                name="pictogramCodes"
                rules={[
                  {
                    validator: (_, value) =>
                      !value || value.length <= 2
                        ? Promise.resolve()
                        : Promise.reject(new Error('GB 15258-2009 规定最多 2 个象形图')),
                  },
                ]}
              >
                <Select mode="multiple" allowClear options={PICTOGRAMS} placeholder="选择象形图" />
              </Form.Item>
            </Col>
          </Row>
          <Form.Item label="危险性说明（H 语句，每行一条）" name="hazardLines">
            <Input.TextArea rows={4} placeholder={'如：易燃\n高腐蚀性'} />
          </Form.Item>
          <Form.Item label="防范措施 · 预防（P）" name="prevention">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Form.Item label="防范措施 · 事故响应（P）" name="response">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Form.Item label="防范措施 · 安全储存（P）" name="storage">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Form.Item label="防范措施 · 废弃处置（P）" name="disposal">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Form.Item label="灭火说明" name="fireFightingNote">
            <Input placeholder="如：适用灭火介质：干粉、二氧化碳、砂土" />
          </Form.Item>
        </Form>
      </Drawer>
    </PageContainer>
  );
};

export default LabelElementWorkbench;
