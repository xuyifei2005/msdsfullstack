<template>
  <view class="page-container">
    <!-- 背景图片/效果 -->
    <view class="glass-bg"></view>

    <!-- 自定义导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-content">
        <view class="nav-left" @click="onBack">
          <uni-icons type="arrow-left" color="#007AFF" size="20"></uni-icons>
          <text class="back-text">返回</text>
        </view>
        <view class="nav-right">
          <uni-icons :type="isFavorited ? 'star-filled' : 'star'" :color="isFavorited ? '#ff9900' : '#666'" size="20" style="margin-right: 15px;" @click="toggleFavorite"></uni-icons>
          <uni-icons type="redo" color="#666" size="20"></uni-icons>
        </view>
      </view>
    </view>

    <!-- 占位符，防止内容被导航栏遮挡 -->
    <view :style="{ height: (44 + statusBarHeight) + 'px' }"></view>

    <!-- 主内容区域 -->
    <view class="content">
      <!-- 文档头部 -->
      <view class="document-header">
        <view class="document-title">{{ document.title }}</view>
        <view class="document-subtitle">CAS号: {{ document.cas }}</view>
        <view class="document-tags">
          <view class="document-tag" v-for="(tag, index) in document.tags" :key="index">
            {{ tag }}
          </view>
        </view>
        <view class="danger-indicator">
          <uni-icons type="info-filled" color="#FF3B30" size="24" style="margin-right: 8px;"></uni-icons>
          <view>
            <view class="danger-title">高危险性物质</view>
            <view class="danger-desc">处理时需要特殊防护措施</view>
          </view>
        </view>
      </view>

      <!-- 危险特性 -->
      <view class="document-section">
        <view class="section-title">
          <uni-icons type="info-filled" color="#007AFF" size="18" style="margin-right: 8px;"></uni-icons>
          <text>危险特性</text>
        </view>
        <view class="property-row" v-for="(item, index) in dangerProps" :key="index">
          <view class="property-name">{{ item.label }}</view>
          <view class="property-value">{{ item.value }}</view>
        </view>
      </view>

      <!-- 物理化学性质 -->
      <view class="document-section">
        <view class="section-title">
          <uni-icons type="info" color="#007AFF" size="18" style="margin-right: 8px;"></uni-icons>
          <text>物理化学性质</text>
        </view>
        <view class="property-row" v-for="(item, index) in physicalProps" :key="index">
          <view class="property-name">{{ item.label }}</view>
          <view class="property-value">{{ item.value }}</view>
        </view>
      </view>

      <!-- 安全措施 -->
      <view class="document-section">
        <view class="section-title">
          <uni-icons type="checkbox-filled" color="#007AFF" size="18" style="margin-right: 8px;"></uni-icons>
          <text>安全措施</text>
        </view>
        <view class="property-row" v-for="(item, index) in safetyProps" :key="index">
          <view class="property-name">{{ item.label }}</view>
          <view class="property-value">{{ item.value }}</view>
        </view>
      </view>

      <!-- 急救措施 -->
      <view class="document-section">
        <view class="section-title">
          <uni-icons type="plus-filled" color="#007AFF" size="18" style="margin-right: 8px;"></uni-icons>
          <text>急救措施</text>
        </view>
        <view class="property-row" v-for="(item, index) in firstAidProps" :key="index">
          <view class="property-name">{{ item.label }}</view>
          <view class="property-value">{{ item.value }}</view>
        </view>
      </view>

      <!-- 操作按钮 -->
      <view class="action-buttons">
        <button class="action-button primary-button" @click="downloadPdf">
          <uni-icons type="download" color="#fff" size="18" style="margin-right: 8px;"></uni-icons>
          <text>下载PDF</text>
        </button>
        <button class="action-button secondary-button" @click="printDoc">
          <uni-icons type="image" color="#1d1d1f" size="18" style="margin-right: 8px;"></uni-icons>
          <text>打印</text>
        </button>
      </view>
      
      <!-- 底部留白 -->
      <view class="safe-area-bottom"></view>
    </view>
  </view>
</template>

<script>
import { getMsds } from '@/api/msds/msds'

export default {
  data() {
    return {
      statusBarHeight: 20,
      isFavorited: false,
      document: {
        title: '',
        cas: '',
        tags: []
      },
      dangerProps: [],
      physicalProps: [],
      safetyProps: [],
      firstAidProps: []
    }
  },
  onLoad(options) {
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight;
    
    if (options.id) {
      this.getDetail(options.id);
    } else if (options.code) {
       // Handle scan code logic if needed, assume code is ID for now or implement lookup
       // For now, let's assume code is ID or implement a search by code later
       this.getDetail(options.code);
    }
  },
  methods: {
    getDetail(id) {
      getMsds(id).then(response => {
        const data = response.data;
        if (data) {
          this.document = {
            id: data.id,
            title: `${data.productName} (${data.productEnglishName || ''})`,
            cas: data.casNumber,
            tags: data.dangerousGoodsNumber ? ['危险货物'] : [] // Simple tag logic
          };
          
          this.checkFavoriteStatus();

          this.physicalProps = [
            { label: '分子式', value: data.molecularFormula || '-' },
            { label: '分子量', value: data.molecularWeight || '-' },
            { label: '外观', value: '-' } // Not in MsdsMain
          ];
          
          // Since other props are in other tables not yet fetched, keep them empty or basic
          this.dangerProps = [
             { label: 'UN编号', value: data.unNumber || '-' },
             { label: '危险货物编号', value: data.dangerousGoodsNumber || '-' }
          ];
          
          this.safetyProps = [
             { label: '推荐用途', value: data.recommendedUsage || '-' },
             { label: '限制用途', value: data.restrictedUsage || '-' }
          ];
          
           this.firstAidProps = [
             { label: '急救电话', value: data.emergencyPhone || '-' }
           ];
        }
      });
    },
    checkFavoriteStatus() {
      const favorites = uni.getStorageSync('MSDS_FAVORITES') || [];
      if (this.document.id) {
        this.isFavorited = favorites.some(item => item.id === this.document.id);
      }
    },
    onBack() {
      uni.navigateBack();
    },
    toggleFavorite() {
      let favorites = uni.getStorageSync('MSDS_FAVORITES') || [];
      if (this.isFavorited) {
        // Remove
        favorites = favorites.filter(item => item.id !== this.document.id);
        this.isFavorited = false;
        uni.showToast({ title: '已取消收藏', icon: 'none' });
      } else {
        // Add
        favorites.unshift({
          id: this.document.id,
          name: this.document.title.split(' (')[0], 
          englishName: this.document.title.split('(')[1]?.replace(')', '') || '',
          cas: this.document.cas,
          tags: this.document.tags,
          addTime: Date.now(),
          updateTime: new Date().toISOString().split('T')[0]
        });
        this.isFavorited = true;
        uni.showToast({ title: '已添加到收藏', icon: 'success' });
      }
      uni.setStorageSync('MSDS_FAVORITES', favorites);
    },
    downloadPdf() {
      uni.showToast({
        title: '开始下载PDF文件',
        icon: 'none'
      });
    },
    printDoc() {
      uni.showToast({
        title: '准备打印文档',
        icon: 'none'
      });
    }
  }
}
</script>

<style lang="scss" scoped>
@import "@/static/scss/bridge.scss";
.page-container {
  min-height: 100vh;
  background-color: #f5f5f7;
  position: relative;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
}

.glass-bg {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-image: url('https://images.unsplash.com/photo-1579546929518-9e396f3cc809?ixlib=rb-4.0.3&ixid=MnwxMjA3fDB8MHxleHBsb3JlLWZlZWR8MXx8fGVufDB8fHx8&w=1000&q=80');
  background-size: cover;
  background-position: center;
  opacity: 0.2;
  z-index: 0;
  filter: saturate(1.2) brightness(1.1);
  pointer-events: none;
  animation: subtle-move 30s infinite alternate ease-in-out;
}

@keyframes subtle-move {
  0% {
    background-position: 0% 0%;
    transform: scale(1.0);
  }
  100% {
    background-position: 100% 100%;
    transform: scale(1.1);
  }
}

.nav-bar {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  z-index: 100;
  background-color: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border-bottom: 1px solid rgba(0, 0, 0, 0.1);
}

.nav-content {
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
}

.nav-left {
  display: flex;
  align-items: center;
  .back-text {
    font-size: 16px;
    color: #007AFF;
    margin-left: 4px;
  }
}

.nav-right {
  display: flex;
  align-items: center;
}

.content {
  position: relative;
  z-index: 1;
  padding: 16px;
}

.document-header {
  background-color: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.document-title {
  font-size: 24px;
  font-weight: 700;
  color: #1d1d1f;
  margin-bottom: 8px;
}

.document-subtitle {
  font-size: 16px;
  color: #6e6e73;
  margin-bottom: 12px;
}

.document-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.document-tag {
  background-color: rgba(0, 122, 255, 0.1);
  color: #007AFF;
  padding: 4px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.danger-indicator {
  display: flex;
  align-items: center;
  margin-top: 12px;
  padding: 8px 12px;
  background-color: rgba(255, 59, 48, 0.1);
  border-radius: 8px;
}

.danger-title {
  font-weight: 600;
  color: #FF3B30;
  font-size: 14px;
}

.danger-desc {
  font-size: 12px;
  color: #666;
}

.document-section {
  background-color: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(5px);
  -webkit-backdrop-filter: blur(5px);
  border-radius: 12px;
  padding: 16px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
  transition: all 0.3s ease;
  
  &:active {
    transform: translateY(-2px);
    box-shadow: 0 4px 15px rgba(0, 0, 0, 0.08);
  }
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  color: #1d1d1f;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
}

.property-row {
  display: flex;
  margin-bottom: 8px;
  padding-bottom: 8px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.05);
  font-size: 14px;
}

.property-row:last-child {
  border-bottom: none;
  margin-bottom: 0;
  padding-bottom: 0;
}

.property-name {
  width: 40%;
  font-weight: 500;
  color: #6e6e73;
}

.property-value {
  width: 60%;
  color: #1d1d1f;
  word-break: break-all;
}

.action-buttons {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}

.action-button {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  height: 44px;
  border-radius: 10px;
  font-weight: 600;
  font-size: 14px;
  border: none;
  position: relative;
  overflow: hidden;
  
  &::after {
    content: '';
    position: absolute;
    top: 50%;
    left: 50%;
    width: 5px;
    height: 5px;
    background: rgba(255, 255, 255, 0.5);
    opacity: 0;
    border-radius: 100%;
    transform: scale(1, 1) translate(-50%);
    transform-origin: 50% 50%;
  }
  
  &:active::after {
    animation: ripple 0.6s ease-out;
  }
}

@keyframes ripple {
  0% {
    transform: scale(0, 0);
    opacity: 0.5;
  }
  100% {
    transform: scale(40, 40);
    opacity: 0;
  }
}

.primary-button {
  background-color: #007AFF;
  color: white;
  box-shadow: 0 2px 6px rgba(0, 122, 255, 0.3);
}

.secondary-button {
  background-color: rgba(255, 255, 255, 0.9);
  color: #1d1d1f;
  border: 1px solid rgba(0, 0, 0, 0.05);
}

.safe-area-bottom {
  height: 30px;
  height: constant(safe-area-inset-bottom);
  height: env(safe-area-inset-bottom);
}
</style>
