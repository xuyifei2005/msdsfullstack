import React, { useEffect, useRef, useState } from 'react';
import { Tooltip } from 'antd';
import { LockOutlined } from '@ant-design/icons';
import type { LabelDTO, LabelEditable } from '@/services/msds/label';
import './canvas.less';

/**
 * 标签画布（GB 15258-2009 版式）
 *
 * 法规锁定区只读渲染，点击提示「受法规约束，不可编辑」；
 * 内容超出标签尺寸时自动等比缩放，保证张贴后完整可读。
 */

interface Props {
  data: LabelDTO | null;
  editable: LabelEditable;
  forPrint?: boolean;
}

const SIGNAL_TEXT: Record<string, string> = {
  danger: '危险',
  warning: '警告',
  // GB 15258-2009 §4.2.2 规定的第三档警示词（「危险」「警告」「注意」）
  notice: '注意',
  none: '',
};

/** 锁定字段包裹：只读 + 提示 */
const Locked: React.FC<{ children: React.ReactNode }> = ({ children }) => (
  <span className="label-locked" title="该内容受法规约束，不可编辑">
    {children}
    <LockOutlined className="label-lock-icon" />
  </span>
);

const LabelCanvas: React.FC<Props> = ({ data, editable, forPrint = false }) => {
  const frameRef = useRef<HTMLDivElement>(null);
  const contentRef = useRef<HTMLDivElement>(null);
  const [fitScale, setFitScale] = useState(1);

  const widthMm = Number(data?.labelWidthMm || 100);
  const heightMm = Number(data?.labelHeightMm || 100);

  useEffect(() => {
    const fit = () => {
      if (forPrint || !frameRef.current || !contentRef.current) {
        return;
      }
      const frameH = frameRef.current.clientHeight;
      const contentH = contentRef.current.scrollHeight;
      if (frameH > 0 && contentH > frameH) {
        setFitScale(Math.max(0.55, frameH / contentH));
      } else {
        setFitScale(1);
      }
    };
    fit();
    window.addEventListener('resize', fit);
    return () => window.removeEventListener('resize', fit);
  }, [data, editable, forPrint]);

  if (!data) {
    return <div className="label-canvas-empty">请从左侧选择化学品以生成标签</div>;
  }

  const signal = SIGNAL_TEXT[data.signalWord || 'none'] || '';
  const p = data.precautionary || { prevention: [], response: [], storage: [], disposal: [] };
  const precautionText = [
    p.prevention?.length ? '预防：' + p.prevention.join('；') : '',
    p.response?.length ? '事故响应：' + p.response.join('；') : '',
    p.storage?.length ? '安全储存：' + p.storage.join('；') : '',
    p.disposal?.length ? '废弃处置：' + p.disposal.join('；') : '',
  ]
    .filter(Boolean)
    .join(' ');
  const showQr = editable.showQrCode !== false;

  return (
    <div
      className={'label-sheet' + (forPrint ? ' label-sheet-print' : '')}
      style={{ width: widthMm + 'mm', height: heightMm + 'mm' }}
    >
      <div className="label-margin">
        <div className="label-frame" ref={frameRef}>
          <div
            className="label-content"
            ref={contentRef}
            style={
              fitScale !== 1
                ? {
                    transform: 'scale(' + fitScale + ')',
                    transformOrigin: 'top left',
                    width: 100 / fitScale + '%',
                  }
                : undefined
            }
          >
            {/* 4.2.1.1 名称 / 4.2.1.2 分子式 */}
            <div className="label-head">
              <div className="label-head-text">
                <div className="label-name-cn">
                  <Locked>{data.productName || '未登记化学品名称'}</Locked>
                </div>
                {data.productEnglishName && (
                  <div className="label-name-en">
                    <Locked>{data.productEnglishName}</Locked>
                  </div>
                )}
                {data.molecularFormula && (
                  <div className="label-formula">
                    <Locked>{data.molecularFormula}</Locked>
                  </div>
                )}
              </div>
              {/* 4.2.1.5 象形图（居标签右边，最多 2 个） */}
              <div className="label-pictograms">
                {(data.pictograms || []).map((pic) => (
                  <Tooltip key={pic.code} title={pic.code + ' ' + pic.name + '（受法规约束，不可修改）'}>
                    <img className="label-pictogram" src={pic.svgUrl} alt={pic.name} />
                  </Tooltip>
                ))}
              </div>
            </div>

            {/* 4.2.2 警示词（位于名称下方） */}
            {signal && (
              <div className={'label-signal label-signal-' + data.signalWord}>
                <Locked>{signal}</Locked>
              </div>
            )}

            {/* 4.2.3 危险性概述（居警示词下方） */}
            <div className="label-block">
              <span className="label-key">危险性概述</span>
              <span className="label-value">
                <Locked>
                  {(data.hazardStatements || []).length
                    ? (data.hazardStatements || []).join('；')
                    : '本档未登记危险性说明'}
                </Locked>
              </span>
            </div>

            {/* 4.2.4 安全措施 */}
            {precautionText && (
              <div className="label-block">
                <span className="label-key">防范措施</span>
                <span className="label-value">
                  <Locked>{precautionText}</Locked>
                </span>
              </div>
            )}

            {/* 4.2.5 灭火 */}
            {data.fireFighting?.suitable && (
              <div className="label-block">
                <span className="label-key">灭火</span>
                <span className="label-value">
                  <Locked>{data.fireFighting.suitable}</Locked>
                </span>
              </div>
            )}

            {/* 4.2.1.4 编号 */}
            {(data.unNumber || data.cnNumber) && (
              <div className="label-block">
                <span className="label-key">编号</span>
                <span className="label-value">
                  <Locked>
                    {[
                      // 源数据的危险货物编号可能已带 UN 前缀，避免出现「UN No. UN 1830」
                      data.unNumber
                        ? /^UN/i.test(data.unNumber.trim())
                          ? data.unNumber.trim()
                          : 'UN No. ' + data.unNumber
                        : '',
                      data.cnNumber ? 'CN No. ' + data.cnNumber : '',
                    ]
                      .filter(Boolean)
                      .join('　')}
                  </Locked>
                </span>
              </div>
            )}

            {/* 4.2.6 批号（可编辑区） */}
            <div className="label-block">
              <span className="label-key">批号</span>
              <span className="label-value label-editable">
                {editable.batchNo || '—'}　生产日期：{editable.productionDate || '—'}　班次：
                {editable.shift || '—'}
                {editable.containerNo ? '　容器编号：' + editable.containerNo : ''}
              </span>
            </div>

            {/* 企业附加说明（可编辑区，独立分区，不混入法规正文） */}
            {editable.extraNote && (
              <div className="label-extra-note">补充说明：{editable.extraNote}</div>
            )}

            {/* 4.2.8 / 4.2.9 生产企业与应急咨询 */}
            <div className="label-foot">
              <div className="label-supplier">
                <Locked>
                  {data.supplier?.name || '生产企业（待补录）'}
                  {data.supplier?.address ? '　' + data.supplier.address : '　地址（待补录）'}
                  {data.supplier?.zipCode ? '　' + data.supplier.zipCode : '　邮编（待补录）'}
                  {data.supplier?.phone ? '　' + data.supplier.phone : '　电话（待补录）'}
                </Locked>
              </div>
              <div className="label-emergency">
                <span className="label-key">应急咨询电话</span>
                <span className="label-value">
                  <Locked>{data.supplier?.emergencyPhone || '待补录'}</Locked>
                </span>
              </div>
              {/* 4.2.7 提示索取安全技术说明书 */}
              <div className="label-msds-prompt">
                <span>{data.msdsPrompt || '请向供应商索取安全技术说明书'}</span>
                {showQr && !data.msdsQrUrl && (
                  <span className="label-qr-tip">未配置二维码基址</span>
                )}
                {showQr && data.msdsQrUrl && (
                  <span className="label-qr-url">{data.msdsQrUrl}</span>
                )}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default LabelCanvas;
