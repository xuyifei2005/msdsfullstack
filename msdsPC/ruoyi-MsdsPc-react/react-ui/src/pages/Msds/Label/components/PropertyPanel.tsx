import React from 'react';
import { Form, Input, Select, Switch, Alert, Tag, Divider, Typography, Space } from 'antd';
import { CheckCircleOutlined, WarningOutlined, InfoCircleOutlined, LockOutlined } from '@ant-design/icons';
import type { LabelDTO, LabelEditable, LabelTemplate } from '@/services/msds/label';

const { Text, Paragraph } = Typography;

interface Props {
  data: LabelDTO | null;
  editable: LabelEditable;
  onEditableChange: (next: LabelEditable) => void;
  templates: LabelTemplate[];
  templateId?: number;
  onTemplateChange: (id: number) => void;
}

const CONFIDENCE_LABEL: Record<string, { text: string; color: string }> = {
  high: { text: '高', color: 'green' },
  mid: { text: '中', color: 'orange' },
  low: { text: '低', color: 'red' },
};

/** 属性面板：模板选择 + 可编辑区 + 合规校验 */
const PropertyPanel: React.FC<Props> = ({
  data,
  editable,
  onEditableChange,
  templates,
  templateId,
  onTemplateChange,
}) => {
  const setField = (key: keyof LabelEditable, value: any) => {
    onEditableChange({ ...editable, [key]: value });
  };

  const compliance = data?.compliance;

  return (
    <div className="label-panel">
      <Divider orientation="left" plain>
        <Space>
          <LockOutlined />
          <span>法规锁定区</span>
        </Space>
      </Divider>
      <Paragraph type="secondary" style={{ fontSize: 12, marginBottom: 8 }}>
        化学品名称、象形图、警示词、危险性说明、防范措施、供应商与应急电话由法规与 MSDS 源数据确定，不可修改。
      </Paragraph>
      <Space size={[4, 4]} wrap>
        <Tag color="blue">规则版本 {data?.ruleVersion || '-'}</Tag>
        <Tag color={CONFIDENCE_LABEL[data?.confidence || 'low']?.color || 'default'}>
          置信度 {CONFIDENCE_LABEL[data?.confidence || 'low']?.text || '-'}
        </Tag>
        <Tag color={data?.confirmed ? 'green' : 'orange'}>
          {data?.confirmed ? '已人工确认' : '待人工确认'}
        </Tag>
        <Tag>{data?.elementSource === 'AUTO_RULE' ? '规则推导' : data?.elementSource || '-'}</Tag>
      </Space>

      <Divider orientation="left" plain>可编辑区</Divider>
      <Form layout="vertical" size="small">
        <Form.Item label="标签模板">
          <Select
            value={templateId}
            onChange={onTemplateChange}
            options={templates.map((t) => ({
              value: t.id,
              label: t.templateName + '（' + t.labelWidthMm + '×' + t.labelHeightMm + 'mm）',
            }))}
          />
        </Form.Item>
        <Form.Item label="批号">
          <Input
            value={editable.batchNo}
            placeholder="如 B20261126"
            onChange={(e) => setField('batchNo', e.target.value)}
          />
        </Form.Item>
        <Form.Item label="生产日期">
          <Input
            value={editable.productionDate}
            placeholder="格式 ××××年××月××日，如 2026年11月26日"
            onChange={(e) => setField('productionDate', e.target.value)}
          />
        </Form.Item>
        <Form.Item label="班次">
          <Input
            value={editable.shift}
            placeholder="××"
            onChange={(e) => setField('shift', e.target.value)}
          />
        </Form.Item>
        <Form.Item label="容器 / 库存编号">
          <Input
            value={editable.containerNo}
            onChange={(e) => setField('containerNo', e.target.value)}
          />
        </Form.Item>
        <Form.Item label="企业附加说明（独立分区，不混入法规正文）">
          <Input.TextArea
            rows={2}
            value={editable.extraNote}
            onChange={(e) => setField('extraNote', e.target.value)}
          />
        </Form.Item>
        <Form.Item label="显示 MSDS 二维码">
          <Switch
            checked={editable.showQrCode !== false}
            onChange={(v) => setField('showQrCode', v)}
          />
        </Form.Item>
      </Form>

      <Divider orientation="left" plain>合规校验</Divider>
      {!compliance ? (
        <Text type="secondary">选择化学品后开始校验</Text>
      ) : compliance.pass && compliance.warnings.length === 0 && (compliance.pending || []).length === 0 ? (
        <Alert
          type="success"
          showIcon
          icon={<CheckCircleOutlined />}
          message="法定要素齐备"
          description="GB 15258-2009 要求的内容要素均已登记，可直接打印。"
        />
      ) : (
        <Space direction="vertical" style={{ width: '100%' }} size={8}>
          {compliance.missing.map((item) => (
            <Alert
              key={item.element}
              type="error"
              showIcon
              message={item.element + '（' + item.clause + '）'}
              description={item.detail}
            />
          ))}
          {compliance.warnings.map((item) => (
            <Alert
              key={item.element}
              type="warning"
              showIcon
              icon={<WarningOutlined />}
              message={item.element + '（' + item.clause + '）'}
              description={item.detail}
            />
          ))}
          {/* 待补录项：企业档案等运维数据，不阻断打印，但需提示补录 */}
          {(compliance.pending || []).map((item) => (
            <Alert
              key={'pending-' + item.element}
              type="info"
              showIcon
              icon={<InfoCircleOutlined />}
              message={'待补录：' + item.element + '（' + item.clause + '）'}
              description={(item.detail || '') + '（不阻断打印输出）'}
            />
          ))}
        </Space>
      )}
    </div>
  );
};

export default PropertyPanel;
