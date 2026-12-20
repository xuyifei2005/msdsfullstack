import React, { useRef, useState } from 'react';
import { Button, Card, Form, Input, InputNumber, Modal, Select, Space, Tag, Popconfirm, message } from 'antd';
import { PageContainer, ProTable } from '@ant-design/pro-components';
import {
  listCompatRules, addCompatRule, editCompatRule, removeCompatRule,
} from '@/services/msds/compatibility';

const { Option } = Select;

/** 配存规则库维护 */
export default function CompatibilityRule() {
  const actionRef = useRef<any>();
  const [form] = Form.useForm();
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<any>(null);

  const openAdd = () => {
    setEditing(null);
    form.resetFields();
    form.setFieldsValue({ ruleType: 'MATRIX', level: 'TABOO', storageMode: 'CUT_OFF', enabled: 1, sort: 50 });
    setOpen(true);
  };
  const openEdit = (r: any) => {
    setEditing(r);
    form.setFieldsValue(r);
    setOpen(true);
  };
  const submit = async () => {
    const values = await form.validateFields();
    try {
      if (editing) {
        await editCompatRule({ ...values, id: editing.id });
        message.success('已修改');
      } else {
        await addCompatRule(values);
        message.success('已新增');
      }
      setOpen(false);
      actionRef.current?.reload();
    } catch (e: any) {
      message.error(e?.msg || '保存失败');
    }
  };
  const remove = async (id: number) => {
    await removeCompatRule(String(id));
    message.success('已删除');
    actionRef.current?.reload();
  };

  const levelColor: Record<string, string> = {
    TABOO: 'red', SEPARATE: 'orange', CUT_OFF: 'gold', SEGREGATED: 'green',
  };

  const columns = [
    { title: '规则编码', dataIndex: 'ruleCode', width: 100 },
    {
      title: '类型', dataIndex: 'ruleType', width: 110,
      render: (v: string) => ({
        MATRIX: '配存表', SEPARATE: '强制分离', CONTROLLED: '管制类', GENERAL: '通则',
      } as any)[v] || v,
    },
    { title: '场景A', dataIndex: 'sceneA', width: 90 },
    { title: '场景B', dataIndex: 'sceneB', width: 90 },
    {
      title: '等级', dataIndex: 'level', width: 100,
      render: (v: string) => <Tag color={levelColor[v] || 'default'}>{v}</Tag>,
    },
    {
      title: '储存方式', dataIndex: 'storageMode', width: 100,
      render: (v: string) => v ? ({ ISOLATED: '隔离', CUT_OFF: '隔开', DETACHED: '分离' } as any)[v] || v : '-',
    },
    { title: '依据要点', dataIndex: 'basisText', ellipsis: true },
    { title: '来源', dataIndex: 'source', ellipsis: true, width: 200 },
    {
      title: '启用', dataIndex: 'enabled', width: 70,
      render: (v: number) => v === 1 ? <Tag color="green">是</Tag> : <Tag>否</Tag>,
    },
    {
      title: '操作', width: 110, valueType: 'option',
      render: (_: any, r: any) => (
        <Space>
          <a onClick={() => openEdit(r)}>编辑</a>
          <Popconfirm title="确认删除?" onConfirm={() => remove(r.id)}>
            <a style={{ color: '#cf1322' }}>删除</a>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <PageContainer title="配存规则库" subTitle="依据 GB 15603-2022 附录A 与实验室通行规则，可维护">
      <Card>
        <Button type="primary" onClick={openAdd} style={{ marginBottom: 16 }}>新增规则</Button>
        <ProTable
          rowKey="id"
          columns={columns as any}
          search={false}
          options={false}
          request={async (params) => {
            const res: any = await listCompatRules({ ...params });
            return { data: res.rows || [], total: res.total || 0, success: true };
          }}
          actionRef={actionRef}
          pagination={{ pageSize: 12 }}
          scroll={{ x: 1200 }}
        />
      </Card>

      <Modal title={editing ? '编辑规则' : '新增规则'} open={open} onOk={submit} onCancel={() => setOpen(false)} width={620}>
        <Form form={form} layout="vertical">
          <Form.Item name="ruleCode" label="规则编码" rules={[{ required: true }]}>
            <Input placeholder="如 MX-15" />
          </Form.Item>
          <Form.Item name="ruleType" label="类型" rules={[{ required: true }]}>
            <Select>
              <Option value="MATRIX">配存表</Option>
              <Option value="SEPARATE">强制分离</Option>
              <Option value="CONTROLLED">管制类</Option>
              <Option value="GENERAL">通则</Option>
            </Select>
          </Form.Item>
          <Form.Item name="sceneA" label="场景标签 A" rules={[{ required: true }]}>
            <Input placeholder="如 ACID / OXIDIZER / TOXIC，* 表示任意" />
          </Form.Item>
          <Form.Item name="sceneB" label="场景标签 B" rules={[{ required: true }]}>
            <Input placeholder="如 BASE / FLAMMABLE，* 表示任意" />
          </Form.Item>
          <Form.Item name="level" label="判定等级" rules={[{ required: true }]}>
            <Select>
              <Option value="TABOO">禁忌(TABOO)</Option>
              <Option value="SEPARATE">分离(SEPARATE)</Option>
              <Option value="CUT_OFF">隔开(CUT_OFF)</Option>
              <Option value="SEGREGATED">隔离(SEGREGATED)</Option>
            </Select>
          </Form.Item>
          <Form.Item name="storageMode" label="储存方式">
            <Select allowClear>
              <Option value="ISOLATED">隔离</Option>
              <Option value="CUT_OFF">隔开</Option>
              <Option value="DETACHED">分离</Option>
            </Select>
          </Form.Item>
          <Form.Item name="basisText" label="依据要点">
            <Input placeholder="法规原文要点，展示在判定结果中" />
          </Form.Item>
          <Form.Item name="source" label="来源">
            <Input placeholder="如 GB 15603-2022 附录A" />
          </Form.Item>
          <Form.Item name="enabled" label="启用">
            <Select>
              <Option value={1}>是</Option>
              <Option value={0}>否</Option>
            </Select>
          </Form.Item>
          <Form.Item name="sort" label="排序">
            <InputNumber style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>
    </PageContainer>
  );
}
