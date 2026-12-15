<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <!-- 自定义导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="brand">
          <text class="brand-cn">试剂簿</text>
          <text class="brand-en">REAGENT BOOK · SDS ARCHIVE</text>
        </view>
        <view class="nav-btn" @click="goMine">
          <uni-icons :type="isLogin ? 'person' : 'person-filled'" color="#1C1B18" size="19"></uni-icons>
        </view>
      </view>
    </view>

    <view class="content-area" :style="{ paddingTop: (statusBarHeight + 96) + 'px' }">

      <!-- 档案信息板 -->
      <view class="plate">
        <text class="plate-k">COLLECTION · 档案编号</text>
        <text class="plate-v">化学品安全技术说明书数据库 · 已收录 {{ stats.total }} 份</text>
      </view>

      <!-- 主标题 -->
      <view class="hero">
        <text class="hero-t">化学品安全</text>
        <text class="hero-t accent">数据档案</text>
        <text class="hero-lead">按名称、CAS 号或 UN 号检索档案，含 GHS 危险性分类、应急处置措施与法规依据条款。游客可免费查询 {{ guestFreeLimit }} 次，登录后解锁文档生成、标签、配伍与库位功能。</text>
      </view>

      <!-- 检索入口 -->
      <view class="search-box">
        <input
          v-model="keyword"
          type="text"
          class="search-input"
          placeholder="请输入 CAS 号、化学品名称查询"
          placeholder-class="search-ph"
          confirm-type="search"
          @confirm="onSearch"
        />
        <view class="search-go" @click="onSearch">
          <uni-icons type="search" color="#1B4F8C" size="19"></uni-icons>
        </view>
      </view>
      <view class="search-btn" @click="onSearch">
        <text class="search-btn-t">查询</text>
      </view>

      <!-- 查看全部：进入系统全部功能模块 -->
      <view class="see-all" @click="goAllDocs">
        <text class="see-all-t">查看全部</text>
        <uni-icons type="right" color="#1B4F8C" size="14"></uni-icons>
      </view>

      <!-- 监管分类快捷入口（数量全部来自真实接口） -->
      <view class="sec-head"><text class="t">监管分类</text><text class="l">CATEGORY</text></view>
      <view class="cat-grid" v-if="categoryCards.length">
        <view class="cat-card" v-for="cat in categoryCards" :key="cat.categoryCode" @click="goCategory(cat.categoryCode)">
          <view class="cat-bar" :style="{ backgroundColor: cat.color }"></view>
          <text class="cat-name">{{ cat.label }}</text>
          <text class="cat-count">{{ cat.count }}</text>
          <text class="cat-unit">份文档</text>
        </view>
      </view>
      <view class="empty" v-else>分类数据加载中…</view>

      <!-- 指标行：全部取自真实接口 -->
      <view class="metrics">
        <view class="metric">
          <text class="num">{{ stats.total }}</text>
          <text class="lab">文档总量</text>
        </view>
        <view class="metric">
          <text class="num">{{ stats.categoryCount }}</text>
          <text class="lab">危险类别</text>
        </view>
        <view class="metric">
          <text class="num">{{ stats.tagged }}</text>
          <text class="lab">名录命中</text>
        </view>
      </view>

      <!-- 常用功能（收藏与历史需登录） -->
      <view class="sec-head"><text class="t">常用功能</text><text class="l">QUICK ACCESS</text></view>
      <view class="acts">
        <view class="act" v-for="f in features" :key="f.name" @click="go(f)">
          <view class="act-ic">
            <uni-icons :type="f.icon" color="#1B4F8C" size="21"></uni-icons>
          </view>
          <text class="act-t">{{ f.name }}</text>
          <text class="act-d">{{ f.desc }}</text>
        </view>
      </view>

      <!-- 最近查阅（登录后显示） -->
      <block v-if="isLogin">
        <view class="sec-head"><text class="t">最近查阅</text><text class="l">RECENT</text></view>
        <view v-if="recentList.length">
          <view class="entry" v-for="(item, index) in recentList" :key="item.id" @click="openDoc(item)">
            <text class="n">{{ pad(index + 1) }}</text>
            <view class="col">
              <text class="nm">{{ item.name }}</text>
              <text class="sub">CAS {{ item.cas || '未登记' }}</text>
            </view>
            <uni-icons type="arrow-right" color="#C7BFA9" size="14" class="tail"></uni-icons>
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
            <uni-icons type="arrow-right" color="#C7BFA9" size="14" class="tail"></uni-icons>
          </view>
        </view>
        <view class="empty" v-else>暂无公告</view>
      </block>

      <view class="bottom-space"></view>
    </view>
  </view>
</template>

<script>
import { getToken } from '@/utils/auth'
import { requireLogin } from '@/utils/guard'
import { checkQueryQuota, getGuestFreeLimit } from '@/utils/quota'
import { listNotice } from '@/api/system/notice'
import { publicListMsds, publicListCategories, publicStatistics } from '@/api/msds/msds'
import config from '@/config'

// 标签页与后端分类代码的对应关系（「一般」= 未命中三部监管名录）
const CATEGORY_LABEL = {
  PRECURSOR: '易制毒',
  EXPLOSIVE: '易制爆',
  TOXIC: '剧毒',
  UNCLASSIFIED: '一般'
}

export default {
  data() {
    return {
      statusBarHeight: 20,
      keyword: '',
      guestFreeLimit: getGuestFreeLimit(),
      recentList: [],
      noticeList: [],
      isLogin: false,
      stats: { total: 0, categoryCount: 0, tagged: 0, unclassified: 0 },
      categoryCards: [],
      features: [
        { name: '扫码查阅', desc: '扫描化学品二维码', icon: 'scan', path: '/pages/scan/index', needLogin: false },
        { name: '我的收藏', desc: '已归档的收藏条目', icon: 'star-filled', path: '/pages/favorites/index', needLogin: true },
        { name: '查阅历史', desc: '历史浏览与扫码记录', icon: 'refresh-filled', path: '/pages/mine/history/index', needLogin: true },
        { name: '会员中心', desc: '订阅状态与续费', icon: 'medal-filled', path: '/pages/mine/member', needLogin: true }
      ].filter(item => item.path !== '/pages/mine/member' || config.appInfo.memberEnabled !== false)
    };
  },
  onLoad() {
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;
  },
  onShow() {
    this.isLogin = !!getToken();
    this.loadCategories();
    this.loadStatistics();
    if (this.isLogin) {
      this.loadRecent();
      this.loadNotices();
    }
  },
  methods: {
    loadStatistics() {
      publicStatistics().then(res => {
        const data = (res && res.data) || {};
        this.stats = {
          total: data.total || 0,
          categoryCount: data.categoryCount || 0,
          tagged: data.tagged || 0,
          unclassified: data.unclassified || 0
        };
      }).catch(() => {});
    },
    loadCategories() {
      publicListCategories({}).then(res => {
        const list = (res && res.data) || [];
        this.categoryCards = list
          .filter(item => CATEGORY_LABEL[item.categoryCode])
          .map(item => ({
            categoryCode: item.categoryCode,
            label: CATEGORY_LABEL[item.categoryCode],
            count: item.count || 0,
            color: item.color || '#1B4F8C'
          }));
      }).catch(() => {
        this.categoryCards = [];
      });
    },
    loadRecent() {
      publicListMsds({ pageNum: 1, pageSize: 5 }).then(res => {
        const rows = (res && res.rows) || [];
        this.recentList = rows.map(item => ({
          id: item.id,
          name: item.productName,
          cas: item.casNumber
        }));
      }).catch(() => {});
    },
    loadNotices() {
      listNotice({ pageNum: 1, pageSize: 3 }).then(res => {
        const rows = (res && res.rows) || [];
        this.noticeList = rows;
      }).catch(() => {});
    },
    onSearch() {
      if (!this.keyword.trim()) {
        uni.showToast({ title: '请输入 CAS 号或化学品名称', icon: 'none' });
        return;
      }
      // 游客免费查询配额：前 N 次放行，第 N+1 次引导登录
      if (!checkQueryQuota('查询档案')) return;
      uni.navigateTo({
        url: '/pages/msds/all?keyword=' + encodeURIComponent(this.keyword.trim())
      });
    },
    goAllDocs() {
      uni.navigateTo({ url: '/pages/msds/all' });
    },
    goCategory(code) {
      uni.navigateTo({ url: '/pages/msds/all?category=' + code });
    },
    goMine() {
      if (!requireLogin('查看个人中心')) return;
      uni.switchTab({ url: '/pages/mine/index' });
    },
    go(f) {
      if (f.needLogin && !requireLogin(f.name)) return;
      uni.navigateTo({
        url: f.path,
        fail: () => uni.showToast({ title: '页面暂不可用', icon: 'none' })
      });
    },
    openDoc(item) {
      uni.navigateTo({ url: '/pages/detail/index?id=' + item.id });
    },
    openNotice(n) {
      uni.navigateTo({ url: '/pages/common/notice/detail?noticeId=' + n.noticeId });
    },
    pad(n) {
      return n < 10 ? '0' + n : '' + n;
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
  color: $ink;
  line-height: 1.34;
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
.search-box {
  display: flex;
  align-items: center;
  margin-top: 36rpx;
  padding: 0 4rpx 0 20rpx;
  background-color: $paper-2;
  border: 1px solid $rule-2;
  border-radius: $radius;
}
.search-input {
  flex: 1;
  min-width: 0;
  height: 84rpx;
  font-size: 28rpx;
  color: $ink;
  background-color: transparent;
  border: none;
}
.search-ph { color: $ink-faint; }
.search-go {
  width: 72rpx;
  height: 84rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.search-btn {
  margin-top: 24rpx;
  height: 84rpx;
  background-color: $blue;
  border-radius: $radius;
  display: flex;
  align-items: center;
  justify-content: center;
}
.search-btn-t {
  font-family: $serif;
  font-size: 32rpx;
  letter-spacing: 8rpx;
  color: #FFFDF8;
}
.search-btn:active { opacity: 0.88; }

/* 查看全部 */
.see-all {
  margin-top: 28rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.see-all-t {
  font-family: $serif;
  font-size: 28rpx;
  letter-spacing: 4rpx;
  color: $blue;
  border-bottom: 1px solid $blue;
  padding-bottom: 4rpx;
}

/* 监管分类卡片 */
.cat-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  border-top: 1px solid $rule;
  border-left: 1px solid $rule;
}
.cat-card {
  position: relative;
  padding: 26rpx 22rpx 24rpx;
  border-right: 1px solid $rule;
  border-bottom: 1px solid $rule;
  background-color: $paper-2;
}
.cat-bar {
  width: 48rpx;
  height: 6rpx;
  margin-bottom: 16rpx;
}
.cat-name {
  display: block;
  font-family: $serif;
  font-size: 30rpx;
  letter-spacing: 2rpx;
  color: $ink;
}
.cat-count {
  display: block;
  margin-top: 10rpx;
  font-family: $serif;
  font-size: 44rpx;
  font-weight: 600;
  color: $blue;
  line-height: 1.1;
}
.cat-unit {
  display: block;
  margin-top: 6rpx;
  font-family: $mono;
  font-size: 19rpx;
  letter-spacing: 1rpx;
  color: $ink-3;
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
