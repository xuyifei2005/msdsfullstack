import React, { useRef, useState } from 'react';
import { PageContainer, ProTable } from '@ant-design/pro-components';
import { Alert, Button, Form, Input, Modal, Space, Switch, Tag, Typography, message } from 'antd';
import { DeleteOutlined, EditOutlined, PlusOutlined, SyncOutlined } from '@ant-design/icons';
import {
  addLabelSupplier,
  backfillLabelSuppliers,
  getLabelSuppliers,
  removeLabelSupplier,
  updateLabelSupplier,
  type LabelSupplierRecord,
} from '@/services/msds/label';

const { Paragraph, Text } = Typography;

/**
 * 标签企业档案
 *
 * <p>GB 15258-2009 4.2.8 生产企业名称、地址、邮编、电话；4.2.9 应急咨询电话。
 * 库内 msds_main 企业字段有 2801 条是「无资料」占位值，标签无法通过合规校验。
 * 本页集中维护单位 → 企业五字段，再批量回填或单条补录。</p>
 */
const LabelSupplierList: React.FC = () => {
  const actionRef = useRef<any>();
  const [form] = Form.useForm();
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<LabelSupplierRecord | undefined>();
  const [saving, setSaving] = useState(false);
  const [backfilling, setBackfilling] = useState(false);

  const openAdd = () => {
    setEditing(undefined);
    form.resetFields();
    form.setFieldsValue({ isDefault: false, isActive: true });
    setModalOpen(true);
  };

  const openEdit = (row: LabelSupplierRecord) => {
    setEditing(row);
    form.resetFields();
    form.setFieldsValue({
      supplierName: row.supplierName,
      shortName: row.shortName,
      address: row.address,
      zipCode: row.zipCode,
      phone: row.phone,
      emergencyPhone: row.emergencyPhone,
      isDefault: row.isDefault === 1,
      isActive: row.isActive !== 0,
      remark: row.remark,
    });
    setModalOpen(true);
  };

  const submit = async () => {
    const values = await form.validateFields();
    setSaving(true);
    try {
      const payload: LabelSupplierRecord = {
        ...values,
        isDefault: values.isDefault ? 1 : 0,
        isActive: values.isActive ? 1 : 0,
      };
      const res = editing?.id
        ? await updateLabelSupplier({ ...payload, id: editing.id })
        : await addLabelSupplier(payload);
      if (res.code === 200) {
        message.success(editing?.id ? '已保存' : '已新增');
        setModalOpen(false);
        actionRef.current?.reload();
      } else {
        message.error(res.msg || '保存失败');
      }
    } finally {
      setSaving(false);
    }
  };

  const remove = (row: LabelSupplierRecord) => {
    Modal.confirm({
      title: '确认删除该企业档案？',
      content: '删除档案不会影响已回填到化学品上的企业信息。',
      onOk: async () => {
        const res = await removeLabelSupplier(row.id!);
        if (res.code === 200) {
          message.success('已删除');
          actionRef.current?.reload();
        } else {
          message.error(res.msg || '删除失败');
        }
      },
    });
  };

  const runBackfill = () => {
    Modal.confirm({
      title: '批量回填企业信息到化学品？',
      content:
        '按档案的单位名称（精确匹配 → 简称包含匹配 → 默认档案兜底）回填到 msds_main，' +
        '只填「无资料 / 未登记」这类占位值，已有真实值一律不覆盖。',
      onOk: async () => {
        setBackfilling(true);
        try {
          const res = await backfillLabelSuppliers();
          if (res.code === 200) {
            const d = res.data || {};
            message.success(
              `回填完成：共 ${d.total || 0} 条，命中档案 ${d.matched || 0} 条，更新 ${d.updated || 0} 条，` +
                `未匹配 ${d.unmatched || 0} 条，共补 ${d.fieldsFilled || 0} 个字段`,
            );
          } else {
            message.error(res.msg || '回填失败');
          }
        } finally {
          setBackfilling(false);
        }
      },
    });
  };

  const columns = [
    { title: '单位名称', dataIndex: 'supplierName', width: 240 },
    { title: '简称', dataIndex: 'shortName', width: 130, render: (v: string) => v || '-' },
    { title: '地址', dataIndex: 'address', width: 220, render: (v: string) => v || '-' },
    { title: '邮编', dataIndex: 'zipCode', width: 90, render: (v: string) => v || '-' },
    { title: '联系电话', dataIndex: 'phone', width: 130, render: (v: string) => v || '-' },
    {
      title: '应急咨询电话',
      dataIndex: 'emergencyPhone',
      width: 140,
      render: (v: string) => v || <Tag color="red">未登记</Tag>,
    },
    {
      title: '关联化学品',
      dataIndex: 'msdsCount',
      width: 100,
      render: (v: number) => (v === undefined || v === null ? '-' : v),
    },
    {
      title: '默认档案',
      dataIndex: 'isDefault',
      width: 100,
      render: (v: number) => (v === 1 ? <Tag color="blue">默认</Tag> : '-'),
    },
    {
      title: '状态',
      dataIndex: 'isActive',
      width: 90,
      render: (v: number) => (v === 0 ? <Tag color="red">停用</Tag> : <Tag color="green">启用</Tag>),
    },
    {
      title: '操作',
      valueType: 'option',
      width: 150,
      render: (_: unknown, row: LabelSupplierRecord) => (
        <Space size={4}>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => openEdit(row)}>
            编辑
          </Button>
          <Button type="link" size="small" danger icon={<DeleteOutlined />} onClick={() => remove(row)}>
            删除
          </Button>
        </Space>
      ),
    },
  ];

  return (
    <PageContainer
      title="企业档案"
      subTitle="GB 15258-2009 4.2.8 生产企业名称/地址/邮编/电话、4.2.9 应急咨询电话"
    >
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 12 }}
        message="本模块只登记真实的企业信息，不在标签上编造任何未登记内容"
        description={
          <Paragraph type="secondary" style={{ marginBottom: 0 }}>
            <Text>
              匹配顺序：单位名称精确匹配 → 单位简称包含匹配 → 默认档案兜底。
              回填只补「无资料 / 未登记」等占位值，已有真实值不会被覆盖。
              应急咨询电话若留空，标签会退回后台配置的「国家化学事故应急咨询电话」。
            </Text>
          </Paragraph>
        }
      />

      <ProTable<LabelSupplierRecord>
        actionRef={actionRef}
        rowKey="id"
        columns={columns}
        size="small"
        search={{ labelWidth: 80 }}
        options={{ reload: true, setting: true }}
        toolBarRender={() => [
          <Button key="add" type="primary" icon={<PlusOutlined />} onClick={openAdd}>
            新增档案
          </Button>,
          <Button key="backfill" icon={<SyncOutlined />} loading={backfilling} onClick={runBackfill}>
            批量回填到化学品
          </Button>,
        ]}
        request={async (params) => {
          const res = await getLabelSuppliers({ supplierName: params.supplierName || undefined });
          return { data: res.rows || [], total: res.total || 0, success: res.code === 200 };
        }}
        pagination={{ defaultPageSize: 20, showSizeChanger: true }}
      />

      <Modal
        title={editing?.id ? '编辑企业档案' : '新增企业档案'}
        open={modalOpen}
        onOk={submit}
        onCancel={() => setModalOpen(false)}
        confirmLoading={saving}
        destroyOnClose
        width={640}
      >
        <Form form={form} labelCol={{ span: 5 }} wrapperCol={{ span: 19 }}>
          <Form.Item
            name="supplierName"
            label="单位名称"
            rules={[{ required: true, message: '请输入单位名称' }]}
            extra="与化学品档案中的「生产企业名称」对应，回填时按此匹配"
          >
            <Input placeholder="如：某某市高纯化工有限公司" />
          </Form.Item>
          <Form.Item name="shortName" label="简称" extra="用于名称包含匹配，如「高纯化工」">
            <Input placeholder="如：高纯化工" />
          </Form.Item>
          <Form.Item name="address" label="地址" extra="GB 15258-2009 4.2.8">
            <Input placeholder="如：某某市某某区某某路 1 号" />
          </Form.Item>
          <Form.Item name="zipCode" label="邮编" extra="GB 15258-2009 4.2.8">
            <Input placeholder="如：250100" />
          </Form.Item>
          <Form.Item name="phone" label="联系电话" extra="GB 15258-2009 4.2.8">
            <Input placeholder="如：0531-88888888" />
          </Form.Item>
          <Form.Item name="emergencyPhone" label="应急咨询电话" extra="GB 15258-2009 4.2.9（生产企业 24h 应急电话）">
            <Input placeholder="如：0531-88888888" />
          </Form.Item>
          <Form.Item name="isDefault" label="默认档案" valuePropName="checked" extra="未被任何档案匹配时作为兜底">
            <Switch />
          </Form.Item>
          <Form.Item name="isActive" label="启用" valuePropName="checked">
            <Switch />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={2} placeholder="选填" />
          </Form.Item>
        </Form>
      </Modal>
    </PageContainer>
  );
};

export default LabelSupplierList;
