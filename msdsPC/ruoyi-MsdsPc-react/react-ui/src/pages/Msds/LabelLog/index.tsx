import React, { useRef } from 'react';
import { PageContainer } from '@ant-design/pro-components';
import type { ProColumns, ActionType } from '@ant-design/pro-components';
import { ProTable } from '@ant-design/pro-components';
import { Tag } from 'antd';
import { getLabelPrintLogs, type LabelPrintLog } from '@/services/msds/label';

/**
 * 标签打印记录
 *
 * <p>数据来自 msds_label_print_log（后端写入），用于标签张数审计与运营统计。</p>
 */
const LabelLogList: React.FC = () => {
  const actionRef = useRef<ActionType>();

  const columns: ProColumns<LabelPrintLog>[] = [
    {
      title: '化学品',
      dataIndex: 'msdsId',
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
      title: '批号',
      dataIndex: 'batchNo',
      width: 150,
      fieldProps: { placeholder: '批号（精确匹配）' },
      render: (_, row) => row.batchNo || '-',
    },
    {
      title: '张数',
      dataIndex: 'printCount',
      width: 80,
      hideInSearch: true,
    },
    {
      title: '标签尺寸',
      dataIndex: 'labelSize',
      width: 120,
      hideInSearch: true,
      render: (_, row) => row.labelSize || '-',
    },
    {
      title: '合规警示',
      dataIndex: 'warnConfirmed',
      width: 110,
      hideInSearch: true,
      render: (_, row) =>
        row.warnConfirmed === 1 ? (
          <Tag color="orange">带警示打印</Tag>
        ) : (
          <Tag color="green">合规打印</Tag>
        ),
    },
    {
      title: '操作人',
      dataIndex: 'operator',
      width: 120,
      fieldProps: { placeholder: '操作人' },
    },
    {
      title: '打印时间',
      dataIndex: 'printTime',
      width: 170,
      hideInSearch: true,
    },
  ];

  return (
    <PageContainer title="标签打印记录" subTitle="危化品标签打印的审计留痕与用量统计">
      <ProTable<LabelPrintLog>
        actionRef={actionRef}
        rowKey="id"
        columns={columns}
        size="small"
        search={{ labelWidth: 70 }}
        options={{ reload: true, setting: true }}
        request={async (params) => {
          const res = await getLabelPrintLogs({
            current: params.current,
            pageSize: params.pageSize,
            operator: params.operator || undefined,
            batchNo: params.batchNo || undefined,
          });
          return { data: res?.rows || [], total: res?.total || 0, success: res?.code === 200 };
        }}
        pagination={{ defaultPageSize: 20, showSizeChanger: true, showTotal: (t) => `共 ${t} 条` }}
      />
    </PageContainer>
  );
};

export default LabelLogList;
