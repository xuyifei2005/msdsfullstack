import React, { useRef, useState } from 'react';
import type { ProColumns, ActionType } from '@ant-design/pro-components';
import { ProTable } from '@ant-design/pro-components';
import { message, Tag, Popconfirm, Button, Modal, Form, Input, InputNumber, Select, Space } from 'antd';
import { PlusOutlined, EditOutlined, DeleteOutlined } from '@ant-design/icons';
import {
  listPlans,
  addPlan,
  updatePlan,
  removePlans,
  PLAN_STATUS_OPTIONS,
  type MsdsPlanItem,
} from '@/services/msds/plan';

const statusTag = (status?: string) => {
  if (status === '0') return <Tag color="green">上架</Tag>;
  if (status === '1') return <Tag color="default">下架</Tag>;
  return <Tag color="default">{status || '-'}</Tag>;
};

/**
 * 套餐管理
 *
 * <p>维护 msds_subscription_plan：套餐名称、价格、订阅天数与检索额度。
 * 移动端自助购买时，后端按本表 price 计算订单金额，前端不传金额。</p>
 */
const PlanList: React.FC = () => {
  const actionRef = useRef<ActionType>();
  const [form] = Form.useForm();
  const [editorOpen, setEditorOpen] = useState(false);
  const [editing, setEditing] = useState<MsdsPlanItem | null>(null);

  const openCreate = () => {
    setEditing(null);
    form.resetFields();
    form.setFieldsValue({
      status: '0',
      days: 30,
      quotaLimit: 0,
      sortOrder: 0,
    });
    setEditorOpen(true);
  };

  const openEdit = (record: MsdsPlanItem) => {
    setEditing(record);
    form.resetFields();
    form.setFieldsValue({
      planCode: record.planCode,
      planName: record.planName,
      price: record.price,
      days: record.days,
      quotaLimit: record.quotaLimit ?? 0,
      status: record.status,
      sortOrder: record.sortOrder ?? 0,
      agreementUrl: record.agreementUrl,
      productId: record.productId,
      remark: record.remark,
    });
    setEditorOpen(true);
  };

  const submitEditor = async () => {
    const values = await form.validateFields();
    const payload: MsdsPlanItem = {
      planCode: values.planCode,
      planName: values.planName,
      price: values.price,
      days: values.days,
      quotaLimit: values.quotaLimit ?? 0,
      status: values.status,
      sortOrder: values.sortOrder ?? 0,
      agreementUrl: values.agreementUrl,
      productId: values.productId,
      remark: values.remark,
    };
    const hide = message.loading('正在保存');
    try {
      if (editing?.planId) {
        await updatePlan({ ...payload, planId: editing.planId });
      } else {
        await addPlan(payload);
      }
      hide();
      message.success(editing ? '保存成功' : '新增成功');
      setEditorOpen(false);
      actionRef.current?.reload();
    } catch (error) {
      hide();
      message.error((error as any)?.errorMessage || '保存失败');
    }
  };

  const remove = async (planId: number) => {
    const hide = message.loading('正在删除');
    try {
      await removePlans(planId);
      hide();
      message.success('删除成功');
      actionRef.current?.reload();
    } catch (error) {
      hide();
      message.error((error as any)?.errorMessage || '删除失败');
    }
  };

  const columns: ProColumns<MsdsPlanItem>[] = [
    { title: '套餐名称', dataIndex: 'planName', width: 160 },
    {
      title: '套餐代码',
      dataIndex: 'planCode',
      width: 140,
      copyable: true,
      render: (_, record) => <Tag>{record.planCode || '-'}</Tag>,
    },
    {
      title: '价格（元）',
      dataIndex: 'price',
      width: 110,
      render: (_, record) =>
        record.price === undefined || record.price === null ? '-' : Number(record.price).toFixed(2),
    },
    { title: '订阅天数', dataIndex: 'days', width: 100 },
    {
      title: '检索额度',
      dataIndex: 'quotaLimit',
      width: 110,
      render: (_, record) =>
        !record.quotaLimit ? '不限' : `单次 ${record.quotaLimit} 条`,
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      valueType: 'select',
      valueEnum: Object.fromEntries(
        PLAN_STATUS_OPTIONS.map((item) => [item.value, { text: item.label }]),
      ),
      render: (_, record) => statusTag(record.status),
    },
    { title: '排序', dataIndex: 'sortOrder', width: 80, hideInSearch: true },
    {
      title: '服务协议',
      dataIndex: 'agreementUrl',
      width: 200,
      hideInSearch: true,
      ellipsis: true,
      render: (_, record) =>
        record.agreementUrl ? (
          <a href={record.agreementUrl} target="_blank" rel="noreferrer">
            查看协议
          </a>
        ) : (
          '-'
        ),
    },
    {
      title: '虚拟支付道具 ID',
      dataIndex: 'productId',
      width: 190,
      hideInSearch: true,
      ellipsis: true,
      render: (_, record) =>
        record.productId ? (
          <Tag color="blue">{record.productId}</Tag>
        ) : (
          <Tag color="red">未绑定</Tag>
        ),
    },
    { title: '备注', dataIndex: 'remark', width: 180, hideInSearch: true, ellipsis: true },
    {
      title: '操作',
      dataIndex: 'option',
      width: 140,
      fixed: 'right',
      render: (_, record) => (
        <Space size={4}>
          <Button type="link" size="small" icon={<EditOutlined />} onClick={() => openEdit(record)}>
            修改
          </Button>
          <Popconfirm
            title="确认删除该套餐？"
            description="已产生订单的套餐不建议删除。"
            onConfirm={() => remove(record.planId as number)}
          >
            <Button type="link" size="small" danger icon={<DeleteOutlined />}>
              删除
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <div className="ant-pro-card-list">
      <ProTable
        headerTitle="会员套餐与价格"
        actionRef={actionRef}
        rowKey="planId"
        columns={columns}
        search={{ labelWidth: 'auto', defaultCollapsed: false }}
        pagination={{ defaultPageSize: 10, showSizeChanger: true }}
        toolBarRender={() => [
          <Button key="add" type="primary" icon={<PlusOutlined />} onClick={openCreate}>
            新增套餐
          </Button>,
        ]}
        request={async (params) => {
          const res: any = await listPlans({
            ...params,
            pageNum: params.current,
            pageSize: params.pageSize,
          });
          return {
            data: res?.rows || [],
            success: true,
            total: res?.total || 0,
          };
        }}
      />

      <Modal
        title={editing ? '修改套餐' : '新增套餐'}
        open={editorOpen}
        onOk={submitEditor}
        onCancel={() => setEditorOpen(false)}
        destroyOnClose
        width={620}
      >
        <Form form={form} labelCol={{ span: 6 }} wrapperCol={{ span: 16 }}>
          <Form.Item
            name="planCode"
            label="套餐代码"
            rules={[{ required: true, message: '请输入套餐代码' }]}
            extra="唯一标识，如 PRO_MONTH；创建后不建议修改"
          >
            <Input placeholder="PRO_MONTH" disabled={!!editing} />
          </Form.Item>
          <Form.Item
            name="planName"
            label="套餐名称"
            rules={[{ required: true, message: '请输入套餐名称' }]}
          >
            <Input placeholder="标准版 · 月卡" />
          </Form.Item>
          <Form.Item
            name="price"
            label="价格（元）"
            rules={[{ required: true, message: '请输入价格' }]}
            extra="下单时以本值为准计算订单金额"
          >
            <InputNumber min={0.01} precision={2} step={1} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item
            name="days"
            label="订阅天数"
            rules={[{ required: true, message: '请输入订阅天数' }]}
          >
            <InputNumber min={1} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="quotaLimit" label="检索额度" extra="0 表示不限量">
            <InputNumber min={0} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="status" label="状态" rules={[{ required: true }]}>
            <Select options={PLAN_STATUS_OPTIONS} />
          </Form.Item>
          <Form.Item name="sortOrder" label="排序">
            <InputNumber min={0} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="agreementUrl" label="服务协议链接" extra="合规要求：小程序内展示可点击的服务协议与退款政策">
            <Input placeholder="https://..." />
          </Form.Item>
          <Form.Item
            name="productId"
            label="虚拟支付道具 ID"
            extra="个人主体虚拟支付必填：在微信 MP 后台【虚拟支付 - 道具管理】创建并发布道具后回填道具 ID；道具价格（分）必须与本套餐价格一致"
          >
            <Input placeholder="如 prod_abc123" />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={2} placeholder="展示在移动端套餐卡片上的说明" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
};

export default PlanList;
