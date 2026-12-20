import React, { useRef, useState } from 'react';
import { Button, Card, DatePicker, Descriptions, Input, Modal, Space, Table, Tag, Drawer, Empty } from 'antd';
import { PageContainer, ProTable } from '@ant-design/pro-components';
import { useRequest } from '@umijs/max';
import moment from 'moment';
import {
  listCompatAnalysis, getCompatDetail, exportCompatPdf, LEVEL_META,
  CompatPair, CompatZone,
} from '@/services/msds/compatibility';

const { RangePicker } = DatePicker;

/** 配伍禁忌分析记录 */
export default function CompatibilityHistory() {
  const actionRef = useRef<any>();
  const [detailOpen, setDetailOpen] = useState(false);
  const [detail, setDetail] = useState<any>(null);

  const openDetail = async (id: number) => {
    const res: any = await getCompatDetail(id);
    setDetail(res.data);
    setDetailOpen(true);
  };

  const columns = [
    { title: '分析单号', dataIndex: 'analysisNo', width: 210 },
    { title: '提交人', dataIndex: 'userName', width: 120 },
    { title: '来源', dataIndex: 'sourceType', width: 90, render: (v: string) => ({
      UPLOAD: '文件', PASTE: '粘贴', PICK: '勾选', MANUAL: '手动',
    } as any)[v] || v },
    { title: '条目数', dataIndex: 'itemCount', width: 80 },
    { title: '已匹配', dataIndex: 'matchedCount', width: 80 },
    {
      title: '禁忌/分离对', dataIndex: 'tabooCount', width: 100,
      render: (v: number) => <Tag color={v > 0 ? 'red' : 'green'}>{v}</Tag>,
    },
    { title: '规则版本', dataIndex: 'ruleVersion', width: 150 },
    { title: '分析时间', dataIndex: 'createTime', width: 170 },
    {
      title: '操作', width: 150, valueType: 'option',
      render: (_: any, r: any) => (
        <Space>
          <a onClick={() => openDetail(r.id)}>查看</a>
          <a onClick={async () => { await exportCompatPdf(r.id); }}>导出</a>
        </Space>
      ),
    },
  ];

  return (
    <PageContainer title="配伍禁忌分析记录" subTitle="历史分析单留痕与复核">
      <Card>
        <ProTable
          rowKey="id"
          columns={columns as any}
          search={false}
          options={false}
          request={async (params) => {
            const res: any = await listCompatAnalysis({ ...params });
            return { data: res.rows || [], total: res.total || 0, success: true };
          }}
          actionRef={actionRef}
          pagination={{ pageSize: 10, showSizeChanger: true }}
          scroll={{ x: 1100 }}
        />
      </Card>

      <Drawer
        title="分析单详情"
        width={820}
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
      >
        {detail && (
          <>
            <Descriptions bordered size="small" column={2} style={{ marginBottom: 16 }}>
              <Descriptions.Item label="分析单号">{detail.analysis?.analysisNo}</Descriptions.Item>
              <Descriptions.Item label="提交人">{detail.analysis?.userName}</Descriptions.Item>
              <Descriptions.Item label="条目数">{detail.analysis?.itemCount}</Descriptions.Item>
              <Descriptions.Item label="禁忌对数">{detail.analysis?.tabooCount}</Descriptions.Item>
              <Descriptions.Item label="规则版本">{detail.analysis?.ruleVersion}</Descriptions.Item>
              <Descriptions.Item label="分析时间">{detail.analysis?.createTime}</Descriptions.Item>
            </Descriptions>
            <Card title="逐对判定" size="small">
              <Table
                size="small" rowKey={(r) => `${(r as CompatPair).itemA}-${(r as CompatPair).itemB}`}
                columns={[
                  { title: '品名A', dataIndex: 'nameA', ellipsis: true },
                  { title: '品名B', dataIndex: 'nameB', ellipsis: true },
                  { title: '判定', dataIndex: 'level', width: 100, render: (v: string) => {
                    const m = LEVEL_META[v] || LEVEL_META.UNKNOWN;
                    return <Tag color={m.color}>{m.label}</Tag>;
                  } },
                  { title: '依据', dataIndex: 'basis', ellipsis: true },
                ]}
                dataSource={detail.pairs || []}
                pagination={false}
                scroll={{ y: 300 }}
              />
            </Card>
            <Card title="推荐分区" size="small" style={{ marginTop: 16 }}>
              {(detail.layout || []).map((z: CompatZone, i: number) => (
                <div key={i} style={{ marginBottom: 8 }}>
                  <Tag color="blue">{z.zone}</Tag>
                  <span style={{ fontSize: 12 }}>{z.members.join('、')}</span>
                </div>
              ))}
              {(!detail.layout || detail.layout.length === 0) && <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} />}
            </Card>
          </>
        )}
      </Drawer>
    </PageContainer>
  );
}
