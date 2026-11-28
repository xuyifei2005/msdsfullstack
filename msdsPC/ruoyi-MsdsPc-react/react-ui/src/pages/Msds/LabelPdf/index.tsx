import React, { useRef, useState } from 'react';
import { PageContainer } from '@ant-design/pro-components';
import type { ProColumns, ActionType } from '@ant-design/pro-components';
import { ProTable } from '@ant-design/pro-components';
import { Button, Modal, Radio, Select, Space, message } from 'antd';
import { DownloadOutlined, PrinterOutlined } from '@ant-design/icons';
import {
  downloadLabelBatchPdf,
  downloadLabelPdfArchive,
  getLabelChemicals,
  getLabelPdfArchives,
  type ChemicalOption,
  type LabelPdfArchive,
} from '@/services/msds/label';

/**
 * 标签 PDF 归档
 *
 * <p>归档文件由工作台「归档 PDF」生成，落盘在服务端 uploadPath 下；
 * 本页提供归档检索、下载与批量拼版（A4 多标签 / 卷标连续纸）。</p>
 */
const LabelPdfList: React.FC = () => {
  const actionRef = useRef<ActionType>();
  const [batchOpen, setBatchOpen] = useState(false);
  const [mode, setMode] = useState<'a4' | 'roll'>('a4');
  const [options, setOptions] = useState<ChemicalOption[]>([]);
  const [selected, setSelected] = useState<number[]>([]);
  const [keyword, setKeyword] = useState('');
  const [generating, setGenerating] = useState(false);

  const searchChemicals = async (kw: string) => {
    setKeyword(kw);
    try {
      const res = await getLabelChemicals(kw, 50);
      setOptions(res?.rows || []);
    } catch (e) {
      setOptions([]);
    }
  };

  const handleBatch = async () => {
    if (!selected.length) {
      message.warning('请先选择要拼版的化学品');
      return;
    }
    setGenerating(true);
    try {
      await downloadLabelBatchPdf(selected, undefined, mode, false);
      message.success('拼版 PDF 已生成');
      setBatchOpen(false);
    } catch (e) {
      message.error('拼版生成失败，可能存在法定要素缺失的化学品');
    } finally {
      setGenerating(false);
    }
  };

  const columns: ProColumns<LabelPdfArchive>[] = [
    {
      title: '化学品',
      dataIndex: 'productName',
      width: 260,
      render: (_, row) => (
        <div>
          <div style={{ fontWeight: 500 }}>{row.productName || `ID ${row.msdsId}`}</div>
          <div style={{ fontSize: 12, color: '#8c8677' }}>CAS {row.casNumber || '-'}</div>
        </div>
      ),
    },
    {
      title: '标签尺寸',
      dataIndex: 'labelSize',
      width: 130,
      hideInSearch: true,
      render: (_, row) => row.labelSize || '-',
    },
    {
      title: '归档文件',
      dataIndex: 'fileName',
      width: 260,
      hideInSearch: true,
      render: (_, row) => (
        <span style={{ fontSize: 12, color: '#475569' }}>{row.fileName || '-'}</span>
      ),
    },
    {
      title: '大小',
      dataIndex: 'fileSize',
      width: 90,
      hideInSearch: true,
      render: (_, row) =>
        row.fileSize ? `${(row.fileSize / 1024).toFixed(1)} KB` : '-',
    },
    {
      title: '操作人',
      dataIndex: 'createBy',
      width: 110,
      hideInSearch: true,
    },
    {
      title: '归档时间',
      dataIndex: 'createTime',
      width: 170,
      hideInSearch: true,
    },
    {
      title: '操作',
      dataIndex: 'id',
      width: 110,
      hideInSearch: true,
      render: (_, row) => (
        <Button
          type="link"
          size="small"
          icon={<DownloadOutlined />}
          onClick={() => downloadLabelPdfArchive(row.id)}
        >
          下载
        </Button>
      ),
    },
  ];

  return (
    <PageContainer
      title="标签 PDF 归档"
      subTitle="后端生成的 GB 15258-2009 标签 PDF 归档与批量拼版"
    >
      <ProTable
        actionRef={actionRef}
        rowKey="id"
        columns={columns}
        request={async (params) => {
          const res = await getLabelPdfArchives({
            productName: params.productName as string,
          });
          return {
            data: res?.rows || [],
            success: true,
            total: res?.total || 0,
          };
        }}
        search={{ labelWidth: 80 }}
        pagination={{ defaultPageSize: 10 }}
        toolBarRender={() => [
          <Button
            key="batch"
            type="primary"
            icon={<PrinterOutlined />}
            onClick={() => {
              searchChemicals('');
              setSelected([]);
              setBatchOpen(true);
            }}
          >
            批量拼版
          </Button>,
        ]}
      />

      <Modal
        title="批量拼版"
        open={batchOpen}
        onCancel={() => setBatchOpen(false)}
        onOk={handleBatch}
        confirmLoading={generating}
        okText="生成 PDF"
        width={640}
      >
        <Space direction="vertical" style={{ width: '100%' }}>
          <div>
            <div style={{ marginBottom: 6, color: '#334155' }}>拼版方式</div>
            <Radio.Group
              value={mode}
              onChange={(e) => setMode(e.target.value)}
              options={[
                { label: 'A4 多标签拼版（每页排多个标签）', value: 'a4' },
                { label: '卷标连续纸（页宽=标签宽，逐张输出）', value: 'roll' },
              ]}
            />
          </div>
          <div>
            <div style={{ marginBottom: 6, color: '#334155' }}>选择化学品</div>
            <Select
              mode="multiple"
              showSearch
              allowClear
              style={{ width: '100%' }}
              placeholder="输入名称或 CAS 搜索后选择"
              filterOption={false}
              onSearch={searchChemicals}
              options={options.map((o) => ({
                label: `${o.productName}${o.casNumber ? '（CAS ' + o.casNumber + '）' : ''}`,
                value: o.id,
              }))}
            />
            <div style={{ marginTop: 6, fontSize: 12, color: '#8c8677' }}>
              已选 {selected.length} 条；法定要素缺失的化学品会被后端阻断，需先补录。
            </div>
          </div>
        </Space>
      </Modal>
    </PageContainer>
  );
};

export default LabelPdfList;
