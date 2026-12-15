import React, { useState } from 'react';
import {
  Card, Input, Button, InputNumber, Row, Col, Table, Tag, Space, Empty, Spin,
  message, Alert, Typography, Tabs, Upload, Select, Statistic, Divider,
} from 'antd';
import {
  ExperimentOutlined, SafetyCertificateOutlined, UploadOutlined, PlusOutlined,
  DeleteOutlined, ThunderboltOutlined, SaveOutlined, DownloadOutlined, InfoCircleOutlined,
} from '@ant-design/icons';
import { PageContainer } from '@ant-design/pro-components';
import {
  analyzeCompat, saveCompat, exportCompatPdf, LEVEL_META,
  CompatInputItem, CompatResult, CompatResultItem, CompatPair, CompatZone,
} from '@/services/msds/compatibility';

const { Text, Paragraph, Title } = Typography;
const { TextArea } = Input;

/**
 * 配伍禁忌分析工作台
 * 依据 GB 15603-2022 附录A + §5.9/5.10 + 实验室通行规则，
 * 真实 SDS 数据判定，缺失如实标注「需人工复核」。
 */
export default function CompatibilityWorkbench() {
  const [sourceType, setSourceType] = useState<string>('PASTE');
  const [pasteText, setPasteText] = useState<string>('');
  const [items, setItems] = useState<CompatInputItem[]>([]);
  const [result, setResult] = useState<CompatResult | null>(null);
  const [loading, setLoading] = useState(false);
  const [analysisNo, setAnalysisNo] = useState<string>('');

  // 粘贴解析：每行一条，支持 "名称, CAS, 数量" 或仅名称，Tab/逗号/空格分隔
  const parsePaste = () => {
    const lines = pasteText.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
    const parsed: CompatInputItem[] = lines.map((line) => {
      const parts = line.split(/[\t,，]+/).map((p) => p.trim());
      return { name: parts[0] || '', cas: parts[1] || '', quantity: parts[2] || '' };
    }).filter((x) => x.name);
    setItems(parsed);
    message.success(`已解析 ${parsed.length} 条清单`);
  };

  // Excel/CSV 上传：读取文本按行解析（无需额外依赖）
  const handleUpload = (file: File) => {
    const reader = new FileReader();
    reader.onload = (e) => {
      const text = String(e.target?.result || '');
      const lines = text.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
      const parsed: CompatInputItem[] = lines.map((line) => {
        const parts = line.split(/[\t,，]+/).map((p) => p.trim());
        return { name: parts[0] || '', cas: parts[1] || '', quantity: parts[2] || '' };
      }).filter((x) => x.name && x.name !== '品名' && x.name !== '名称');
      setItems(parsed);
      setSourceType('UPLOAD');
      message.success(`已从文件解析 ${parsed.length} 条清单`);
    };
    reader.readAsText(file, 'UTF-8');
    return false;
  };

  const updateItem = (idx: number, key: keyof CompatInputItem, value: string) => {
    const next = [...items];
    next[idx] = { ...next[idx], [key]: value };
    setItems(next);
  };
  const removeItem = (idx: number) => setItems(items.filter((_, i) => i !== idx));
  const addItem = () => setItems([...items, { name: '', cas: '', quantity: '' }]);

  const doAnalyze = async () => {
    if (!items.length || items.some((x) => !x.name.trim())) {
      message.warning('清单为空或存在未填写品名的行');
      return;
    }
    setLoading(true);
    try {
      const res: any = await analyzeCompat({ items, sourceType });
      setResult(res.data);
      message.success('分析完成');
    } catch (e: any) {
      message.error(e?.msg || '分析失败');
    } finally {
      setLoading(false);
    }
  };

  const doSave = async () => {
    if (!result) return;
    try {
      const id: any = await saveCompat({ result, analysisNo: analysisNo || undefined, sourceType });
      message.success(`已保存，分析单号记录 ID=${id.data}`);
    } catch (e: any) {
      message.error(e?.msg || '保存失败');
    }
  };

  const doExport = async () => {
    if (!analysisNo) {
      message.warning('请先保存分析单再导出');
      return;
    }
    try {
      await exportCompatPdf(Number(analysisNo));
      message.success('导出成功');
    } catch (e: any) {
      message.error(e?.msg || '导出失败');
    }
  };

  const itemColumns = [
    { title: '#', dataIndex: 'lineNo', width: 44 },
    { title: '输入品名', dataIndex: 'inputName', ellipsis: true },
    { title: 'CAS', dataIndex: 'inputCas', width: 110, ellipsis: true },
    {
      title: '匹配', dataIndex: 'matched', width: 90,
      render: (v: number) => v === 1 ? <Tag color="green">已匹配</Tag> : <Tag color="default">未匹配</Tag>,
    },
    { title: '危险类别', dataIndex: 'hazardCategory', ellipsis: true, render: (v: string) => v || '-' },
    {
      title: '提示', dataIndex: 'warning', ellipsis: true,
      render: (v: string) => v ? <Text type="warning" style={{ fontSize: 12 }}>{v}</Text> : '-',
    },
  ];

  const pairColumns = [
    { title: '品名 A', dataIndex: 'nameA', ellipsis: true },
    { title: '品名 B', dataIndex: 'nameB', ellipsis: true },
    {
      title: '判定', dataIndex: 'level', width: 100,
      render: (v: string) => {
        const m = LEVEL_META[v] || LEVEL_META.UNKNOWN;
        return <Tag color={m.color}>{m.label}</Tag>;
      },
    },
    {
      title: '储存方式', dataIndex: 'storageMode', width: 100,
      render: (v: string) => v ? ({ ISOLATED: '隔离', CUT_OFF: '隔开', DETACHED: '分离' } as any)[v] || v : '-',
    },
    { title: '依据', dataIndex: 'basis', ellipsis: true, render: (v: string) => v || '-' },
    {
      title: '置信度', dataIndex: 'confidence', width: 80,
      render: (v: string) => <Tag color={v === 'high' ? 'blue' : v === 'mid' ? 'orange' : 'default'}>{v}</Tag>,
    },
  ];

  return (
    <PageContainer
      title="配伍禁忌与储存建议"
      subTitle="依据 GB 15603-2022 附录A · 真实 SDS 数据判定"
      extra={[
        <Input key="no" placeholder="分析单号(保存后)" value={analysisNo} onChange={(e) => setAnalysisNo(e.target.value)} style={{ width: 210 }} />,
        <Button key="save" icon={<SaveOutlined />} onClick={doSave} disabled={!result}>保存</Button>,
        <Button key="export" icon={<DownloadOutlined />} onClick={doExport} disabled={!analysisNo}>导出PDF</Button>,
      ]}
    >
      <Alert
        type="info"
        showIcon
        icon={<InfoCircleOutlined />}
        message="判定说明"
        description="系统按危险类别对照 GB 15603-2022 配存表自动判定禁忌与储存方式；禁配物文本仅作补充。危险类别为「无资料」的品名会降级为人工复核，不编造结论。结果为辅助建议，须经人工复核。"
        style={{ marginBottom: 16 }}
      />

      <Row gutter={16}>
        {/* 左：清单输入 */}
        <Col xs={24} lg={8}>
          <Card title="① 危化品清单" size="small">
            <Tabs
              size="small"
              activeKey={sourceType}
              onChange={(k) => setSourceType(k)}
              items={[
                {
                  key: 'PASTE', label: '文本粘贴',
                  children: (
                    <>
                      <TextArea
                        rows={5}
                        placeholder={'每行一条：品名, CAS, 数量\n例：硫酸, 7664-93-9, 500mL\n乙醇, 64-17-5, 1L'}
                        value={pasteText}
                        onChange={(e) => setPasteText(e.target.value)}
                      />
                      <Button block style={{ marginTop: 8 }} onClick={parsePaste}>解析为清单</Button>
                    </>
                  ),
                },
                {
                  key: 'UPLOAD', label: '文件上传',
                  children: (
                    <Upload beforeUpload={handleUpload} showUploadList={false} accept=".csv,.txt,.tsv">
                      <Button block icon={<UploadOutlined />}>上传 CSV / TXT（首列品名）</Button>
                    </Upload>
                  ),
                },
                {
                  key: 'MANUAL', label: '手动录入',
                  children: <Button block icon={<PlusOutlined />} onClick={addItem}>添加一行</Button>,
                },
              ]}
            />
            <Divider orientation="left" plain style={{ margin: '12px 0 8px' }}>清单明细（{items.length}）</Divider>
            <div style={{ maxHeight: 320, overflow: 'auto' }}>
              {items.length === 0 && <Empty description="暂无清单" image={Empty.PRESENTED_IMAGE_SIMPLE} />}
              {items.map((it, idx) => (
                <Space key={idx} style={{ display: 'flex', marginBottom: 6 }} align="center">
                  <Input size="small" placeholder="品名" value={it.name} onChange={(e) => updateItem(idx, 'name', e.target.value)} style={{ width: 160 }} />
                  <Input size="small" placeholder="CAS" value={it.cas} onChange={(e) => updateItem(idx, 'cas', e.target.value)} style={{ width: 110 }} />
                  <Button size="small" danger icon={<DeleteOutlined />} onClick={() => removeItem(idx)} />
                </Space>
              ))}
            </div>
            <Button type="primary" block icon={<ThunderboltOutlined />} loading={loading} onClick={doAnalyze} style={{ marginTop: 12 }}>
              开始配伍分析
            </Button>
          </Card>
        </Col>

        {/* 中：判定结果 */}
        <Col xs={24} lg={9}>
          <Card title="② 判定结果" size="small">
            {!result && <Empty description="请先提交清单并分析" image={Empty.PRESENTED_IMAGE_SIMPLE} />}
            {result && (
              <>
                <Row gutter={8} style={{ marginBottom: 12 }}>
                  <Col span={6}><Card size="small"><Statistic title="清单条目" value={result.summary.itemCount} /></Card></Col>
                  <Col span={6}><Card size="small"><Statistic title="已匹配" value={result.summary.matchedCount} /></Card></Col>
                  <Col span={6}><Card size="small"><Statistic title="未匹配" value={result.summary.unmatchedCount} /></Card></Col>
                  <Col span={6}><Card size="small"><Statistic title="禁忌/分离对" value={result.summary.tabooCount} valueStyle={{ color: '#cf1322' }} /></Card></Col>
                </Row>
                <Paragraph type="secondary" style={{ fontSize: 12 }}>
                  规则版本：{result.ruleVersion}
                </Paragraph>
                <Table
                  size="small"
                  rowKey={(r) => `${r.itemA}-${r.itemB}`}
                  columns={pairColumns as any}
                  dataSource={result.pairs}
                  pagination={{ pageSize: 8, size: 'small' }}
                  locale={{ emptyText: '无逐对判定' }}
                  scroll={{ x: 640 }}
                />
                <Divider orientation="left" plain>清单匹配明细</Divider>
                <Table
                  size="small"
                  rowKey="lineNo"
                  columns={itemColumns as any}
                  dataSource={result.items}
                  pagination={false}
                  scroll={{ x: 560 }}
                />
              </>
            )}
          </Card>
        </Col>

        {/* 右：分区图示 + 储存建议 */}
        <Col xs={24} lg={7}>
          <Card title="③ 推荐储存分区图" size="small">
            {!result && <Empty description="分析后生成" image={Empty.PRESENTED_IMAGE_SIMPLE} />}
            {result && <ZoneChart zones={result.layout} />}
          </Card>
          {result && (
            <Card title="法规依据与声明" size="small" style={{ marginTop: 16 }}>
              <ul style={{ fontSize: 12, paddingLeft: 18, margin: 0 }}>
                <li>GB 15603-2022 §5.1 隔离 / 隔开 / 分离储存</li>
                <li>§5.9 剧毒、易燃气体、遇水放出易燃气体等应分离储存</li>
                <li>§5.10 管制类备案与双人双锁</li>
                <li>附录A 配存表：○可混存 / ×禁忌隔开 / 分分类隔离≥2m / 消灭火方法不同</li>
              </ul>
              <Paragraph type="secondary" style={{ fontSize: 11, marginTop: 8 }}>{result.disclaimer}</Paragraph>
            </Card>
          )}
        </Col>
      </Row>
    </PageContainer>
  );
}

/** 推荐分区图（SVG，按柜位类型分组展示成员） */
function ZoneChart({ zones }: { zones: CompatZone[] }) {
  if (!zones || zones.length === 0) {
    return <Empty description="无可分区数据" image={Empty.PRESENTED_IMAGE_SIMPLE} />;
  }
  const dangerZones = ['氧化剂柜', '易燃有机柜', '剧毒品柜', '遇水反应品柜', '爆炸品专库'];
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
      {zones.map((z, i) => {
        const danger = dangerZones.includes(z.zone);
        return (
          <div
            key={i}
            style={{
              border: `1px solid ${danger ? '#ffa39e' : '#b7eb8f'}`,
              borderLeft: `4px solid ${danger ? '#cf1322' : '#237804'}`,
              borderRadius: 4,
              padding: '8px 10px',
              background: danger ? '#fff7f6' : '#f6ffed',
            }}
          >
            <Text strong style={{ fontSize: 13 }}>{z.zone}</Text>
            <div style={{ marginTop: 4 }}>
              {z.members.map((m, j) => (
                <Tag key={j} style={{ marginBottom: 4 }}>{m}</Tag>
              ))}
            </div>
          </div>
        );
      })}
      <Text type="secondary" style={{ fontSize: 11, marginTop: 4 }}>
        红色为高风险柜位，须与其他柜位隔开/分离；同区存放两种以上危险品时悬挂最高等级性能标志。
      </Text>
    </div>
  );
}
