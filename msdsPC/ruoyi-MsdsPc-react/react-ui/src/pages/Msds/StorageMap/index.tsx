import React, { useEffect, useState } from 'react';
import { Card, Row, Col, Select, Tag, Typography, Empty, Spin, Statistic, Alert, Button } from 'antd';
import { AppstoreOutlined, ReloadOutlined } from '@ant-design/icons';
import { PageContainer } from '@ant-design/pro-components';
import {
  getStorageTree, getStorageOverview, listRooms,
} from '@/services/msds/storage';

const { Text, Title } = Typography;
const { Option } = Select;

type TreeNode = { id: number; name: string; code: string; type: string; children?: TreeNode[]; [key: string]: any };

/** 柜类型 → 配色（语义色，与配伍禁忌一致） */
const CABINET_COLOR: Record<string, string> = {
  '酸类柜': '#e6f4ff', '碱类柜': '#f6ffed', '氧化剂柜': '#fff7e6',
  '易燃有机柜': '#fff1f0', '遇水反应品柜': '#f9f0ff', '剧毒品柜': '#ffece8',
  '腐蚀品柜': '#fff0f6', '爆炸品专库': '#fff1f0', '通风柜': '#e6fffb',
  '防爆柜': '#fffbe6', '一般试剂柜': '#fafafa',
};

const STATUS_COLOR: Record<number, string> = { 0: '#237804', 1: '#cf1322', 2: '#d9d9d9' };

/**
 * 库位图示：房间 → 柜 → 层 → 位 四级可视化（真实台账数据渲染）
 */
export default function StorageMap() {
  const [tree, setTree] = useState<TreeNode[]>([]);
  const [rooms, setRooms] = useState<any[]>([]);
  const [activeRoom, setActiveRoom] = useState<number | undefined>();
  const [loading, setLoading] = useState(false);
  const [selectedSlot, setSelectedSlot] = useState<any>(null);

  const load = async () => {
    setLoading(true);
    try {
      const [tr, rm] = await Promise.all([getStorageTree(), listRooms({ status: 1 })]);
      setTree(tr?.data || []);
      setRooms(rm?.data || []);
      if (!activeRoom && rm?.data?.length) setActiveRoom(rm.data[0].id);
    } finally { setLoading(false); }
  };
  useEffect(() => { load(); }, []);

  const room = tree.find((r) => r.id === activeRoom);

  return (
    <PageContainer title="库位图示" subTitle="按真实台账渲染房间-柜-层-位布局（无台账数据显示空态）"
      extra={<Button icon={<ReloadOutlined />} onClick={load}>刷新</Button>}>
      <Alert type="info" showIcon style={{ marginBottom: 12 }}
        message="图示说明"
        description="绿色=空位、红色=已占用、灰色=禁用；柜体底色按柜类型着色。点击库位色块查看存放物与危险类别。布局按台账层级自动排列，非物理尺寸图。" />

      <Row gutter={[12, 12]}>
        <Col span={4}>
          <Card size="small" title="选择房间">
            <Select allowClear placeholder="全部/选择房间" style={{ width: '100%' }} value={activeRoom} onChange={setActiveRoom}>
              {rooms.map((r) => <Option key={r.id} value={r.id}>{r.roomName}</Option>)}
            </Select>
          </Card>
          {selectedSlot && (
            <Card size="small" title="库位信息" style={{ marginTop: 12 }}>
              <Text strong>{selectedSlot.code}</Text>
              <br /><Text type="secondary">{selectedSlot.name}</Text>
              <br /><Tag color={STATUS_COLOR[selectedSlot.status] === '#237804' ? 'green' : 'red'}>
                {selectedSlot.status === 1 ? '占用' : selectedSlot.status === 2 ? '禁用' : '空位'}
              </Tag>
              {selectedSlot.productName && <div style={{ marginTop: 8 }}>
                <Text>存放物：{selectedSlot.productName}</Text>
                <br /><Text type="secondary" style={{ fontSize: 11 }}>{selectedSlot.hazardCategory}</Text>
              </div>}
            </Card>
          )}
        </Col>
        <Col span={20}>
          <Card size="small" loading={loading} title={room ? `${room.name} 库位布局` : '库位布局'}>
            {!room || !(room.children || []).length ? (
              <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="该房间暂无柜位台账，请先在库位台账中建立房间-柜-层-位" />
            ) : (
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 16 }}>
                {(room.children || []).map((cab: TreeNode) => {
                  const bg = CABINET_COLOR[cab.cabinetType] || '#fafafa';
                  return (
                    <div key={cab.id} style={{ border: '1px solid #d9d9d9', borderRadius: 6, padding: 10, minWidth: 260, background: bg }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 8 }}>
                        <Text strong><AppstoreOutlined /> {cab.name}</Text>
                        <Tag>{cab.cabinetType}</Tag>
                      </div>
                      {(cab.children || []).map((lay: TreeNode) => (
                        <div key={lay.id} style={{ marginBottom: 6 }}>
                          <Text type="secondary" style={{ fontSize: 11 }}>L{lay.layerNo} {lay.name}</Text>
                          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 4, marginTop: 4 }}>
                            {(lay.children || []).map((slot: TreeNode) => (
                              <div key={slot.id} title={`${slot.code} ${slot.productName || ''}`}
                                onClick={() => setSelectedSlot(slot)}
                                style={{ width: 34, height: 34, borderRadius: 4, cursor: 'pointer',
                                  background: STATUS_COLOR[slot.status] || '#d9d9d9',
                                  display: 'flex', alignItems: 'center', justifyContent: 'center',
                                  color: '#fff', fontSize: 10, fontWeight: 600,
                                  border: selectedSlot?.id === slot.id ? '2px solid #0958d9' : 'none' }}>
                                {slot.code?.split('-').pop()}
                              </div>
                            ))}
                          </div>
                        </div>
                      ))}
                    </div>
                  );
                })}
              </div>
            )}
          </Card>
        </Col>
      </Row>
    </PageContainer>
  );
}
