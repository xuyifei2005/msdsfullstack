import React, { useEffect, useState } from 'react';
import { Input, List, Spin, Empty, Tag, Typography } from 'antd';
import { SearchOutlined } from '@ant-design/icons';
import { getLabelChemicals, type ChemicalOption } from '@/services/msds/label';

const { Text } = Typography;

interface Props {
  onSelect: (opt: ChemicalOption) => void;
  activeId?: number;
}

/** 化学品选择器：按名称 / CAS / 英文名检索后选择要打印标签的化学品 */
const ChemicalPicker: React.FC<Props> = ({ onSelect, activeId }) => {
  const [keyword, setKeyword] = useState('');
  const [options, setOptions] = useState<ChemicalOption[]>([]);
  const [loading, setLoading] = useState(false);

  const load = async (kw: string) => {
    setLoading(true);
    try {
      const res = await getLabelChemicals(kw || undefined, 40);
      setOptions(res?.rows || []);
    } catch (e) {
      setOptions([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load('');
  }, []);

  return (
    <div className="label-picker">
      <Input
        allowClear
        prefix={<SearchOutlined />}
        placeholder="名称 / CAS 号 / 英文名"
        value={keyword}
        onChange={(e) => setKeyword(e.target.value)}
        onPressEnter={() => load(keyword)}
      />
      <div className="label-picker-list">
        <Spin spinning={loading}>
          {options.length === 0 ? (
            <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="未找到匹配的化学品" />
          ) : (
            <List
              size="small"
              dataSource={options}
              renderItem={(item) => (
                <List.Item
                  className={'label-picker-item' + (item.id === activeId ? ' is-active' : '')}
                  onClick={() => onSelect(item)}
                >
                  <div className="label-picker-item-main">
                    <div className="label-picker-name">{item.productName}</div>
                    <div className="label-picker-meta">
                      {item.casNumber ? <Text type="secondary">CAS {item.casNumber}</Text> : null}
                    </div>
                  </div>
                  {item.hazardCategory ? (
                    <Tag className="label-picker-tag" color="volcano" title={item.hazardCategory}>
                      {item.hazardCategory}
                    </Tag>
                  ) : null}
                </List.Item>
              )}
            />
          )}
        </Spin>
      </div>
    </div>
  );
};

export default ChemicalPicker;
