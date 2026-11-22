<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <!-- 自定义导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="brand">
          <text class="brand-cn">安全智库</text>
          <text class="brand-en">SAFETY ARCHIVE · MSDS_CN</text>
        </view>
        <view class="nav-btn" @click="goSearch">
          <uni-icons type="search" color="#1C1B18" size="19"></uni-icons>
        </view>
      </view>
    </view>

    <view class="content-area" :style="{ paddingTop: (statusBarHeight + 96) + 'px' }">

      <!-- 档案信息板 -->
      <view class="plate">
        <text class="plate-k">COLLECTION · 档案编号</text>
        <text class="plate-v">MSDS_CN 第四版 · 已收录 {{ stats.total }} 份安全技术说明书</text>
      </view>

      <!-- 主标题 -->
      <view class="hero">
        <text class="hero-t">化学品安全</text>
        <text class="hero-t accent">数据档案</text>
        <text class="hero-lead">按名称、CAS 号或 UN 号检索档案，含 GHS 危险性分类、应急处置措施与法规依据条款。</text>
      </view>

      <!-- 检索入口 -->
      <view class="search-line" @click="goSearch">
        <uni-icons type="search" color="#8C8677" size="17"></uni-icons>
        <text class="ph">搜索化学品名称或 CAS 号</text>
        <view class="scan-btn" @click.stop="handleScan">
          <uni-icons type="scan" color="#1B4F8C" size="18"></uni-icons>
        </view>
      </view>

      <!-- 指标行：全部取自真实接口 -->
      <view class="metrics">
        <view class="metric">
          <text class="num">{{ stats.total }}</text>
          <text class="lab">文档总量</text>
        </view>
        <view class="metric">
          <text class="num">{{ stats.categories }}</text>
          <text class="lab">危险类别</text>
        </view>
        <view class="metric">
          <text class="num">{{ stats.notices }}</text>
          <text class="lab">通知公告</text>
        </view>
      </view>

      <!-- 常用功能 -->
      <view class="sec-head"><text class="t">常用功能</text><text class="l">QUICK ACCESS</text></view>
      <view class="acts">
        <view class="act" v-for="f in features" :key="f.name" @click="go(f.path)">
          <view class="act-ic">
            <uni-icons :type="f.icon" color="#1B4F8C" size="21"></uni-icons>
          </view>
          <text class="act-t">{{ f.name }}</text>
          <text class="act-d">{{ f.desc }}</text>
        </view>
      </view>

      <!-- 最近查阅 -->
      <view class="sec-head"><text class="t">最近查阅</text><text class="l">RECENT</text></view>
      <view v-if="recentList.length">
        <view class="entry" v-for="(item, index) in recentList" :key="index" @click="openDoc(item)">
          <text class="n">{{ pad(index + 1) }}</text>
          <view class="col">
            <text class="nm">{{ item.name }}</text>
            <text class="sub">CAS {{ item.cas || '未登记' }}</text>
          </view>
          <uni-icons type="arrowright" color="#C7BFA9" size="14" class="tail"></uni-icons>
        </view>
      </view>
      <view class="empty" v-else>暂无查阅记录</view>

      <!-- 通知公告 -->
      <view class="sec-head"><text class="t">通知公告</text><text class="l">NOTICE</text></view>
      <view v-if="noticeList.length">
        <view class="entry" v-for="n in noticeList" :key="n.noticeId" @click="openNotice(n)">
          <view class="col">
            <text class="nm small">{{ n.noticeTitle }}</text>
            <text class="sub">{{ n.noticeType || '公告' }} · {{ n.noticeTime || n.createTime || '' }}</text>
          </view>
          <uni-icons type="arrowright" color="#C7BFA9" size="14" class="tail"></uni-icons>
        </view>
      </view>
      <view class="empty" v-else>暂无公告</view>

      <view class="bottom-space"></view>
    </view>
  </view>
</template>

<script>
import { getToken } from '@/utils/auth'
import { listNotice } from '@/api/system/notice'
import { listMsds, listRegulatoryCategories } from '@/api/msds/msds'

export default {
  data() {
    return {
      statusBarHeight: 20,
      recentList: [],
      noticeList: [],
      stats: { total: 0, categories: 0, notices: 0 },
      features: [
        { name: '扫码查阅', desc: '扫描化学品二维码', icon: 'scan', path: '/pages/scan/index' },
        { name: '检索文档', desc: '按名称或 CAS 号查询', icon: 'search', path: '/pages/search/index' },
        { name: '我的收藏', desc: '已归档的收藏条目', icon: 'star-filled', path: '/pages/favorites/index' },
        { name: '查阅历史', desc: '历史浏览与扫码记录', icon: 'refresh-filled', path: '/pages/mine/history/index' }
      ]
    };
  },
  onLoad() {
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;
  },
  onShow() {
    if (!getToken()) {
      uni.reLaunch({ url: '/pages/login' });
      return;
    }
    this.loadData();
  },
  methods: {
    loadData() {
      // 文档总量与最近查阅：真实列表接口
      listMsds({ pageNum: 1, pageSize: 5 }).then(res => {
        const rows = (res && res.rows) || [];
        this.stats.total = (res && res.total) || rows.length;
        this.recentList = rows.map(item => ({
          id: item.id,
          name: item.productName,
          cas: item.casNumber
        }));
      }).catch(() => {});
      // 危险类别：真实监管分类接口
      listRegulatoryCategories({}).then(res => {
        const cats = (res && res.data) || [];
        this.stats.categories = Array.isArray(cats) ? cats.length : 0;
      }).catch(() => {});
      // 公告
      listNotice({ pageNum: 1, pageSize: 3 }).then(res => {
        const rows = (res && res.rows) || [];
        this.stats.notices = (res && res.total) || rows.length;
        this.noticeList = rows;
      }).catch(() => {});
    },
    go(path) {
      if (!path) return;
      uni.navigateTo({
        url: path,
        fail: () => uni.showToast({ title: '页面暂不可用', icon: 'none' })
      });
    },
    goSearch() {
      this.go('/pages/search/index');
    },
    openDoc(item) {
      this.go('/pages/document/detail?id=' + item.id);
    },
    openNotice(n) {
      this.go('/pages/common/notice/detail?noticeId=' + n.noticeId);
    },
    pad(n) {
      return n < 10 ? '0' + n : '' + n;
    },
    handleScan() {
      uni.scanCode({
        success: (res) => {
          uni.showLoading({ title: '解析中...' });
          setTimeout(() => {
            uni.hideLoading();
            uni.navigateTo({
              url: '/pages/document/detail?code=' + res.result,
              fail: () => uni.showToast({ title: '无法识别的二维码', icon: 'none' })
            });
          }, 500);
        },
        fail: () => {}
      });
    }
  }
};
</script>

<style lang="scss" scoped>
@import "@/static/scss/vars.scss";

.page-container {
  min-height: 100vh;
  position: relative;
  background-color: $paper;
}

/* 导航栏 */
.nav-bar {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  z-index: 100;
  background-color: rgba(245, 242, 234, 0.96);
  border-bottom: 1px solid $rule;
}
.nav-inner {
  height: 88rpx;
  padding: 0 30rpx;
  display: flex;
  align-items: center;
}
.brand { display: flex; flex-direction: column; }
.brand-cn {
  font-family: $serif;
  font-size: 38rpx;
  font-weight: 600;
  letter-spacing: 6rpx;
  color: $ink;
  line-height: 1.2;
}
.brand-en {
  font-family: $mono;
  font-size: 18rpx;
  letter-spacing: 2rpx;
  color: $blue;
  margin-top: 8rpx;
}
.nav-btn {
  margin-left: auto;
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid $rule-2;
  border-radius: $radius;
}

.content-area {
  position: relative;
  z-index: 1;
  padding: 0 30rpx;
}

/* 主标题 */
.hero { padding: 38rpx 0 6rpx; }
.hero-t {
  display: block;
  font-family: $serif;
  font-size: 58rpx;
  font-weight: 600;
  letter-spacing: 8rpx;
  line-height: 1.34;
  color: $ink;
}
.hero-t.accent { color: $blue; }
.hero-lead {
  display: block;
  margin-top: 18rpx;
  font-size: 26rpx;
  line-height: 1.9;
  color: $ink-2;
}

/* 检索入口 */
.search-line {
  display: flex;
  align-items: center;
  margin-top: 36rpx;
  padding: 22rpx 4rpx;
  border-bottom: 1px solid $ink;
}
.search-line .ph {
  flex: 1;
  margin-left: 12rpx;
  font-size: 27rpx;
  color: $ink-3;
}
.scan-btn {
  width: 60rpx;
  height: 60rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid $rule-2;
  border-radius: $radius;
}

/* 指标行 */
.metrics {
  display: flex;
  margin-top: 30rpx;
  padding-bottom: 26rpx;
  border-bottom: 1px solid $rule;
}
.metric { flex: 1; }
.metric + .metric {
  padding-left: 26rpx;
  border-left: 1px solid $rule;
}
.metric .num {
  display: block;
  font-family: $serif;
  font-size: 46rpx;
  font-weight: 600;
  color: $ink;
  line-height: 1.1;
}
.metric .lab {
  display: block;
  margin-top: 10rpx;
  font-size: 22rpx;
  letter-spacing: 1rpx;
  color: $ink-3;
}

/* 常用功能 */
.acts {
  display: grid;
  grid-template-columns: 1fr 1fr;
  border-top: 1px solid $rule;
  border-left: 1px solid $rule;
}
.act {
  padding: 24rpx 22rpx;
  border-right: 1px solid $rule;
  border-bottom: 1px solid $rule;
  background-color: $paper-2;
}
.act-ic { margin-bottom: 14rpx; }
.act-t {
  display: block;
  font-family: $serif;
  font-size: 30rpx;
  letter-spacing: 2rpx;
  color: $ink;
}
.act-d {
  display: block;
  margin-top: 8rpx;
  font-size: 21rpx;
  color: $ink-3;
}

.bottom-space { height: calc(140rpx + env(safe-area-inset-bottom)); }
</style>
