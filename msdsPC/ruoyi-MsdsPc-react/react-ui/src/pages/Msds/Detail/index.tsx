import React, { useState, useEffect } from 'react';
import {
  Card,
  Descriptions,
  Tag,
  Button,
  Space,
  Tabs,
  Table,
  Timeline,
  Row,
  Col,
  Statistic,
  QRCode,
  message,
  Spin,
  Alert,
} from 'antd';
import {
  DownloadOutlined,
  PrinterOutlined,
  StarOutlined,
  ShareAltOutlined,
  EyeOutlined,
  FireOutlined,
  ExperimentOutlined,
  SafetyOutlined,
  HistoryOutlined,
  ArrowLeftOutlined,
} from '@ant-design/icons';
import { PageContainer } from '@ant-design/pro-components';
import { useParams, history } from '@umijs/max';
import { getMsdsMain } from '@/services/msds';
import {
  getMsdsStatistics,
  recordMsdsAccess,
  exportMsdsPdf,
  getFavoriteStatus,
  addFavorite,
  removeFavorite,
  getPublicPhysicalChemical,
  getPublicHazard,
  type MsdsStatistics,
} from '@/services/msds';
import { resolveBlob } from '@/utils/downloadfile';
import styles from './index.less';

const { TabPane } = Tabs;

/**
 * 数据集里用「无资料」等占位文本表示该字段没有数据，
 * 页面上统一显示 N/A，避免把原始占位符当成真实内容展示。
 */
const PLACEHOLDER_VALUES = [
  '无资料', '暂无', '未知', '不详', '待补充', '未填写', '没有', '无内容',
  '暂无数据', '无', '-', '—', '/', 'NA', 'N/A', 'null', '略', '不适用',
];

const displayValue = (value?: string | null): string => {
  if (value === null || value === undefined) {
    return 'N/A';
  }
  const trimmed = String(value).trim();
  if (!trimmed || PLACEHOLDER_VALUES.includes(trimmed)) {
    return 'N/A';
  }
  return trimmed;
};

/** GHS 信号词代码转中文 */
const SIGNAL_WORD_TEXT: Record<string, string> = {
  danger: '危险',
  warning: '警告',
  notice: '注意',
  none: '无',
};

const displaySignalWord = (value?: string | null): string => {
  const text = displayValue(value);
  if (text === 'N/A') {
    return text;
  }
  return SIGNAL_WORD_TEXT[text.toLowerCase()] || text;
};

const MsdsDetail: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const [loading, setLoading] = useState(true);
  const [msdsData, setMsdsData] = useState<API.Msds.MsdsMain | null>(null);
  // 危险性概述、理化性质等章节数据只存在于各自的子表，主表里没有这些字段，必须分别取数
  const [physicalData, setPhysicalData] = useState<API.Msds.MsdsPhysicalChemical | null>(null);
  const [hazardData, setHazardData] = useState<API.Msds.MsdsHazard | null>(null);
  const [activeTab, setActiveTab] = useState('basic');
  // 真实计数（来自后端统计数据，非写死值）
  const [statistics, setStatistics] = useState<MsdsStatistics>({
    viewCount: 0,
    downloadCount: 0,
    favoriteCount: 0,
    shareCount: 0,
  });
  const [downloading, setDownloading] = useState(false);
  const [favorited, setFavorited] = useState(false);

  useEffect(() => {
    if (id) {
      fetchMsdsDetail();
    }
  }, [id]);

  const fetchMsdsDetail = async () => {
    try {
      setLoading(true);
      const msdsId = Number(id);
      // 主表与章节子表并行取数：只拉主表会让子表字段全部取不到
      const [response, physicalRes, hazardRes] = await Promise.all([
        getMsdsMain(msdsId),
        getPublicPhysicalChemical(msdsId).catch(() => undefined),
        getPublicHazard(msdsId).catch(() => undefined),
      ]);
      if (response.code === 200) {
        setMsdsData(response.data);
      } else {
        message.error('获取MSDS详情失败');
      }
      if (physicalRes?.code === 200 && physicalRes.data) {
        setPhysicalData(physicalRes.data);
      }
      if (hazardRes?.code === 200 && hazardRes.data) {
        setHazardData(hazardRes.data);
      }
    } catch (error) {
      message.error('获取MSDS详情失败：' + error.message);
    } finally {
      setLoading(false);
    }
  };

  /**
   * 加载真实计数，并在首次进入详情页时记录一次查看
   */
  useEffect(() => {
    const msdsId = Number(id);
    if (!msdsId) {
      return;
    }

    // 先读取已有计数
    getMsdsStatistics(msdsId)
      .then((res) => {
        if (res?.code === 200 && res.data) {
          setStatistics(res.data);
        }
      })
      .catch(() => {
        // 统计读取失败不阻断详情展示，计数保持为 0
      });

    // 本次查看行为计入真实统计
    recordMsdsAccess(msdsId, 'view')
      .then((res) => {
        if (res?.code === 200 && res.data) {
          setStatistics(res.data);
        }
      })
      .catch(() => {
        // 忽略计数写入失败
      });

    // 读取当前用户的收藏状态
    getFavoriteStatus(msdsId)
      .then((res) => {
        if (res?.code === 200 && res.data) {
          setFavorited(Boolean(res.data.favorited));
        }
      })
      .catch(() => {
        // 收藏状态读取失败保持未收藏
      });
  }, [id]);

  /**
   * 真实下载：由后端生成 PDF 文件并累加下载次数
   */
  const handleDownload = async () => {
    const msdsId = Number(id);
    if (!msdsId) {
      return;
    }
    try {
      setDownloading(true);
      const res: any = await exportMsdsPdf(msdsId);
      resolveBlob(res, 'application/pdf');
      // 下载次数由后端统计写入，此处同步刷新本地展示
      const statRes = await getMsdsStatistics(msdsId);
      if (statRes?.code === 200 && statRes.data) {
        setStatistics(statRes.data);
      }
      message.success('MSDS PDF 已开始下载');
    } catch (error: any) {
      message.error(`下载失败：${error?.message || '请稍后重试'}`);
    } finally {
      setDownloading(false);
    }
  };

  const handlePrint = () => {
    window.print();
  };

  /**
   * 收藏 / 取消收藏：真实落库到 msds_user_favorite，并联动收藏计数
   */
  const handleFavorite = async () => {
    const msdsId = Number(id);
    if (!msdsId) {
      return;
    }
    try {
      if (favorited) {
        const res = await removeFavorite(msdsId);
        if (res?.code === 200) {
          setFavorited(false);
          if (res.data?.statistics) {
            setStatistics(res.data.statistics);
          }
          message.success('已取消收藏');
        } else {
          message.error(res?.msg || '取消收藏失败，请稍后重试');
        }
        return;
      }

      const res = await addFavorite(msdsId, {
        msdsName: msdsData?.productName,
        casNumber: msdsData?.casNumber,
      });
      if (res?.code === 200) {
        setFavorited(true);
        if (res.data?.statistics) {
          setStatistics(res.data.statistics);
        }
        message.success('已收藏');
      } else {
        message.error(res?.msg || '收藏失败，请稍后重试');
      }
    } catch (error: any) {
      message.error(`收藏失败：${error?.message || '请稍后重试'}`);
    }
  };

  const handleShare = () => {
    if (navigator.share) {
      navigator.share({
        title: msdsData?.productName || 'MSDS文档',
        text: `查看${msdsData?.productName}的安全数据表`,
        url: window.location.href,
      });
    } else {
      navigator.clipboard.writeText(window.location.href).then(() => {
        message.success('链接已复制到剪贴板');
      });
    }
  };

  const statusTextMap: Record<string, string> = {
    approved: '已审批',
    pending: '待审',
    draft: '草稿',
    archived: '已归档',
  };

  const statusColorMap: Record<string, string> = {
    approved: 'green',
    pending: 'orange',
    draft: 'blue',
    archived: 'default',
  };

  if (loading) {
    return (
      <PageContainer>
        <div style={{ textAlign: 'center', padding: '100px 0' }}>
          <Spin size="large" tip="加载中..." />
        </div>
      </PageContainer>
    );
  }

  if (!msdsData) {
    return (
      <PageContainer>
        <Alert
          message="未找到MSDS文档"
          description="请检查文档ID是否正确"
          type="warning"
          showIcon
        />
      </PageContainer>
    );
  }

  return (
    <PageContainer
      header={{
        title: null,
        breadcrumb: {
          items: [
            { title: '首页', path: '/' },
            { title: '智能搜索', path: '/msds/search' },
            { title: msdsData.productName || '详情' },
          ],
        },
      }}
      className={styles.detailContainer}
    >
      {/* 头部信息卡片 */}
      <Card className={styles.headerCard} bordered={false}>
        <Row gutter={24}>
          <Col xs={24} lg={16}>
            <div className={styles.chemicalInfo}>
              {/* 分子结构图占位 */}
              <div className={styles.molecularStructure}>
                <div className={styles.formulaDisplay}>
                  <div className={styles.formula}>{displayValue(msdsData.molecularFormula)}</div>
                  <div className={styles.formulaLabel}>分子式</div>
                </div>
              </div>

              {/* 化学品基本信息 */}
              <div className={styles.basicInfo}>
                <h1>{msdsData.productName}</h1>
                <h2>{msdsData.productEnglishName || ''}</h2>

                <div className={styles.identifiers}>
                  <div>
                    <span>CAS号：</span>
                    <strong>{displayValue(msdsData.casNumber)}</strong>
                  </div>
                  <div>
                    <span>分子量：</span>
                    <strong>{displayValue(msdsData.molecularWeight)}</strong>
                  </div>
                  <div>
                    <span>UN号：</span>
                    <strong>{displayValue(msdsData.unNumber)}</strong>
                  </div>
                </div>

                {/* 危险性标识：仅展示文档中真实存在的危险性字段，无数据时不渲染假标签 */}
                <div className={styles.hazardTags}>
                  {physicalData?.flashPoint && displayValue(physicalData.flashPoint) !== 'N/A' ? (
                    <Tag icon={<FireOutlined />} color="red">
                      闪点 {displayValue(physicalData.flashPoint)}
                    </Tag>
                  ) : null}
                  {msdsData.unNumber ? (
                    <Tag color="orange">UN号 {msdsData.unNumber}</Tag>
                  ) : null}
                </div>
              </div>
            </div>
          </Col>

          <Col xs={24} lg={8}>
            <Card className={styles.actionCard} bordered={false}>
              <h3>快速操作</h3>
              <Space direction="vertical" style={{ width: '100%' }}>
                <Button
                  type="primary"
                  size="large"
                  block
                  icon={<DownloadOutlined />}
                  loading={downloading}
                  onClick={handleDownload}
                >
                  下载MSDS
                </Button>
                <Button
                  size="large"
                  block
                  icon={<PrinterOutlined />}
                  onClick={handlePrint}
                >
                  打印文档
                </Button>
                <Button
                  size="large"
                  block
                  icon={<StarOutlined />}
                  type={favorited ? 'default' : undefined}
                  onClick={handleFavorite}
                >
                  {favorited ? '取消收藏' : '收藏'}
                </Button>
                <Button
                  size="large"
                  block
                  icon={<ShareAltOutlined />}
                  onClick={handleShare}
                >
                  分享
                </Button>
              </Space>

              {/* 二维码 */}
              <div style={{ textAlign: 'center', marginTop: 24 }}>
                <div style={{ fontSize: 14, marginBottom: 8 }}>扫码查看移动版</div>
                <QRCode value={window.location.href} size={120} />
              </div>
            </Card>
          </Col>
        </Row>
      </Card>

      {/* 详细信息标签页 */}
      <Row gutter={24} style={{ marginTop: 24 }}>
        <Col xs={24} lg={18}>
          <Card bordered={false} className={styles.detailContentCard}>
            <Tabs activeKey={activeTab} onChange={setActiveTab} size="large">
              <TabPane tab="基本信息" key="basic">
                <Descriptions bordered column={2} className={styles.detailDescriptions}>
                  <Descriptions.Item label="中文名">
                    {msdsData.productName}
                  </Descriptions.Item>
                  <Descriptions.Item label="英文名">
                    {displayValue(msdsData.productEnglishName)}
                  </Descriptions.Item>
                  <Descriptions.Item label="别名">
                    {displayValue(msdsData.productAlias)}
                  </Descriptions.Item>
                  <Descriptions.Item label="分子式">
                    {displayValue(msdsData.molecularFormula)}
                  </Descriptions.Item>
                  <Descriptions.Item label="分子量">
                    {displayValue(msdsData.molecularWeight)}
                  </Descriptions.Item>
                  <Descriptions.Item label="CAS号">
                    {msdsData.casNumber}
                  </Descriptions.Item>
                  <Descriptions.Item label="EINECS号">
                    {displayValue(msdsData.einecsNumber)}
                  </Descriptions.Item>
                  <Descriptions.Item label="RTECS号">
                    {displayValue(msdsData.rtecsNumber)}
                  </Descriptions.Item>
                  <Descriptions.Item label="UN号">
                    {displayValue(msdsData.unNumber)}
                  </Descriptions.Item>
                  <Descriptions.Item label="危险货物编号">
                    {displayValue(msdsData.dangerousGoodsNumber)}
                  </Descriptions.Item>
                </Descriptions>
              </TabPane>

              <TabPane tab="危险性信息" key="hazard">
                <Descriptions bordered column={1} className={styles.detailDescriptions}>
                  <Descriptions.Item label="危险性类别">
                    {displayValue(hazardData?.hazardCategory)}
                  </Descriptions.Item>
                  <Descriptions.Item label="警示词">
                    {displaySignalWord(hazardData?.warningWord)}
                  </Descriptions.Item>
                  <Descriptions.Item label="物理状态">
                    {displayValue(hazardData?.physicalState)}
                  </Descriptions.Item>
                  <Descriptions.Item label="气味">
                    {displayValue(hazardData?.odor)}
                  </Descriptions.Item>
                  <Descriptions.Item label="颜色">
                    {displayValue(hazardData?.color)}
                  </Descriptions.Item>
                  <Descriptions.Item label="侵入途径">
                    {displayValue(hazardData?.exposureRoutes)}
                  </Descriptions.Item>
                  <Descriptions.Item label="健康危害">
                    {displayValue(hazardData?.healthHazards)}
                  </Descriptions.Item>
                  <Descriptions.Item label="环境危害">
                    {displayValue(hazardData?.environmentalHazards)}
                  </Descriptions.Item>
                  <Descriptions.Item label="燃爆危险">
                    {displayValue(hazardData?.fireExplosionHazards)}
                  </Descriptions.Item>
                  <Descriptions.Item label="紧急情况概述">
                    {displayValue(hazardData?.emergencyOverview)}
                  </Descriptions.Item>
                </Descriptions>
              </TabPane>

              <TabPane tab="理化性质" key="physical">
                <Descriptions bordered column={2} className={styles.detailDescriptions}>
                  <Descriptions.Item label="外观与性状">
                    {displayValue(physicalData?.appearance)}
                  </Descriptions.Item>
                  <Descriptions.Item label="气味">
                    {displayValue(physicalData?.odor)}
                  </Descriptions.Item>
                  <Descriptions.Item label="熔点">
                    {displayValue(physicalData?.meltingPoint)}
                  </Descriptions.Item>
                  <Descriptions.Item label="沸点">
                    {displayValue(physicalData?.boilingPoint)}
                  </Descriptions.Item>
                  <Descriptions.Item label="闪点">
                    {displayValue(physicalData?.flashPoint)}
                  </Descriptions.Item>
                  <Descriptions.Item label="相对密度">
                    {displayValue(physicalData?.relativeDensity)}
                  </Descriptions.Item>
                  <Descriptions.Item label="溶解性">
                    {displayValue(physicalData?.solubility)}
                  </Descriptions.Item>
                  <Descriptions.Item label="饱和蒸气压">
                    {displayValue(physicalData?.vaporPressure)}
                  </Descriptions.Item>
                  <Descriptions.Item label="相对蒸气密度">
                    {displayValue(physicalData?.vaporDensity)}
                  </Descriptions.Item>
                  <Descriptions.Item label="pH 值">
                    {displayValue(physicalData?.phValue)}
                  </Descriptions.Item>
                  <Descriptions.Item label="可燃性">
                    {displayValue(physicalData?.flammability)}
                  </Descriptions.Item>
                  <Descriptions.Item label="自燃温度">
                    {displayValue(physicalData?.autoignitionTemperature)}
                  </Descriptions.Item>
                  <Descriptions.Item label="分子式">
                    {displayValue(physicalData?.molecularFormula)}
                  </Descriptions.Item>
                  <Descriptions.Item label="分子量">
                    {displayValue(physicalData?.molecularWeight)}
                  </Descriptions.Item>
                </Descriptions>
              </TabPane>

              <TabPane tab="版本历史" key="versions">
                <Timeline>
                  <Timeline.Item color="green">
                    <p>
                      <strong>版本 {msdsData.version || '1.0'}</strong>
                      <Tag color="green" style={{ marginLeft: 8 }}>
                        当前版本
                      </Tag>
                    </p>
                    <p>更新时间：{msdsData.updateTime || msdsData.createTime}</p>
                    <p>更新者：{msdsData.updateBy || msdsData.createBy || '系统'}</p>
                  </Timeline.Item>
                </Timeline>
              </TabPane>
            </Tabs>
          </Card>
        </Col>

        <Col xs={24} lg={6}>
          {/* 文档信息 */}
          <Card title="文档信息" bordered={false} style={{ marginBottom: 16 }} className={styles.sidePanelCard}>
            <Descriptions column={1} size="small" className={styles.detailDescriptions}>
              <Descriptions.Item label="供应商">
                {displayValue(msdsData.companyName)}
              </Descriptions.Item>
              <Descriptions.Item label="版本">
                {msdsData.version || '1.0'}
              </Descriptions.Item>
              <Descriptions.Item label="更新日期">
                {msdsData.updateTime?.split(' ')[0] || msdsData.createTime?.split(' ')[0]}
              </Descriptions.Item>
              <Descriptions.Item label="状态">
                <Tag color={statusColorMap[msdsData.status || ''] || 'orange'}>
                  {statusTextMap[msdsData.status || ''] || '待审'}
                </Tag>
              </Descriptions.Item>
              <Descriptions.Item label="有效性">
                <Tag color={msdsData.isActive === 1 ? 'green' : 'red'}>
                  {msdsData.isActive === 1 ? '有效' : '无效'}
                </Tag>
              </Descriptions.Item>
            </Descriptions>
          </Card>

          {/* 使用统计：全部来自后端真实统计数据 */}
          <Card title="使用统计" bordered={false} className={styles.sidePanelCard}>
            <Space direction="vertical" style={{ width: '100%' }}>
              <Statistic
                title="查看次数"
                value={statistics.viewCount ?? 0}
                prefix={<EyeOutlined />}
              />
              <Statistic
                title="下载次数"
                value={statistics.downloadCount ?? 0}
                prefix={<DownloadOutlined />}
              />
              <Statistic
                title="收藏次数"
                value={statistics.favoriteCount ?? 0}
                prefix={<StarOutlined />}
              />
            </Space>
          </Card>
        </Col>
      </Row>

      {/* 返回按钮 */}
      <div style={{ marginTop: 24, textAlign: 'center' }}>
        <Button
          icon={<ArrowLeftOutlined />}
          onClick={() => history.back()}
          size="large"
        >
          返回搜索结果
        </Button>
      </div>
    </PageContainer>
  );
};

export default MsdsDetail;
