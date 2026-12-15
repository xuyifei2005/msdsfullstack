import React, { useEffect, useState } from 'react';
import {
  Card, Row, Col, Button, Input, Select, Table, Tag, Space, Empty, Spin,
  message, Alert, Typography, Tabs, Modal, Form, Statistic, Divider, Popconfirm, Descriptions,
} from 'antd';
import {
  DatabaseOutlined, PlusOutlined, DeleteOutlined, ThunderboltOutlined,
  SearchOutlined, ReloadOutlined, CheckCircleOutlined, WarningOutlined, ImportOutlined,
  HomeOutlined, AppstoreOutlined, InboxOutlined, UploadOutlined,
} from '@ant-design/icons';
import { PageContainer } from '@ant-design/pro-components';
import {
  getStorageOverview, getStorageTree, listRooms, addRoom, editRoom, removeRoom,
  listCabinets, addCabinet, editCabinet, removeCabinet,
  listLayers, addLayer, editLayer, removeLayer,
  listSlots, addSlot, generateSlots, editSlot, removeSlot,
  checkPlacement, placeChemical, moveChemical, outChemical,
  locateByMsds, getSlotDetail, recommendSlots, importLedger,
  CABINET_TYPES, LEVEL_META,
} from '@/services/msds/storage';

const { Text, Paragraph, Title } = Typography;
const { Option } = Select;

type TreeNode = { id: number; name: string; code: string; type: string; children?: TreeNode[]; [key: string]: any };

/**
 * 危化品仓储台账工作台
 * 四级模型：房间-柜-层-位；落位前用配伍引擎做合规校验（GB 15603-2022）。
 * 无预置假数据——台账为空时如实显示空态。
 */
export default function StorageLedger() {
  const [overview, setOverview] = useState<any>(null);
  const [tree, setTree] = useState<TreeNode[]>([]);
  const [loading, setLoading] = useState(false);

  // 筛选
  const [roomId, setRoomId] = useState<number | undefined>();
  const [cabinetId, setCabinetId] = useState<number | undefined>();
  const [slots, setSlots] = useState<any[]>([]);
  const [rooms, setRooms] = useState<any[]>([]);
  const [cabinets, setCabinets] = useState<any[]>([]);

  // 选中的库位
  const [selectedSlot, setSelectedSlot] = useState<any>(null);
  const [slotDetail, setSlotDetail] = useState<any>(null);
  const [detailLoading, setDetailLoading] = useState(false);

  // 弹窗
  const [modal, setModal] = useState<string>(''); // room/cabinet/layer/slot/generate/place/move/out/import
  const [form] = Form.useForm();
  const [editing, setEditing] = useState<any>(null);

  // 落位表单
  const [placeForm] = Form.useForm();
  const [checkResult, setCheckResult] = useState<any>(null);
  const [checking, setChecking] = useState(false);
  const [recommendations, setRecommendations] = useState<any[]>([]);
  const [importText, setImportText] = useState('');

  const loadAll = async () => {
    setLoading(true);
    try {
      const [ov, tr, rm] = await Promise.all([
        getStorageOverview(), getStorageTree(), listRooms({ status: 1 }),
      ]);
      setOverview(ov?.data || null);
      setTree(tr?.data || []);
      setRooms(rm?.data || []);
    } catch (e: any) {
      message.error(e?.message || '加载台账失败');
    } finally {
      setLoading(false);
    }
  };

  const loadCabinets = async (rid?: number) => {
    if (!rid) { setCabinets([]); return; }
    const res = await listCabinets({ roomId: rid, status: 1 });
    setCabinets(res?.data || []);
  };

  const loadSlots = async (params: any = {}) => {
    const p: any = { ...params };
    if (roomId) p.roomId = roomId;
    if (cabinetId) p.cabinetId = cabinetId;
    const res = await listSlots(p);
    setSlots(res?.data || []);
  };

  useEffect(() => { loadAll(); }, []);
  useEffect(() => { loadCabinets(roomId); setCabinetId(undefined); loadSlots({ roomId, cabinetId: undefined }); }, [roomId]);
  useEffect(() => { loadSlots({ roomId, cabinetId }); }, [cabinetId]);

  const openSlotDetail = async (slot: any) => {
    setSelectedSlot(slot);
    setDetailLoading(true);
    try {
      const res = await getSlotDetail({ slotId: slot.id });
      setSlotDetail(res?.data || null);
    } finally {
      setDetailLoading(false);
    }
  };

  // ---- 通用新增/编辑 ----
  const openForm = (type: string, record?: any) => {
    setModal(type);
    setEditing(record || null);
    form.resetFields();
    if (record) form.setFieldsValue(record);
    if (type === 'cabinet' && roomId) form.setFieldsValue({ roomId });
    if (type === 'layer' && cabinetId) form.setFieldsValue({ cabinetId });
    if (type === 'slot' && selectedSlot) form.setFieldsValue({ layerId: selectedSlot.layerId, roomId: selectedSlot.roomId, cabinetId: selectedSlot.cabinetId });
    if (type === 'generate') form.setFieldsValue({ roomId, cabinetId, count: 4, prefix: 'W' });
  };

  const submitForm = async () => {
    const values = await form.validateFields();
    try {
      if (modal === 'room') {
        values.doubleLock = values.doubleLock ? 1 : 0;
        values.status = 1;
        editing ? await editRoom({ ...values, id: editing.id }) : await addRoom(values);
      } else if (modal === 'cabinet') {
        values.fireRated = values.fireRated ? 1 : 0;
        values.ventilated = values.ventilated ? 1 : 0;
        values.doubleLock = values.doubleLock ? 1 : 0;
        values.status = 1;
        editing ? await editCabinet({ ...values, id: editing.id }) : await addCabinet(values);
      } else if (modal === 'layer') {
        values.status = 1;
        editing ? await editLayer({ ...values, id: editing.id }) : await addLayer(values);
      } else if (modal === 'slot') {
        values.status = values.status ?? 0;
        editing ? await editSlot({ ...values, id: editing.id }) : await addSlot(values);
      } else if (modal === 'generate') {
        await generateSlots(values);
      }
      message.success('保存成功');
      setModal('');
      loadAll();
      loadSlots({ roomId, cabinetId });
    } catch (e: any) {
      message.error(e?.message || '保存失败');
    }
  };

  const doDelete = async (type: string, id: number) => {
    try {
      if (type === 'room') await removeRoom(id);
      else if (type === 'cabinet') await removeCabinet(id);
      else if (type === 'layer') await removeLayer(id);
      else if (type === 'slot') await removeSlot(id);
      message.success('删除成功');
      loadAll();
      loadSlots({ roomId, cabinetId });
    } catch (e: any) { message.error(e?.message || '删除失败'); }
  };

  // ---- 落位：预校验 / 推荐 / 提交 ----
  const runCheck = async () => {
    const v = await placeForm.validateFields();
    setChecking(true);
    try {
      const body = { slotId: selectedSlot?.id, productName: v.productName, casNumber: v.casNumber,
        quantity: v.quantity, unit: v.unit, batchNo: v.batchNo, expireDate: v.expireDate?.format?.('YYYY-MM-DD') };
      const res = await checkPlacement(body);
      setCheckResult(res?.data || null);
    } finally { setChecking(false); }
  };

  const runRecommend = async () => {
    const v = await placeForm.validateFields();
    const res = await recommendSlots({ productName: v.productName, casNumber: v.casNumber });
    setRecommendations(res?.data || []);
    message.info(`找到 ${res?.data?.length || 0} 个合规空位`);
  };

  const submitPlace = async () => {
    const v = await placeForm.validateFields();
    try {
      const res = await placeChemical({ slotId: selectedSlot?.id, productName: v.productName,
        casNumber: v.casNumber, quantity: v.quantity, unit: v.unit, batchNo: v.batchNo,
        expireDate: v.expireDate?.format?.('YYYY-MM-DD'), remark: v.remark, force: v.force });
      const d = res?.data;
      if (d?.success) { message.success(d.message); setModal(''); setCheckResult(null); loadAll(); loadSlots({ roomId, cabinetId }); openSlotDetail(selectedSlot); }
      else message.error(d?.message || '落位失败');
    } catch (e: any) { message.error(e?.message || '落位失败'); }
  };

  const submitMove = async () => {
    const v = await form.validateFields();
    try {
      const res = await moveChemical({ fromSlotId: selectedSlot?.id, slotId: v.targetSlotId });
      const d = res?.data;
      if (d?.success) { message.success(d.message); setModal(''); loadAll(); loadSlots({ roomId, cabinetId }); }
      else message.error(d?.message || '移库失败');
    } catch (e: any) { message.error(e?.message || '移库失败'); }
  };

  const submitOut = async () => {
    try {
      const res = await outChemical({ slotId: selectedSlot?.id, remark: form.getFieldValue('remark') });
      const d = res?.data;
      if (d?.success) { message.success(d.message); setModal(''); loadAll(); loadSlots({ roomId, cabinetId }); setSlotDetail(null); }
      else message.error(d?.message || '出库失败');
    } catch (e: any) { message.error(e?.message || '出库失败'); }
  };

  const submitImport = async () => {
    // CSV: level,name,code,parentId,extra...
    const rows: any[] = [];
    importText.split(/\r?\n/).filter((l) => l.trim()).forEach((line) => {
      const p = line.split(',').map((x) => x.trim());
      if (!p[0]) return;
      rows.push({ level: p[0], name: p[1], code: p[2], parentId: p[3],
        building: p[4], floor: p[5], roomType: p[6], cabinetType: p[7],
        layerNo: p[8], slotNo: p[9] });
    });
    if (!rows.length) { message.warning('无有效数据行'); return; }
    try {
      const res = await importLedger(rows);
      const d = res?.data;
      message.success(`导入完成：成功 ${d?.success || 0}，失败 ${d?.failed || 0}`);
      if (d?.errors?.length) console.warn('导入错误行', d.errors);
      setModal(''); loadAll(); loadSlots({ roomId, cabinetId });
    } catch (e: any) { message.error(e?.message || '导入失败'); }
  };

  const emptySlots = slots.filter((s) => s.status === 0);
  const occupiedSlots = slots.filter((s) => s.status === 1);

  return (
    <PageContainer
      title="危化品仓储台账"
      subTitle="房间-柜-层-位四级真实落位 · 配伍禁忌自动合规校验（GB 15603-2022）"
      extra={[
        <Button key="refresh" icon={<ReloadOutlined />} onClick={() => { loadAll(); loadSlots({ roomId, cabinetId }); }}>刷新</Button>,
        <Button key="import" icon={<ImportOutlined />} onClick={() => setModal('import')}>台账导入</Button>,
      ]}
    >
      {/* 概览统计 */}
      <Row gutter={[12, 12]} style={{ marginBottom: 12 }}>
        <Col span={4}><Card size="small"><Statistic title="启用房间" value={overview?.roomCount ?? '-'} prefix={<HomeOutlined />} /></Card></Col>
        <Col span={4}><Card size="small"><Statistic title="柜/货架" value={overview?.cabinetCount ?? '-'} prefix={<AppstoreOutlined />} /></Card></Col>
        <Col span={4}><Card size="small"><Statistic title="库位总数" value={overview?.slotCount ?? '-'} prefix={<InboxOutlined />} /></Card></Col>
        <Col span={4}><Card size="small"><Statistic title="已占用" value={overview?.occupiedCount ?? '-'} valueStyle={{ color: '#cf1322' }} /></Card></Col>
        <Col span={4}><Card size="small"><Statistic title="空位" value={overview?.emptyCount ?? '-'} valueStyle={{ color: '#389e0d' }} /></Card></Col>
        <Col span={4}><Card size="small"><Statistic title="在库品种" value={overview?.chemicalKinds ?? '-'} /></Card></Col>
      </Row>

      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 12 }}
        message="落位合规规则"
        description="配伍引擎判定后按物理层级拦截：需「隔开」的物品不得同柜；需「分离」的物品不得同房间；无资料的品名禁止自动落位、须人工复核。所有判定带国标条款依据，可在库位详情查看。"
      />

      <Row gutter={[12, 12]}>
        {/* 左：四级树 */}
        <Col span={6}>
          <Card size="small" title="库位结构树" extra={<Button size="small" icon={<PlusOutlined />} onClick={() => openForm('room')}>新增房间</Button>} loading={loading}>
            {tree.length === 0 ? (
              <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无台账，请先新增房间">
                <Button type="primary" size="small" onClick={() => openForm('room')}>新增第一个房间</Button>
              </Empty>
            ) : (
              <div style={{ maxHeight: 620, overflow: 'auto' }}>
                {tree.map((room) => (
                  <div key={room.id} style={{ marginBottom: 8 }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontWeight: 600 }}>
                      <HomeOutlined /> <Text>{room.name}</Text>
                      <Text type="secondary" style={{ fontSize: 11 }}>({room.code})</Text>
                      {room.doubleLock === 1 && <Tag color="red" style={{ fontSize: 10 }}>双人双锁</Tag>}
                      <Button type="link" size="small" onClick={() => openForm('room', room)}>编辑</Button>
                    </div>
                    <div style={{ paddingLeft: 14 }}>
                      {(room.children || []).map((cab) => (
                        <div key={cab.id} style={{ marginTop: 4 }}>
                          <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                            <AppstoreOutlined /> <Text style={{ fontSize: 12 }}>{cab.name}</Text>
                            <Tag color="blue" style={{ fontSize: 10 }}>{cab.cabinetType}</Tag>
                            <Button type="link" size="small" onClick={() => openForm('cabinet', cab)}>编辑</Button>
                          </div>
                          <div style={{ paddingLeft: 14 }}>
                            {(cab.children || []).map((lay) => (
                              <div key={lay.id} style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 11 }}>
                                <Text type="secondary">L{lay.layerNo} {lay.name}</Text>
                                <Text type="secondary">({(lay.children || []).length}位)</Text>
                              </div>
                            ))}
                            <Button type="dashed" size="small" block style={{ marginTop: 4 }} onClick={() => { setRoomId(room.id); setCabinetId(cab.id); openForm('layer'); }}>+ 层</Button>
                            <Button type="dashed" size="small" block style={{ marginTop: 4 }} onClick={() => { setRoomId(room.id); setCabinetId(cab.id); openForm('generate'); }}>+ 批量库位</Button>
                          </div>
                        </div>
                      ))}
                      <Button type="dashed" size="small" block style={{ marginTop: 4 }} onClick={() => { setRoomId(room.id); openForm('cabinet'); }}>+ 柜</Button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </Card>
        </Col>

        {/* 中：库位列表 */}
        <Col span={10}>
          <Card size="small" title="库位清单" loading={loading}
            extra={
              <Space>
                <Select allowClear placeholder="房间" style={{ width: 130 }} value={roomId} onChange={(v) => setRoomId(v)}>
                  {rooms.map((r) => <Option key={r.id} value={r.id}>{r.roomName}</Option>)}
                </Select>
                <Select allowClear placeholder="柜" style={{ width: 130 }} value={cabinetId} onChange={(v) => setCabinetId(v)}>
                  {cabinets.map((c) => <Option key={c.id} value={c.id}>{c.cabinetName}</Option>)}
                </Select>
              </Space>
            }>
            <Table
              rowKey="id"
              size="small"
              dataSource={slots}
              pagination={{ pageSize: 10, showSizeChanger: false }}
              onRow={(record) => ({ onClick: () => openSlotDetail(record), style: { cursor: 'pointer' } })}
              rowClassName={(record) => selectedSlot?.id === record.id ? 'ant-table-row-selected' : ''}
              columns={[
                { title: '库位', dataIndex: 'slotCode', width: 140, render: (v, r) => <div><Text strong>{v}</Text><br /><Text type="secondary" style={{ fontSize: 10 }}>{r.cabinetName} / {r.layerName}</Text></div> },
                { title: '状态', dataIndex: 'status', width: 80, render: (v) => v === 1 ? <Tag color="red">占用</Tag> : v === 2 ? <Tag>禁用</Tag> : <Tag color="green">空位</Tag> },
                { title: '存放物', dataIndex: 'productName', render: (v, r) => v ? <div><Text>{v}</Text><br /><Text type="secondary" style={{ fontSize: 10 }}>{r.hazardCategory}</Text></div> : <Text type="secondary">—</Text> },
                { title: '数量', dataIndex: 'quantity', width: 90, render: (v, r) => v ? `${v} ${r.unit || ''}` : '—' },
              ]}
              locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="该筛选下暂无库位" /> }}
            />
            <Divider style={{ margin: '8px 0' }} />
            <Space wrap>
              <Text type="secondary">当前房间 {emptySlots.length} 空位 / {occupiedSlots.length} 占用：</Text>
              <Button size="small" icon={<PlusOutlined />} onClick={() => openForm('slot')}>单个库位</Button>
              <Button size="small" icon={<PlusOutlined />} onClick={() => openForm('cabinet')}>新增柜</Button>
              <Button size="small" icon={<PlusOutlined />} onClick={() => openForm('layer')}>新增层</Button>
            </Space>
          </Card>
        </Col>

        {/* 右：库位详情 + 操作 */}
        <Col span={8}>
          <Card size="small" title="库位详情与操作" loading={detailLoading}>
            {!selectedSlot ? (
              <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="点击左侧库位查看详情" />
            ) : (
              <div>
                <Descriptions size="small" column={1} bordered>
                  <Descriptions.Item label="库位编码">{slotDetail?.slot?.slotCode || selectedSlot.slotCode}</Descriptions.Item>
                  <Descriptions.Item label="位置">{slotDetail?.slot ? [slotDetail.slot.roomName, slotDetail.slot.cabinetName, slotDetail.slot.layerName, slotDetail.slot.slotCode].filter(Boolean).join(' / ') : '—'}</Descriptions.Item>
                  <Descriptions.Item label="状态">{selectedSlot.status === 1 ? <Tag color="red">占用</Tag> : selectedSlot.status === 2 ? <Tag>禁用</Tag> : <Tag color="green">空位</Tag>}</Descriptions.Item>
                  <Descriptions.Item label="存放物">{selectedSlot.productName || '—'}</Descriptions.Item>
                  <Descriptions.Item label="危险类别">{selectedSlot.hazardCategory || '—'}</Descriptions.Item>
                </Descriptions>

                <Divider orientation="left" style={{ fontSize: 12 }}>同柜邻位配伍</Divider>
                {slotDetail?.neighbors?.length ? (
                  <Table rowKey="slotCode" size="small" pagination={false} dataSource={slotDetail.neighbors}
                    columns={[
                      { title: '邻位品名', dataIndex: 'productName' },
                      { title: '关系', dataIndex: 'level', render: (v) => { const m = LEVEL_META[v]; return <Tag color={m?.color || '#64748b'}>{m?.label || v || '—'}</Tag>; } },
                    ]} />
                ) : <Text type="secondary">同柜无其他物品 / 本品未落位</Text>}

                <Divider orientation="left" style={{ fontSize: 12 }}>操作</Divider>
                <Space wrap>
                  {selectedSlot.status === 0 && <Button type="primary" size="small" icon={<ThunderboltOutlined />} onClick={() => { placeForm.resetFields(); setCheckResult(null); setRecommendations([]); openForm('place'); }}>落位登记</Button>}
                  {selectedSlot.status === 1 && <Button size="small" onClick={() => { form.resetFields(); openForm('move'); }}>移库</Button>}
                  {selectedSlot.status === 1 && <Popconfirm title="确认出库？" onConfirm={submitOut}><Button size="small" danger>出库</Button></Popconfirm>}
                  <Popconfirm title="确认删除该库位？" onConfirm={() => doDelete('slot', selectedSlot.id)}><Button size="small" danger icon={<DeleteOutlined />}>删位</Button></Popconfirm>
                </Space>
              </div>
            )}
          </Card>
        </Col>
      </Row>

      {/* ============ 弹窗 ============ */}
      {/* 房间/柜/层/库位 表单 */}
      <Modal open={['room', 'cabinet', 'layer', 'slot', 'generate'].includes(modal)} title={
        modal === 'room' ? (editing ? '编辑房间' : '新增房间') :
        modal === 'cabinet' ? (editing ? '编辑柜' : '新增柜') :
        modal === 'layer' ? (editing ? '编辑层' : '新增层') :
        modal === 'generate' ? '批量生成库位' : (editing ? '编辑库位' : '新增库位')
      } onOk={submitForm} onCancel={() => setModal('')} destroyOnClose>
        <Form form={form} layout="vertical" size="small">
          {modal === 'room' && <>
            <Form.Item name="roomCode" label="房间编码" rules={[{ required: true }]}><Input placeholder="如 R101" /></Form.Item>
            <Form.Item name="roomName" label="房间名称" rules={[{ required: true }]}><Input placeholder="如 危化品库一" /></Form.Item>
            <Form.Item name="building" label="楼栋"><Input /></Form.Item>
            <Form.Item name="floor" label="楼层/方位"><Input /></Form.Item>
            <Form.Item name="roomType" label="类型"><Select>{['危化品仓库', '试剂间', '防爆库', '气瓶间'].map((t) => <Option key={t}>{t}</Option>)}</Select></Form.Item>
            <Form.Item name="keeper" label="管理员"><Input /></Form.Item>
            <Form.Item name="doubleLock" label="双人双锁" valuePropName="checked"><Input type="checkbox" /></Form.Item>
          </>}
          {modal === 'cabinet' && <>
            <Form.Item name="cabinetCode" label="柜编码" rules={[{ required: true }]}><Input placeholder="如 C01" /></Form.Item>
            <Form.Item name="cabinetName" label="柜名称" rules={[{ required: true }]}><Input placeholder="如 酸类柜1" /></Form.Item>
            <Form.Item name="roomId" label="所属房间" rules={[{ required: true }]}><Select>{rooms.map((r) => <Option key={r.id} value={r.id}>{r.roomName}</Option>)}</Select></Form.Item>
            <Form.Item name="cabinetType" label="柜类型"><Select>{CABINET_TYPES.map((t) => <Option key={t}>{t}</Option>)}</Select></Form.Item>
            <Form.Item name="positionDesc" label="房间内方位"><Input placeholder="如 北侧第2列" /></Form.Item>
            <Form.Item name="material" label="材质"><Input placeholder="钢制/PP/防腐" /></Form.Item>
            <Form.Item name="fireRated" label="防火" valuePropName="checked"><Input type="checkbox" /></Form.Item>
            <Form.Item name="ventilated" label="通风" valuePropName="checked"><Input type="checkbox" /></Form.Item>
            <Form.Item name="doubleLock" label="双人双锁" valuePropName="checked"><Input type="checkbox" /></Form.Item>
          </>}
          {modal === 'layer' && <>
            <Form.Item name="layerCode" label="层编码" rules={[{ required: true }]}><Input placeholder="如 C01-L1" /></Form.Item>
            <Form.Item name="cabinetId" label="所属柜" rules={[{ required: true }]}><Select>{cabinets.map((c) => <Option key={c.id} value={c.id}>{c.cabinetName}</Option>)}</Select></Form.Item>
            <Form.Item name="layerNo" label="层序号" rules={[{ required: true }]}><Input type="number" defaultValue={1} /></Form.Item>
            <Form.Item name="capacitySlots" label="设计库位数"><Input type="number" /></Form.Item>
          </>}
          {modal === 'slot' && <>
            <Form.Item name="slotCode" label="库位编码" rules={[{ required: true }]}><Input placeholder="如 W-L1-01" /></Form.Item>
            <Form.Item name="slotName" label="库位名称"><Input /></Form.Item>
            <Form.Item name="layerId" label="所属层ID" rules={[{ required: true }]}><Input type="number" placeholder="从结构树确定层ID" /></Form.Item>
            <Form.Item name="slotNo" label="位序号"><Input type="number" defaultValue={1} /></Form.Item>
            <Form.Item name="status" label="状态"><Select defaultValue={0}><Option value={0}>空位</Option><Option value={2}>禁用</Option></Select></Form.Item>
          </>}
          {modal === 'generate' && <>
            <Form.Item name="roomId" label="房间ID" rules={[{ required: true }]}><Input type="number" disabled /></Form.Item>
            <Form.Item name="cabinetId" label="柜ID" rules={[{ required: true }]}><Input type="number" disabled /></Form.Item>
            <Form.Item name="layerId" label="层ID" rules={[{ required: true }]}><Input type="number" placeholder="从结构树选择层后填写" /></Form.Item>
            <Form.Item name="prefix" label="编码前缀" initialValue="W"><Input /></Form.Item>
            <Form.Item name="count" label="生成数量" rules={[{ required: true }]} initialValue={4}><Input type="number" max={200} /></Form.Item>
          </>}
        </Form>
      </Modal>

      {/* 落位登记 */}
      <Modal open={modal === 'place'} title={`落位登记 → ${selectedSlot?.slotCode}`} width={680}
        onOk={submitPlace} okText="确认落位" onCancel={() => setModal('')} destroyOnClose>
        <Form form={placeForm} layout="vertical" size="small">
          <Row gutter={12}>
            <Col span={12}><Form.Item name="productName" label="品名 / CAS" rules={[{ required: true }]}><Input placeholder="与库内 SDS 匹配" /></Form.Item></Col>
            <Col span={12}><Form.Item name="casNumber" label="CAS号"><Input placeholder="可选，精确匹配" /></Form.Item></Col>
          </Row>
          <Row gutter={12}>
            <Col span={8}><Form.Item name="quantity" label="数量"><Input /></Form.Item></Col>
            <Col span={8}><Form.Item name="unit" label="单位"><Input placeholder="如 mL/g" /></Form.Item></Col>
            <Col span={8}><Form.Item name="batchNo" label="批次"><Input /></Form.Item></Col>
          </Row>
          <Form.Item name="expireDate" label="有效期至"><Input placeholder="YYYY-MM-DD" /></Form.Item>
          <Form.Item name="remark" label="备注"><Input.TextArea rows={2} /></Form.Item>
          <Space>
            <Button onClick={runCheck} loading={checking} icon={<SafetyCheckIcon />}>合规预校验</Button>
            <Button onClick={runRecommend} icon={<SearchOutlined />}>推荐合规空位</Button>
          </Space>
        </Form>
        {checkResult && (
          <Alert style={{ marginTop: 12 }} type={checkResult.allowed ? 'success' : 'error'} showIcon
            message={checkResult.allowed ? `合规校验通过（已比对 ${checkResult.checked} 项）` : '落位存在禁忌冲突'}
            description={
              <div>
                {checkResult.skipReason && <Paragraph type="warning">{checkResult.skipReason}</Paragraph>}
                {(checkResult.violations || []).map((v: any, i: number) => (
                  <div key={i} style={{ marginBottom: 4 }}>
                    <Text type="danger">✕ {v.reason}</Text>
                    <br /><Text type="secondary" style={{ fontSize: 11 }}>依据：{v.basis}</Text>
                  </div>
                ))}
              </div>
            } />
        )}
        {recommendations.length > 0 && (
          <div style={{ marginTop: 12 }}>
            <Text strong>推荐合规空位（前 {recommendations.length}）：</Text>
            <div style={{ marginTop: 6 }}>
              {recommendations.slice(0, 10).map((rec) => (
                <Tag key={rec.slotId} color="green" style={{ marginBottom: 4 }}>{rec.location}</Tag>
              ))}
            </div>
          </div>
        )}
      </Modal>

      {/* 移库 */}
      <Modal open={modal === 'move'} title={`移库：${selectedSlot?.productName}`} onOk={submitMove} onCancel={() => setModal('')} destroyOnClose>
        <Form form={form} layout="vertical" size="small">
          <Form.Item name="targetSlotId" label="目标空位ID" rules={[{ required: true }]}><Input type="number" placeholder="从库位清单选择空位后填其ID" /></Form.Item>
          <Alert type="warning" showIcon message="移库前自动做合规校验；若目标位与同柜/同房间物品禁忌，严格模式下将拒绝。" />
        </Form>
      </Modal>

      {/* 台账导入 */}
      <Modal open={modal === 'import'} title="台账导入（CSV 行）" width={640} onOk={submitImport} onCancel={() => setModal('')} destroyOnClose>
        <Alert type="info" showIcon style={{ marginBottom: 8 }}
          message="每行格式：level,name,code,parentId,building,floor,roomType,cabinetType,layerNo,slotNo"
          description="level 取值 room/cabinet/layer/slot；parentId 为父级记录ID（先导入父级再导入子级）。无父级的房间 parentId 留空。" />
        <Input.TextArea rows={10} value={importText} onChange={(e) => setImportText(e.target.value)} placeholder={'room,危化品库一,R101\nroom,试剂间二,R102\ncabinet,酸类柜1,C01,1,,酸类柜'} />
      </Modal>
    </PageContainer>
  );
}

/** 安全图标占位（避免额外 import 冲突） */
function SafetyCheckIcon() { return <CheckCircleOutlined />; }
