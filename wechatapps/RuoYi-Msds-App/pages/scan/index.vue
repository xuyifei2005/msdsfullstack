<template>
  <view class="scan-page">
    <!-- 自定义导航栏 -->
    <u-navbar
      title="扫码查阅"
      :autoBack="true"
      bgColor="transparent"
      :titleStyle="{color: '#FFFFFF'}"
      leftIconColor="#FFFFFF"
      :fixed="true"
      :placeholder="false"
    >
      <view slot="right" class="nav-right" @click="showMenu">
        <uni-icons type="more-filled" color="#FFFFFF" size="24"></uni-icons>
      </view>
    </u-navbar>

    <!-- 相机组件 -->
    <camera 
      v-if="!showResult"
      device-position="back" 
      :flash="flashOn ? 'on' : 'off'" 
      mode="scanCode"
      @scancode="handleScanCode"
      @error="handleCameraError"
      class="camera-view"
    >
      <!-- 覆盖层 -->
      <cover-view class="scan-overlay">
        <!-- 顶部按钮 -->
        <cover-view class="top-controls">
           <cover-view class="control-btn" @click="toggleHistory">
             <cover-view class="btn-text">🕒</cover-view>
           </cover-view>
           <cover-view class="control-btn" @click="toggleFlash">
             <cover-view class="btn-text" :style="{color: flashOn ? '#1aad19' : '#fff'}">⚡</cover-view>
           </cover-view>
        </cover-view>
        
        <!-- 扫描框 -->
        <cover-view class="scan-area">
           <cover-view class="scan-frame">
             <cover-view class="corner top-left"></cover-view>
             <cover-view class="corner top-right"></cover-view>
             <cover-view class="corner bottom-left"></cover-view>
             <cover-view class="corner bottom-right"></cover-view>
             <cover-view class="scan-line"></cover-view>
           </cover-view>
        </cover-view>

        <!-- 提示文案 -->
        <cover-view class="scan-tips">
           <cover-view class="tip-title">将二维码放入框内</cover-view>
           <cover-view class="tip-desc">对准化学品标签上的二维码即可快速查看信息</cover-view>
        </cover-view>

        <!-- 底部操作栏 -->
        <cover-view class="bottom-actions">
           <cover-view class="action-item" @click="chooseImage">
              <cover-view class="action-icon-circle">🖼️</cover-view>
           </cover-view>
           <cover-view class="action-item center" @click="manualTrigger">
              <cover-view class="action-icon-big">📷</cover-view>
           </cover-view>
           <cover-view class="action-item" @click="manualInput">
              <cover-view class="action-icon-circle">⌨️</cover-view>
           </cover-view>
        </cover-view>
      </cover-view>
    </camera>

    <!-- 扫描结果弹窗 (当有结果时显示，相机隐藏或被覆盖) -->
    <view class="result-container" v-if="showResult">
        <!-- 模糊背景或黑色背景 -->
        <view class="result-mask" @click="closeResult"></view>
        
        <view class="result-card">
            <view class="result-header">
                <text class="result-title">扫描结果</text>
                <view class="close-btn" @click="closeResult">
                    <uni-icons type="closeempty" size="20" color="#666"></uni-icons>
                </view>
            </view>
            
            <view class="chemical-info" v-if="scanData">
                <view class="chem-name">{{ scanData.name }}</view>
                <view class="chem-name-en">{{ scanData.nameEn }}</view>
                
                <view class="tags-row">
                    <view class="tag">CAS: {{ scanData.cas }}</view>
                    <view class="tag">分子式: {{ scanData.formula }}</view>
                    <view class="tag danger" v-if="scanData.isDanger">易燃</view>
                </view>
                
                <view class="info-details">
                    <view class="detail-row">供应商: {{ scanData.supplier }}</view>
                    <view class="detail-row">更新时间: {{ scanData.updateTime }}</view>
                </view>
                
                <view class="card-actions">
                    <button class="btn secondary" @click="toggleCollect">
                        <uni-icons :type="isCollected ? 'heart-filled' : 'heart'" :color="isCollected ? '#ff4757' : '#666'" size="16"></uni-icons>
                        <text>{{ isCollected ? '已收藏' : '收藏' }}</text>
                    </button>
                    <button class="btn primary" @click="viewDetail">
                        <uni-icons type="eye" color="#fff" size="16"></uni-icons>
                        <text>查看详情</text>
                    </button>
                </view>
            </view>
            
            <view class="no-data" v-else>
                <text>未查询到相关化学品信息</text>
                <button class="btn primary" @click="closeResult" style="margin-top: 20rpx;">重新扫描</button>
            </view>
        </view>
    </view>

  </view>
</template>

<script>
import { publicListMsds } from '@/api/msds/msds'

export default {
  data() {
    return {
      flashOn: false,
      showResult: false,
      scanData: null,
      isCollected: false,
      lastScanTime: 0
    };
  },
  methods: {
    handleCameraError(e) {
        uni.showToast({
            title: '摄像头启动失败',
            icon: 'none'
        });
    },
    toggleFlash() {
      this.flashOn = !this.flashOn;
    },
    toggleHistory() {
      uni.navigateTo({
        url: '/pages/search/index'
      });
    },
    showMenu() {
      uni.showActionSheet({
          itemList: ['使用帮助', '意见反馈'],
          success: (res) => {
              if (res.tapIndex === 0) {
                uni.showModal({
                  title: '扫码查阅帮助',
                  content: '将化学品标签上的二维码对准扫描框即可查询；也可点底部相册按钮识别二维码，或点键盘按钮按名称/CAS号搜索。扫码结果仅供参考，完整安全信息请进入详情查看。',
                  showCancel: false,
                  confirmText: '知道了'
                });
              } else if (res.tapIndex === 1) {
                uni.navigateTo({ url: '/pages/mine/feedback/index' });
              }
          }
      });
    },
    // 扫码回调
    handleScanCode(e) {
        const now = Date.now();
        if (now - this.lastScanTime < 2000) return; // 防抖
        this.lastScanTime = now;
        
        this.processScanResult(e.result);
    },
    // 处理扫码结果
    async processScanResult(result) {
        // 震动反馈
        uni.vibrateShort();
        
        // API请求
        uni.showLoading({ title: '查询中...' });
        
        try {
            // 扫码内容兼容三种形态：①纯 CAS 号；②旧版详情二维码 MSDS:id|CAS；③后端标签二维码 URL（含 /detail/id 或 id=）
            const raw = String(result || '').trim();
            const casMatch = raw.match(/\d{1,7}-\d{2}-\d/);
            const idMatch = raw.match(/(?:MSDS:|\/detail\/|[?&]id=)(\d+)/i);

            // 含化学品 ID 的二维码直接进详情页，避免把整段 URL/文本当名称搜索
            if (idMatch && !casMatch) {
                uni.hideLoading();
                uni.navigateTo({ url: '/pages/detail/index?id=' + idMatch[1] });
                return;
            }

            const query = {};
            if (casMatch) {
                query.casNumber = casMatch[0];
            } else {
                query.productName = raw;
            }

            const res = await publicListMsds(query);
            uni.hideLoading();

            if (res.rows && res.rows.length > 0) {
                const data = res.rows[0];
                this.scanData = {
                    name: data.productName,
                    nameEn: data.productEnglishName || '-',
                    cas: data.casNumber || '-',
                    formula: '-', // 列表接口通常不包含成分信息，此处暂置为空，详情页会加载
                    isDanger: data.riskLevel && data.riskLevel !== '无' && data.riskLevel !== '低',
                    supplier: data.supplierName || '未知供应商',
                    updateTime: data.updateTime || data.createTime || '-',
                    id: data.id
                };

                // 收藏状态与本地收藏夹保持一致
                const favorites = uni.getStorageSync('MSDS_FAVORITES') || [];
                this.isCollected = favorites.some(f => String(f.id) === String(data.id));

                // 存入浏览历史（与详情页同一存储键，供「我的-浏览历史」读取）
                this.addToHistory(this.scanData);

                this.showResult = true;
            } else {
                this.scanData = null;
                uni.showToast({ title: '未找到相关化学品', icon: 'none' });
                // 可以选择不显示弹窗，或者显示"未找到"的弹窗
                this.showResult = true;
            }
        } catch (e) {
            uni.hideLoading();
            uni.showToast({ title: '查询失败，请重试', icon: 'none' });
            console.error(e);
        }
    },
    addToHistory(item) {
        try {
            const list = uni.getStorageSync('MSDS_HISTORY') || [];
            const now = new Date();
            const pad = n => String(n).padStart(2, '0');
            const date = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
            const time = `${pad(now.getHours())}:${pad(now.getMinutes())}`;
            const idx = list.findIndex(h => String(h.id) === String(item.id));
            const prevCount = idx > -1 ? (list[idx].count || 1) : 0;
            const record = {
                id: item.id,
                title: `${item.name || '未命名化学品'}${item.cas && item.cas !== '-' ? ' [' + item.cas + ']' : ''}`,
                subtitle: item.nameEn && item.nameEn !== '-' ? item.nameEn : '',
                type: 'msds',
                tags: [],
                time: time,
                date: date,
                count: prevCount + 1,
                isFavorite: this.isCollected
            };
            if (idx > -1) list.splice(idx, 1);
            list.unshift(record);
            uni.setStorageSync('MSDS_HISTORY', list.slice(0, 50));
        } catch (e) {
            console.error('Save history failed', e);
        }
    },
    // 中间大按钮：调起微信扫码（真实扫码，不再使用模拟数据）
    manualTrigger() {
        uni.scanCode({
            onlyFromCamera: true,
            scanType: ['qrCode', 'barCode'],
            success: (scanRes) => {
                this.processScanResult(scanRes.result);
            },
            fail: () => {}
        });
    },
    // 相册选择
    chooseImage() {
      uni.chooseImage({
        count: 1,
        sourceType: ['album'],
        success: (res) => {
          uni.scanCode({
              scanType: ['qrCode', 'barCode'],
              path: res.tempFilePaths[0],
              success: (scanRes) => {
                  this.processScanResult(scanRes.result);
              },
              fail: () => {
                  uni.showToast({ title: '未识别到二维码', icon: 'none' });
              }
          });
        },
      });
    },
    // 手动输入
    manualInput() {
      uni.navigateTo({
          url: '/pages/search/index'
      });
    },
    closeResult() {
        this.showResult = false;
        this.scanData = null;
    },
    toggleCollect() {
        if (!this.scanData || !this.scanData.id) return;
        const favorites = uni.getStorageSync('MSDS_FAVORITES') || [];
        const idx = favorites.findIndex(f => String(f.id) === String(this.scanData.id));
        if (idx > -1) {
            favorites.splice(idx, 1);
            this.isCollected = false;
            uni.showToast({ title: '已取消收藏', icon: 'none' });
        } else {
            favorites.unshift({
                id: this.scanData.id,
                name: this.scanData.name,
                englishName: this.scanData.nameEn && this.scanData.nameEn !== '-' ? this.scanData.nameEn : '',
                cas: this.scanData.cas && this.scanData.cas !== '-' ? this.scanData.cas : '',
                tags: [],
                addTime: Date.now()
            });
            this.isCollected = true;
            uni.showToast({ title: '已收藏', icon: 'success' });
        }
        uni.setStorageSync('MSDS_FAVORITES', favorites);
    },
    viewDetail() {
        if (this.scanData && this.scanData.id) {
            uni.navigateTo({
                url: `/pages/detail/index?id=${this.scanData.id}`
            });
        }
    }
  }
};
</script>

<style lang="scss" scoped>
@import "@/static/scss/bridge.scss";
.scan-page {
  width: 100vw;
  height: 100vh;
  background-color: #000;
  position: relative;
}

.camera-view {
    width: 100%;
    height: 100vh;
    position: absolute;
    top: 0;
    left: 0;
}

.scan-overlay {
    width: 100%;
    height: 100%;
    position: relative;
    display: flex;
    flex-direction: column;
    justify-content: center;
    align-items: center;
}

.top-controls {
    position: absolute;
    top: 180rpx; /* 避开导航栏 */
    width: 100%;
    padding: 0 40rpx;
    display: flex;
    justify-content: space-between;
    box-sizing: border-box;
    z-index: 10;
}

.control-btn {
    width: 80rpx;
    height: 80rpx;
    background: rgba(0,0,0,0.4);
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    border: 1px solid rgba(255,255,255,0.2);
}

.btn-text {
    font-size: 40rpx;
    color: #fff;
    line-height: 80rpx;
    text-align: center;
}

.scan-area {
    width: 500rpx;
    height: 500rpx;
    position: relative;
}

.scan-frame {
    width: 100%;
    height: 100%;
    border: 1px solid rgba(255,255,255,0.3);
    position: relative;
}

.corner {
    position: absolute;
    width: 40rpx;
    height: 40rpx;
    border: 6rpx solid #1aad19;
}

.top-left { top: -2rpx; left: -2rpx; border-right: none; border-bottom: none; }
.top-right { top: -2rpx; right: -2rpx; border-left: none; border-bottom: none; }
.bottom-left { bottom: -2rpx; left: -2rpx; border-right: none; border-top: none; }
.bottom-right { bottom: -2rpx; right: -2rpx; border-left: none; border-top: none; }

.scan-line {
    position: absolute;
    width: 100%;
    height: 2rpx;
    background: #1aad19;
    top: 0;
    animation: scanMove 2s infinite linear;
    box-shadow: 0 0 4px #1aad19;
}

/* cover-view animation support is limited, but basic keyframes often work in modern MP */
@keyframes scanMove {
    0% { top: 0; opacity: 0.6; }
    50% { opacity: 1; }
    100% { top: 100%; opacity: 0.6; }
}

.scan-tips {
    margin-top: 60rpx;
    text-align: center;
}

.tip-title {
    font-size: 36rpx;
    color: #fff;
    font-weight: bold;
    margin-bottom: 16rpx;
    text-align: center;
}

.tip-desc {
    font-size: 28rpx;
    color: #ccc;
    text-align: center;
    white-space: pre-wrap;
}

.bottom-actions {
    position: absolute;
    bottom: 80rpx;
    width: 100%;
    display: flex;
    justify-content: space-around;
    align-items: center;
    padding: 0 60rpx;
    box-sizing: border-box;
}

.action-item {
    display: flex;
    flex-direction: column;
    align-items: center;
}

.action-icon-circle {
    width: 100rpx;
    height: 100rpx;
    background: rgba(255,255,255,0.2);
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 50rpx;
    color: #fff;
}

.action-icon-big {
    width: 140rpx;
    height: 140rpx;
    background: #1aad19;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 70rpx;
    color: #fff;
    border: 8rpx solid rgba(255,255,255,0.3);
}

/* Result Popup Styles */
.result-container {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    z-index: 100;
    display: flex;
    flex-direction: column;
    justify-content: flex-end;
}

.result-mask {
    position: absolute;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    background: rgba(0,0,0,0.7);
}

.result-card {
    background: #fff;
    border-radius: 24rpx 24rpx 0 0;
    padding: 32rpx;
    position: relative;
    z-index: 101;
    animation: slideUp 0.3s ease-out;
}

@keyframes slideUp {
    from { transform: translateY(100%); }
    to { transform: translateY(0); }
}

.result-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 32rpx;
}

.result-title {
    font-size: 36rpx;
    font-weight: bold;
    color: #333;
}

.close-btn {
    width: 60rpx;
    height: 60rpx;
    background: #f3f4f6;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
}

.chemical-info {
    background: #f9fafb;
    border-radius: 16rpx;
    padding: 24rpx;
}

.chem-name {
    font-size: 32rpx;
    font-weight: bold;
    color: #1f2937;
    margin-bottom: 8rpx;
}

.chem-name-en {
    font-size: 28rpx;
    color: #6b7280;
    margin-bottom: 20rpx;
}

.tags-row {
    display: flex;
    flex-wrap: wrap;
    gap: 16rpx;
    margin-bottom: 24rpx;
}

.tag {
    background: #e5e7eb;
    color: #374151;
    padding: 4rpx 16rpx;
    border-radius: 8rpx;
    font-size: 24rpx;
}

.tag.danger {
    background: #fee2e2;
    color: #ef4444;
}

.info-details {
    font-size: 26rpx;
    color: #4b5563;
    margin-bottom: 32rpx;
}

.detail-row {
    margin-bottom: 8rpx;
}

.card-actions {
    display: flex;
    gap: 24rpx;
}

.btn {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: center;
    height: 88rpx;
    border-radius: 12rpx;
    font-size: 28rpx;
    border: none;
    gap: 10rpx;
}

.btn.secondary {
    background: #f3f4f6;
    color: #374151;
}

.btn.primary {
    background: #1aad19;
    color: #fff;
}

.no-data {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 40rpx 0;
    color: #6b7280;
}
</style>
