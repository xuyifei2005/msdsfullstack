import React, { useRef, useState } from 'react';
import type { ProColumns, ActionType } from '@ant-design/pro-components';
import { ProTable } from '@ant-design/pro-components';
import {
  message,
  Tag,
  Popconfirm,
  Button,
  Modal,
  Form,
  Input,
  InputNumber,
  Select,
  Space,
  Tabs,
  Descriptions,
} from 'antd';
import { ReloadOutlined, RollbackOutlined, CloseCircleOutlined } from '@ant-design/icons';
import {
  listPayOrders,
  listPayRefunds,
  refundPayOrder,
  closePayOrder,
  reconcilePay,
  ORDER_STATUS_OPTIONS,
  CHANNEL_OPTIONS,
  REFUND_STATUS_OPTIONS,
  type MsdsPaymentOrderItem,
  type MsdsPaymentRefundItem,
} from '@/services/msds/payment';

const orderStatusTag = (status?: string) => {
  if (status === 'SUCCESS') return <Tag color="green">支付成功</Tag>;
  if (status === 'PENDING') return <Tag color="blue">待支付</Tag>;
  if (status === 'PROCESSING') return <Tag color="processing">处理中</Tag>;
  if (status === 'REFUNDED') return <Tag color="orange">已退款</Tag>;
  if (status === 'CLOSED') return <Tag color="default">已关闭</Tag>;
  if (status === 'FAILED') return <Tag color="red">失败</Tag>;
  return <Tag color="default">{status || '-'}</Tag>;
};

const refundStatusTag = (status?: string) => {
  if (status === 'SUCCESS') return <Tag color="green">退款成功</Tag>;
  if (status === 'PENDING') return <Tag color="processing">处理中</Tag>;
  if (status === 'FAILED') return <Tag color="red">退款失败</Tag>;
  return <Tag color="default">{status || '-'}</Tag>;
};

/**
 * 支付订单与退款管理
 *
 * <p>订单来自移动端自助购买；退款成功后后端自动回收会员时长并写 CANCEL 流水。
 * 「对账」用于向微信查单/查退款，把本地状态与微信侧对齐。</p>
 */
const PaymentList: React.FC = () => {
  const orderRef = useRef<ActionType>();
  const refundRef = useRef<ActionType>();
  const [refundForm] = Form.useForm();
  const [refundOpen, setRefundOpen] = useState(false);
  const [refunding, setRefunding] = useState<MsdsPaymentOrderItem | null>(null);
  const [detail, setDetail] = useState<MsdsPaymentOrderItem | null>(null);

  const openRefund = (record: MsdsPaymentOrderItem) => {
    setRefunding(record);
    refundForm.resetFields();
    refundForm.setFieldsValue({
      amount: record.amount,
      reason: '用户申请退款',
    });
    setRefundOpen(true);
  };

  const submitRefund = async () => {
    const values = await refundForm.validateFields();
    if (!refunding?.orderId) return;
    const hide = message.loading('正在提交退款');
    try {
      await refundPayOrder({
        orderId: refunding.orderId,
        amount: values.amount,
        reason: values.reason,
      });
      hide();
      message.success('退款已提交');
      setRefundOpen(false);
      orderRef.current?.reload();
      refundRef.current?.reload();
    } catch (error) {
      hide();
      message.error((error as any)?.errorMessage || '退款失败');
    }
  };

  const closeOrder = async (record: MsdsPaymentOrderItem) => {
    const hide = message.loading('正在关闭订单');
    try {
      await closePayOrder(record.orderId as number);
      hide();
      message.success('订单已关闭');
      orderRef.current?.reload();
    } catch (error) {
      hide();
      message.error((error as any)?.errorMessage || '关闭失败');
    }
  };

  const doReconcile = async () => {
    const hide = message.loading('正在对账');
    try {
      const res: any = await reconcilePay();
      hide();
      const data = res?.data || {};
      message.success(`对账完成：修正订单 ${data.orderFixed || 0} 笔，退款 ${data.refundFixed || 0} 笔`);
      orderRef.current?.reload();
      refundRef.current?.reload();
    } catch (error) {
      hide();
      message.error((error as any)?.errorMessage || '对账失败');
    }
  };

  const orderColumns: ProColumns<MsdsPaymentOrderItem>[] = [
    { title: '商户订单号', dataIndex: 'outTradeNo', width: 220, copyable: true },
    { title: '用户', dataIndex: 'userName', width: 120 },
    { title: '套餐', dataIndex: 'planName', width: 150 },
    {
      title: '金额（元）',
      dataIndex: 'amount',
      width: 100,
      render: (_, record) =>
        record.amount === undefined || record.amount === null ? '-' : Number(record.amount).toFixed(2),
    },
    {
      title: '渠道',
      dataIndex: 'channel',
      width: 110,
      valueType: 'select',
      valueEnum: Object.fromEntries(
        CHANNEL_OPTIONS.map((item) => [item.value, { text: item.label }]),
      ),
      render: (_, record) => (
        <Tag>{CHANNEL_OPTIONS.find((i) => i.value === record.channel)?.label || record.channel || '-'}</Tag>
      ),
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 110,
      valueType: 'select',
      valueEnum: Object.fromEntries(
        ORDER_STATUS_OPTIONS.map((item) => [item.value, { text: item.label }]),
      ),
      render: (_, record) => orderStatusTag(record.status),
    },
    { title: '微信订单号', dataIndex: 'transactionId', width: 200, copyable: true, hideInSearch: true },
    { title: '支付时间', dataIndex: 'paidTime', width: 170, hideInSearch: true },
    { title: '下单时间', dataIndex: 'createTime', width: 170, hideInSearch: true },
    {
      title: '操作',
      dataIndex: 'option',
      width: 180,
      fixed: 'right',
      render: (_, record) => (
        <Space size={4}>
          <Button type="link" size="small" onClick={() => setDetail(record)}>
            详情
          </Button>
          {record.status === 'SUCCESS' && (
            <Button type="link" size="small" icon={<RollbackOutlined />} onClick={() => openRefund(record)}>
              退款
            </Button>
          )}
          {(record.status === 'PENDING' || record.status === 'PROCESSING') && (
            <Popconfirm title="确认关闭该订单？" onConfirm={() => closeOrder(record)}>
              <Button type="link" size="small" danger icon={<CloseCircleOutlined />}>
                关闭
              </Button>
            </Popconfirm>
          )}
        </Space>
      ),
    },
  ];

  const refundColumns: ProColumns<MsdsPaymentRefundItem>[] = [
    { title: '退款单号', dataIndex: 'refundNo', width: 200, copyable: true },
    { title: '原订单号', dataIndex: 'outTradeNo', width: 200, copyable: true },
    { title: '用户', dataIndex: 'userName', width: 120 },
    {
      title: '退款金额（元）',
      dataIndex: 'refundAmount',
      width: 120,
      render: (_, record) =>
        record.refundAmount === undefined || record.refundAmount === null
          ? '-'
          : Number(record.refundAmount).toFixed(2),
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 110,
      valueType: 'select',
      valueEnum: Object.fromEntries(
        REFUND_STATUS_OPTIONS.map((item) => [item.value, { text: item.label }]),
      ),
      render: (_, record) => refundStatusTag(record.status),
    },
    { title: '退款原因', dataIndex: 'refundReason', width: 180, hideInSearch: true, ellipsis: true },
    { title: '操作人', dataIndex: 'operator', width: 110, hideInSearch: true },
    { title: '退款时间', dataIndex: 'refundTime', width: 170, hideInSearch: true },
  ];

  return (
    <div className="ant-pro-card-list">
      <Tabs
        defaultActiveKey="order"
        items={[
          {
            key: 'order',
            label: '支付订单',
            children: (
              <ProTable
                headerTitle="会员支付订单"
                actionRef={orderRef}
                rowKey="orderId"
                columns={orderColumns}
                search={{ labelWidth: 'auto', defaultCollapsed: false }}
                pagination={{ defaultPageSize: 10, showSizeChanger: true }}
                toolBarRender={() => [
                  <Button key="reconcile" icon={<ReloadOutlined />} onClick={doReconcile}>
                    对账
                  </Button>,
                ]}
                request={async (params) => {
                  const res: any = await listPayOrders({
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
            ),
          },
          {
            key: 'refund',
            label: '退款记录',
            children: (
              <ProTable
                headerTitle="会员退款记录"
                actionRef={refundRef}
                rowKey="refundId"
                columns={refundColumns}
                search={{ labelWidth: 'auto', defaultCollapsed: false }}
                pagination={{ defaultPageSize: 10, showSizeChanger: true }}
                toolBarRender={() => [
                  <Button key="reconcile" icon={<ReloadOutlined />} onClick={doReconcile}>
                    对账
                  </Button>,
                ]}
                request={async (params) => {
                  const res: any = await listPayRefunds({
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
            ),
          },
        ]}
      />

      <Modal
        title="发起退款"
        open={refundOpen}
        onOk={submitRefund}
        onCancel={() => setRefundOpen(false)}
        destroyOnClose
        width={560}
      >
        <Form form={refundForm} labelCol={{ span: 6 }} wrapperCol={{ span: 16 }}>
          <Form.Item label="订单号">
            <Input value={refunding?.outTradeNo || ''} disabled />
          </Form.Item>
          <Form.Item
            name="amount"
            label="退款金额（元）"
            rules={[{ required: true, message: '请输入退款金额' }]}
            extra="留空表示全额退款；退款成功后自动回收对应会员时长"
          >
            <InputNumber min={0.01} precision={2} step={1} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="reason" label="退款原因" rules={[{ required: true, message: '请输入退款原因' }]}>
            <Input.TextArea rows={3} placeholder="用户申请退款" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="订单详情"
        open={!!detail}
        onCancel={() => setDetail(null)}
        footer={null}
        width={720}
      >
        <Descriptions column={2} size="small" bordered>
          <Descriptions.Item label="商户订单号">{detail?.outTradeNo || '-'}</Descriptions.Item>
          <Descriptions.Item label="微信订单号">{detail?.transactionId || '-'}</Descriptions.Item>
          <Descriptions.Item label="用户">{detail?.userName || '-'}</Descriptions.Item>
          <Descriptions.Item label="套餐">{detail?.planName || '-'}</Descriptions.Item>
          <Descriptions.Item label="金额">
            {detail?.amount === undefined || detail?.amount === null
              ? '-'
              : Number(detail.amount).toFixed(2)}
          </Descriptions.Item>
          <Descriptions.Item label="订阅天数">{detail?.days ?? '-'}</Descriptions.Item>
          <Descriptions.Item label="渠道">
            {CHANNEL_OPTIONS.find((i) => i.value === detail?.channel)?.label || detail?.channel || '-'}
          </Descriptions.Item>
          <Descriptions.Item label="状态">{orderStatusTag(detail?.status)}</Descriptions.Item>
          <Descriptions.Item label="下单时间">{detail?.createTime || '-'}</Descriptions.Item>
          <Descriptions.Item label="支付时间">{detail?.paidTime || '-'}</Descriptions.Item>
          <Descriptions.Item label="订单备注" span={2}>
            {detail?.remark || '-'}
          </Descriptions.Item>
        </Descriptions>
      </Modal>
    </div>
  );
};

export default PaymentList;
