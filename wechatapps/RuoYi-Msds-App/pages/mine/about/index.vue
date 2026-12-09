<template>
  <view class="about-container">
    <!-- Custom Navbar -->
    <u-navbar
      title="关于我们"
      :autoBack="true"
      placeholder
      bgColor="transparent"
      leftIconColor="#1C1B18"
      titleStyle="color: #1C1B18; font-weight: 600;"
    ></u-navbar>

    <view class="content-wrapper">
      <view class="header-section">
        <image class="logo" src="/static/logo200.png" mode="widthFix"></image>
        <view class="app-name">试剂簿</view>
        <view class="app-version">Version {{version}}</view>
      </view>

      <!-- 静态产品简介：后端「关于我们」未对游客开放时页面仍完整 -->
      <view class="glass-card intro-card">
        <view class="intro-title">产品简介</view>
        <view class="intro-text">试剂簿是化学品安全技术说明书（SDS/MSDS）查询与化学品标签预览工具，支持按品名、CAS 号检索理化特性、危害分类与储运信息，并可预览 GHS 标签版式供打印前核对。资料仅供参考，不提供化学品交易。</view>
      </view>

      <view class="glass-card" v-if="aboutList.length > 0">
        <u-cell-group :border="false">
          <u-cell
            v-for="(item, index) in aboutList"
            :key="index"
            :title="item.title"
            isLink
            :url="'/pages/mine/about/detail?id=' + item.id"
            @click="handleAboutClick(item)"
            icon="file-text"
            :iconStyle="{color: '#1B4F8C', fontSize: '20px'}"
          ></u-cell>
        </u-cell-group>
      </view>

      <view class="glass-card" style="margin-top: 20rpx;">
        <u-cell-group :border="false">
          <u-cell
            title="版本信息"
            :value="'v' + version"
            icon="info-circle"
            :iconStyle="{color: '#1B4F8C', fontSize: '20px'}"
          ></u-cell>
          <u-cell
            title="官方网站"
            :value="url"
            :isLink="true"
            icon="globe"
            :iconStyle="{color: '#1B4F8C', fontSize: '20px'}"
            @click="openLink"
          ></u-cell>
        </u-cell-group>
      </view>

      <view class="copyright">
        <view>Copyright © 2026 试剂簿 · aqzk.cn</view>
        <view>化学品安全信息查询工具 · 资料仅供参考</view>
      </view>
    </view>
  </view>
</template>

<script>
  import { listAbout } from "@/api/system/about";

  export default {
    data() {
      return {
        url: getApp().globalData.config.appInfo.site_url,
        version: getApp().globalData.config.appInfo.version,
        aboutList: []
      }
    },
    onLoad() {
      this.getList();
    },
    methods: {
      getList() {
        listAbout().then(response => {
          this.aboutList = (response && response.rows) || [];
        }).catch(() => {
          // 游客 401 / 网络异常时隐藏动态卡片，静态简介与版本信息仍完整
          this.aboutList = [];
        });
      },
      handleAboutClick(item) {
        uni.setStorageSync('currentAbout', item);
        this.$tab.navigateTo('/pages/mine/about/detail');
      },
      openLink() {
        uni.setClipboardData({
          data: this.url,
          success: () => {
            uni.$u.toast('网址已复制');
          }
        });
      }
    }
  }
</script>

<style lang="scss" scoped>
@import "@/static/scss/bridge.scss";
  page {
    background-color: #F2EFE7;
  }

  .about-container {
    position: relative;
    min-height: 100vh;
    background-color: #F2EFE7;
  }

  .content-wrapper {
    position: relative;
    z-index: 1;
    padding: 20rpx;
  }
  
  .header-section {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 60rpx 0;
    
    .logo {
      width: 160rpx;
      height: 160rpx;
      border-radius: 30rpx;
      margin-bottom: 20rpx;
      box-shadow: 0 8rpx 24rpx rgba(0,0,0,0.1);
    }
    
    .app-name {
      font-family: serif;
      font-size: 40rpx;
      font-weight: 600;
      letter-spacing: 4rpx;
      color: #1C1B18;
      margin-bottom: 10rpx;
    }

    .app-version {
      font-size: 26rpx;
      color: #8C8677;
    }
  }

  .intro-card {
    padding: 28rpx 30rpx;
    margin-bottom: 20rpx;
  }

  .intro-title {
    font-size: 28rpx;
    font-weight: 600;
    color: #1C1B18;
    margin-bottom: 14rpx;
  }

  .intro-text {
    font-size: 25rpx;
    line-height: 1.7;
    color: #4A463D;
  }

  .glass-card {
    background: #FFFDF8;
    border-radius: 16rpx;
    border: 1rpx solid #D8D1BF;
    overflow: hidden;
  }

  .copyright {
    margin-top: 60rpx;
    text-align: center;
    color: #8C8677;
    font-size: 24rpx;
    line-height: 1.8;
    padding-bottom: 40rpx;
  }
</style>
