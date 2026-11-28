import React from 'react';
import { PageContainer } from '@ant-design/pro-components';
import { ProTable } from '@ant-design/pro-components';
import { Table, Tag, Typography } from 'antd';
import { getLabelTemplates, type LabelTemplate } from '@/services/msds/label';

const { Paragraph, Text } = Typography;

/**
 * 标签模板
 *
 * <p>系统内置 GB 15258-2009 标准式样模板（只读）。</p>
 * <p>尺寸说明：小标签 100×100mm / 150×150mm / 200×200mm，A4 横版 297×210mm，以及简化标签。</p>
 */
/**
 * 标签最低尺寸（GB 15258-2009 表2，与 GB 13690-2009 标签尺寸一致）
 *
 * <p>容器或包装容积越小，标签最低尺寸越低；容积 ≤ 0.1L 时可使用简化标签。</p>
 */
const MIN_SIZE_ROWS = [
  { key: '1', volume: '≤ 0.1', size: '使用简化标签', note: '简化标签可不含防范说明' },
  { key: '2', volume: '> 0.1 ~ ≤ 3', size: '50 × 75', note: '—' },
  { key: '3', volume: '> 3 ~ ≤ 50', size: '75 × 100', note: '—' },
  { key: '4', volume: '> 50 ~ ≤ 500', size: '100 × 150', note: '—' },
  { key: '5', volume: '> 500 ~ ≤ 1000', size: '150 × 200', note: '—' },
  { key: '6', volume: '> 1000', size: '200 × 300', note: '—' },
];

const LabelTemplateList: React.FC = () => {
  const columns = [
    { title: '模板名称', dataIndex: 'templateName', width: 260 },
    { title: '模板编码', dataIndex: 'templateCode', width: 180 },
    {
      title: '标准依据',
      dataIndex: 'standardRef',
      width: 180,
      render: (_: unknown, row: LabelTemplate) => row.standardRef || '-',
    },
    {
      title: '尺寸（mm）',
      dataIndex: 'labelWidthMm',
      width: 140,
      render: (_: unknown, row: LabelTemplate) => `${row.labelWidthMm} × ${row.labelHeightMm}`,
    },
    {
      title: '类型',
      dataIndex: 'simplified',
      width: 110,
      render: (_: unknown, row: LabelTemplate) =>
        row.simplified === 1 ? <Tag color="cyan">简化标签</Tag> : <Tag>标准式样</Tag>,
    },
    {
      title: '来源',
      dataIndex: 'isSystem',
      width: 100,
      render: (_: unknown, row: LabelTemplate) =>
        row.isSystem === 1 ? <Tag color="blue">系统内置</Tag> : <Tag>自定义</Tag>,
    },
    {
      title: '备注',
      dataIndex: 'remark',
      render: (_: unknown, row: LabelTemplate) => row.remark || '-',
    },
  ];

  return (
    <PageContainer title="标签模板" subTitle="GB 15258-2009 标准式样标签模板与尺寸对照">
      <Paragraph type="secondary" style={{ marginBottom: 12 }}>
        <Text>
          打印时须在浏览器打印对话框中选择与模板尺寸一致的纸张规格，缩放设为 100%、边距设为「无」。
        </Text>
      </Paragraph>
      <ProTable<LabelTemplate>
        rowKey="id"
        columns={columns}
        size="small"
        search={false}
        options={{ reload: true, setting: true }}
        toolBarRender={false}
        request={async () => {
          const res = await getLabelTemplates();
          const data = res?.data || [];
          return { data, total: data.length, success: res?.code === 200 };
        }}
        pagination={false}
      />

      <Paragraph type="secondary" style={{ margin: '20px 0 8px' }}>
        <Text strong>标签最低尺寸（GB 15258-2009 表2）</Text>
      </Paragraph>
      <Table
        size="small"
        pagination={false}
        rowKey="key"
        dataSource={MIN_SIZE_ROWS}
        columns={[
          { title: '容器或包装容积（L）', dataIndex: 'volume', width: 200 },
          { title: '标签最低尺寸（mm×mm）', dataIndex: 'size', width: 200 },
          { title: '说明', dataIndex: 'note' },
        ]}
      />
      <Paragraph type="secondary" style={{ marginTop: 12 }}>
        <Text>
          印刷要求（GB 15258-2009 §5.3）：标签边缘加黑色边框，边框宽度 ≥ 1mm，边框外留 ≥ 3mm 空白；
          象形图须在较远距离、烟雾条件下或容器部分模糊不清时仍可辨识。
        </Text>
      </Paragraph>
    </PageContainer>
  );
};

export default LabelTemplateList;
