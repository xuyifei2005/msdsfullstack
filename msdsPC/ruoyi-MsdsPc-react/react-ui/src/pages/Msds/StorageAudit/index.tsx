import React, { useState } from 'react';
import { Card, Row, Col, Button, Table, Tag, Typography, Statistic, Alert, Space, Empty } from 'antd';
import { SafetyCertificateOutlined, ReloadOutlined, WarningOutlined } from '@ant-design/icons';
import { PageContainer } from '@ant-design/pro-components';
import { runAudit, LEVEL_META } from '@/services/msds/storage';

const { Text, Paragraph } = Typography;

/**
 * 全库落位合规巡检
 * 对同房间/同柜在库物品两两套配伍规则，列出违反隔离/隔开/分离要求的组合。
 */
export default function StorageAudit() {
  const [result, setResult] = useState<any>(null);
  const [loading, setLoading] = useState(false);

  const scan = async () => {
    setLoading(true);
    try {
      const res = await runAudit();
      setResult(res?.data || null);
    } finally { setLoading(false); }
  };

  return (
    <PageContainer title="落位合规巡检"
      subTitle="全库扫描：同柜不得隔开物、同房间不得分离物（GB 15603-2022 §3.3/3.4/3.5）"
      extra={[
        <Button key="scan" type="primary" icon={<SafetyCertificateOutlined />} loading={loading} onClick={scan}>执行巡检</Button>,
      ]}>
      <Alert type="info" showIcon style={{ marginBottom: 12 }}
        message="巡检依据"
        description="对真实在库台账的两两组合，复用配伍规则引擎判定后按物理层级核对：需隔开（CUT_OFF）却同柜、需分离（DETACHED）却同房间，均列为违规。结果须人工复核，最终以各物质 SDS 第10节为准。" />

      {!result ? (
        <Card><Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="点击「执行巡检」扫描当前在库台账" /></Card>
      ) : (
        <>
          <Row gutter={[12, 12]} style={{ marginBottom: 12 }}>
            <Col span={6}><Card size="small"><Statistic title="在库物品数" value={result.occupiedCount ?? 0} /></Card></Col>
            <Col span={6}><Card size="small"><Statistic title="比对组合数" value={result.checkedPairs ?? 0} /></Card></Col>
            <Col span={6}><Card size="small"><Statistic title="违规项" value={result.violationCount ?? 0} valueStyle={{ color: result.violationCount > 0 ? '#cf1322' : '#389e0d' }} /></Card></Col>
            <Col span={6}><Card size="small"><Statistic title="扫描时间" value={result.scanTime ? new Date(result.scanTime).toLocaleString() : '-'} valueStyle={{ fontSize: 14 }} /></Card></Col>
          </Row>

          {result.violationCount > 0 && (
            <Alert type="error" showIcon icon={<WarningOutlined />} style={{ marginBottom: 12 }}
              message={`发现 ${result.violationCount} 项落位违规，请尽快调整库位`} />
          )}

          <Card size="small" title="违规明细">
            <Table rowKey={(r: any) => `${r.slotA}-${r.slotB}`} size="small" dataSource={result.violations || []}
              pagination={{ pageSize: 10 }}
              columns={[
                { title: '物品A', dataIndex: 'productA', render: (v, r) => <div><Text>{v}</Text><br /><Text type="secondary" style={{ fontSize: 10 }}>{r.locationA}</Text></div> },
                { title: '物品B', dataIndex: 'productB', render: (v, r) => <div><Text>{v}</Text><br /><Text type="secondary" style={{ fontSize: 10 }}>{r.locationB}</Text></div> },
                { title: '配伍等级', dataIndex: 'level', render: (v) => { const m = LEVEL_META[v]; return <Tag color={m?.color}>{m?.label || v}</Tag>; } },
                { title: '托管方式', dataIndex: 'storageMode', render: (v) => v ? <Tag>{v}</Tag> : '—' },
                { title: '应满足', dataIndex: 'requirement', render: (v) => <Tag color="red">{v}</Tag> },
                { title: '依据', dataIndex: 'basis', width: 260, render: (v) => <Text type="secondary" style={{ fontSize: 11 }}>{v}</Text> },
              ]}
              locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="未发现落位违规" /> }}
            />
          </Card>
          <Paragraph type="secondary" style={{ marginTop: 12 }}>{result.disclaimer}</Paragraph>
        </>
      )}
    </PageContainer>
  );
}
