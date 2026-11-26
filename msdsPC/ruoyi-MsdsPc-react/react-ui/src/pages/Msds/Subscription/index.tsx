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
  DatePicker,
  Drawer,
  Table,
  Space,
} from 'antd';
import {
  PlusOutlined,
  EditOutlined,
  DeleteOutlined,
  HistoryOutlined,
  ReloadOutlined,
} from '@ant-design/icons';
import dayjs from 'dayjs';
import { getUserList } from '@/services/system/user';
import {
  listSubscriptions,
  addSubscription,
  updateSubscription,
  removeSubscriptions,
  renewSubscription,
  listSubscriptionRecords,
  PLAN_OPTIONS,
  STATUS_OPTIONS,
  ACTION_OPTIONS,
  type MsdsSubscriptionItem,
  type MsdsSubscriptionRecord,
} from '@/services/msds/subscription';

const { RangePicker } = DatePicker;

const DATE_FORMAT = 'YYYY-MM-DD HH:mm:ss';

const statusTag = (status?: string) => {
  if (status === 'ACTIVE') return <Tag color="green">有效</Tag>;
  if (status === 'EXPIRED') return <Tag color="orange">已过期</Tag>;
  if (status === 'CANCELLED') return <Tag color="default">已取消</Tag>;
  return <Tag color="default">{status || '-'}</Tag>;
};

const actionLabel = (actionType?: string) =>
  ACTION_OPTIONS.find((item) => item.value === actionType)?.label || actionType || '-';

/**
 * 会员管理
 *
 * <p>维护 msds_user_subscription：开通会员、续费、调整配额。
 * 移动端「会员中心」与检索配额都读取这里的真实数据。</p>
 */
const SubscriptionList: React.FC = () => {
  const actionRef = useRef<ActionType>();
  const [form] = Form.useForm();
  const [renewForm] = Form.useForm();

  const [editorOpen, setEditorOpen] = useState(false);
  const [editing, setEditing] = useState<MsdsSubscriptionItem | null>(null);

  const [renewOpen, setRenewOpen] = useState(false);
  const [renewing, setRenewing] = useState<MsdsSubscriptionItem | null>(null);

  const [recordOpen, setRecordOpen] = useState(false);
  const [recordUser, setRecordUser] = useState<MsdsSubscriptionItem | null>(null);
  const [records, setRecords] = useState<MsdsSubscriptionRecord[]>([]);

  const [userOptions, setUserOptions] = useState<{ label: string; value: number }[]>([]);

  /** 远程搜索用户 */
  const searchUsers = async (keyword: string) => {
    try {
      const res: any = await getUserList({ userName: keyword, pageNum: 1, pageSize: 20 });
      const rows = res?.rows || [];
      setUserOptions(
        rows.map((item: any) => ({
          label: `${item.userName}${item.nickName ? '（' + item.nickName + '）' : ''}`,
          value: item.userId,
        })),
      );
    } catch (error) {
      setUserOptions([]);
    }
  };

  const openCreate = () => {
    setEditing(null);
    form.resetFields();
    form.setFieldsValue({
      planCode: 'PRO',
      planName: '标准版',
      status: 'ACTIVE',
      quotaLimit: 0,
      range: [dayjs(), dayjs().add(1, 'year')],
    });
    searchUsers('');
    setEditorOpen(true);
  };

  const openEdit = (record: MsdsSubscriptionItem) => {
    setEditing(record);
    form.resetFields();
    form.setFieldsValue({
      userId: record.userId,
      userName: record.userName,
      planCode: record.planCode,
      planName: record.planName,
      status: record.status,
      quotaLimit: record.quotaLimit ?? 0,
      remark: record.remark,
      range: record.expireTime
        ? [dayjs(record.startTime || record.expireTime), dayjs(record.expireTime)]
        : undefined,
    });
    setEditorOpen(true);
  };

  const submitEditor = async () => {
    const values = await form.validateFields();
    const range = values.range || [];
    const payload: MsdsSubscriptionItem = {
      userId: values.userId,
      userName: values.userName,
      planCode: values.planCode,
      planName: values.planName,
      status: values.status,
      startTime: range[0] ? range[0].format(DATE_FORMAT) : undefined,
      expireTime: range[1] ? range[1].format(DATE_FORMAT) : undefined,
      quotaLimit: values.quotaLimit ?? 0,
      remark: values.remark,
    };
    const hide = message.loading('正在保存');
    try {
      if (editing?.subscriptionId) {
        await updateSubscription({ ...payload, subscriptionId: editing.subscriptionId });
      } else {
        await addSubscription(payload);
      }
      hide();
      message.success(editing ? '保存成功' : '开通成功');
      setEditorOpen(false);
      actionRef.current?.reload();
    } catch (error) {
      hide();
      message.error('保存失败，请重试');
    }
  };

  const openRenew = (record: MsdsSubscriptionItem) => {
    setRenewing(record);
    renewForm.resetFields();
    renewForm.setFieldsValue({
      days: 365,
      planCode: record.planCode,
      planName: record.planName,
      amount: 0,
    });
    setRenewOpen(true);
  };

  const submitRenew = async () => {
    if (!renewing?.subscriptionId) return;
    const values = await renewForm.validateFields();
    const hide = message.loading('正在续费');
    try {
      await renewSubscription({
        subscriptionId: renewing.subscriptionId,
        days: values.days ?? 365,
        planCode: values.planCode,
        planName: values.planName,
        amount: values.amount ?? 0,
        remark: values.remark,
      });
      hide();
      message.success('续费成功');
      setRenewOpen(false);
      actionRef.current?.reload();
    } catch (error) {
      hide();
      message.error('续费失败，请重试');
    }
  };

  const openRecords = async (record: MsdsSubscriptionItem) => {
    setRecordUser(record);
    setRecordOpen(true);
    setRecords([]);
    try {
      const res: any = await listSubscriptionRecords(record.userId);
      setRecords(res?.data || []);
    } catch (error) {
      setRecords([]);
    }
  };

  const columns: ProColumns<MsdsSubscriptionItem>[] = [
    {
      title: '用户名',
      dataIndex: 'userName',
      width: 150,
      render: (_, record) => (
        <a onClick={() => openRecords(record)}>{record.userName || '-'}</a>
      ),
    },
    {
      title: '用户ID',
      dataIndex: 'userId',
      width: 90,
      hideInSearch: true,
    },
    {
      title: '套餐',
      dataIndex: 'planName',
      width: 120,
      valueType: 'select',
      valueEnum: Object.fromEntries(PLAN_OPTIONS.map((item) => [item.value, { text: item.label }])),
      render: (_, record) => record.planName || record.planCode || '-',
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      valueType: 'select',
      valueEnum: Object.fromEntries(STATUS_OPTIONS.map((item) => [item.value, { text: item.label }])),
      render: (_, record) => statusTag(record.status),
    },
    {
      title: '生效时间',
      dataIndex: 'startTime',
      width: 165,
      hideInSearch: true,
    },
    {
      title: '到期时间',
      dataIndex: 'expireTime',
      width: 165,
      hideInSearch: true,
      render: (_, record) => record.expireTime || '长期有效',
    },
    {
      title: '剩余天数',
      dataIndex: 'remainDays',
      width: 100,
      hideInSearch: true,
      render: (_, record) =>
        record.expireTime ? (record.remainDays ?? 0) : '不限',
    },
    {
      title: '单次可见条数',
      dataIndex: 'quotaLimit',
      width: 120,
      hideInSearch: true,
      render: (_, record) => (record.quotaLimit && record.quotaLimit > 0 ? `${record.quotaLimit} 条` : '不限'),
    },
    {
      title: '续费次数',
      dataIndex: 'renewCount',
      width: 90,
      hideInSearch: true,
    },
    {
      title: '备注',
      dataIndex: 'remark',
      hideInSearch: true,
    },
    {
      title: '操作',
      valueType: 'option',
      width: 170,
      render: (_, record) => [
        <EditOutlined
          key="edit"
          style={{ marginRight: 8 }}
          onClick={() => openEdit(record)}
        />,
        <ReloadOutlined
          key="renew"
          style={{ marginRight: 8 }}
          onClick={() => openRenew(record)}
        />,
        <HistoryOutlined
          key="records"
          style={{ marginRight: 8 }}
          onClick={() => openRecords(record)}
        />,
        <Popconfirm
          key="delete"
          title="确认删除该订阅记录？"
          onConfirm={async () => {
            await removeSubscriptions(record.subscriptionId as number);
            message.success('删除成功');
            actionRef.current?.reload();
          }}
        >
          <DeleteOutlined />
        </Popconfirm>,
      ],
    },
  ];

  const recordColumns = [
    { title: '时间', dataIndex: 'createTime', width: 170 },
    { title: '动作', dataIndex: 'actionType', width: 90, render: (_, r: MsdsSubscriptionRecord) => actionLabel(r.actionType) },
    { title: '套餐', dataIndex: 'planName', width: 120, render: (_, r: MsdsSubscriptionRecord) => r.planName || r.planCode || '-' },
    { title: '时长(天)', dataIndex: 'days', width: 90 },
    { title: '金额', dataIndex: 'amount', width: 90 },
    { title: '操作人', dataIndex: 'operator', width: 110 },
    { title: '备注', dataIndex: 'remark' },
  ];

  return (
    <div style={{ padding: 16 }}>
      <ProTable
        actionRef={actionRef}
        rowKey="subscriptionId"
        columns={columns}
        toolBarRender={() => [
          <Button
            key="add"
            type="primary"
            icon={<PlusOutlined />}
            onClick={openCreate}
          >
            开通会员
          </Button>,
        ]}
        request={async (params) => {
          const res: any = await listSubscriptions({
            pageNum: params.current || 1,
            pageSize: params.pageSize || 10,
            userName: params.userName,
            status: params.status,
            planCode: params.planCode,
          });
          return {
            data: res?.rows || [],
            success: true,
            total: res?.total || 0,
          };
        }}
      />

      {/* 开通 / 编辑 */}
      <Modal
        title={editing ? '修改会员订阅' : '开通会员'}
        open={editorOpen}
        onCancel={() => setEditorOpen(false)}
        onOk={submitEditor}
        destroyOnClose
        width={560}
      >
        <Form form={form} layout="vertical" preserve={false}>
          {!editing && (
            <Form.Item
              name="userId"
              label="选择用户"
              rules={[{ required: true, message: '请选择用户' }]}
            >
              <Select
                showSearch
                filterOption={false}
                placeholder="输入用户名搜索"
                onSearch={searchUsers}
                onFocus={() => searchUsers('')}
                options={userOptions}
              />
            </Form.Item>
          )}
          {editing && (
            <Form.Item label="用户">
              <Input value={`${editing.userName || ''}（ID: ${editing.userId}）`} disabled />
            </Form.Item>
          )}
          <Form.Item name="planCode" label="套餐代码" rules={[{ required: true, message: '请选择套餐' }]}>
            <Select
              options={PLAN_OPTIONS}
              onChange={(value) => {
                const found = PLAN_OPTIONS.find((item) => item.value === value);
                form.setFieldValue('planName', found?.label);
              }}
            />
          </Form.Item>
          <Form.Item name="planName" label="套餐名称">
            <Input placeholder="如：标准版" />
          </Form.Item>
          <Form.Item name="status" label="状态" rules={[{ required: true, message: '请选择状态' }]}>
            <Select options={STATUS_OPTIONS} />
          </Form.Item>
          <Form.Item name="range" label="生效时间 - 到期时间">
            <RangePicker showTime format={DATE_FORMAT} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item
            name="quotaLimit"
            label="单次检索可见条数"
            extra="填 0 表示不限；免费用户默认按系统参数 msds.member.free.quota 限制"
          >
            <InputNumber min={0} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={2} placeholder="如：实验室年度订阅" />
          </Form.Item>
        </Form>
      </Modal>

      {/* 续费 */}
      <Modal
        title={`续费：${renewing?.userName || ''}`}
        open={renewOpen}
        onCancel={() => setRenewOpen(false)}
        onOk={submitRenew}
        destroyOnClose
        width={480}
      >
        <Form form={renewForm} layout="vertical" preserve={false}>
          <Form.Item name="days" label="续费天数" rules={[{ required: true, message: '请输入续费天数' }]}>
            <InputNumber min={1} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="planCode" label="套餐代码">
            <Select
              options={PLAN_OPTIONS}
              onChange={(value) => {
                const found = PLAN_OPTIONS.find((item) => item.value === value);
                renewForm.setFieldValue('planName', found?.label);
              }}
            />
          </Form.Item>
          <Form.Item name="planName" label="套餐名称">
            <Input placeholder="如：标准版" />
          </Form.Item>
          <Form.Item name="amount" label="金额(元)">
            <InputNumber min={0} precision={2} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>

      {/* 续费流水 */}
      <Drawer
        title={`续费流水：${recordUser?.userName || ''}`}
        open={recordOpen}
        onClose={() => setRecordOpen(false)}
        width={820}
      >
        <Table
          rowKey="recordId"
          size="small"
          columns={recordColumns}
          dataSource={records}
          pagination={false}
          scroll={{ x: 860 }}
          locale={{ emptyText: '暂无流水记录' }}
        />
      </Drawer>
    </div>
  );
};

export default SubscriptionList;
