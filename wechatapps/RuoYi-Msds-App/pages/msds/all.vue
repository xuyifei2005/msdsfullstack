<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <!-- 自定义导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="onBack">
          <uni-icons type="arrow-left" color="#1C1B18" size="20"></uni-icons>
        </view>
        <view class="brand">
          <text class="brand-cn">试剂簿</text>
          <text class="brand-en">DOCUMENT LIBRARY</text>
        </view>
        <view class="nav-btn" v-if="memberEnabled" @click="goMember">
          <uni-icons type="medal-filled" color="#1C1B18" size="19"></uni-icons>
        </view>
      </view>
    </view>

    <view class="head-holder" :style="{ paddingTop: (statusBarHeight + 88) + 'px' }">
      <!-- 页内检索 -->
      <view class="search-box">
        <input
          v-model="keyword"
          type="text"
          class="search-input"
          placeholder="中文名 / 别名 / CAS NO"
          placeholder-class="search-ph"
          confirm-type="search"
          @confirm="onSearch"
        />
        <view class="search-go" @click="onSearch">
          <uni-icons type="search" color="#1B4F8C" size="18"></uni-icons>
        </view>
      </view>

      <!-- 监管分类标签页：数量全部来自真实接口 -->
      <scroll-view class="tab-scroll" scroll-x enable-flex>
        <view class="tab-list">
          <view
            class="tab"
            v-for="tab in tabs"
            :key="tab.categoryCode"
            :class="{ active: currentCategory === tab.categoryCode }"
            @click="onTabChange(tab.categoryCode)"
          >
            <text class="tab-t">{{ tab.label }}</text>
            <text class="tab-n">{{ tab.count }}</text>
          </view>
        </view>
      </scroll-view>
    </view>

    <!-- 配额提示条（未续费用户） -->
    <view class="quota-bar" v-if="showQuota">
      <view class="quota-txt">
        <text class="quota-line">{{ quota.message }}</text>
        <text class="quota-sub" v-if="resultTotal > list.length">当前共匹配 {{ resultTotal }} 份文档，已展示 {{ list.length }} 份</text>
      </view>
      <view class="quota-btn" @click="goRenew">{{ quota.member ? '会员中心' : '续费' }}</view>
    </view>

    <!-- 结果统计 -->
    <view class="result-line">
      <text class="result-t">{{ currentTabLabel }} · 共 {{ resultTotal }} 份文档</text>
      <text class="result-sub" v-if="memberEnabled && !quota.member">免费额度 {{ quota.shown || 0 }}/{{ quota.limit || 0 }} 条</text>
    </view>

    <!-- 文档列表 -->
    <view class="doc-list" v-if="list.length">
      <view class="doc-row" v-for="item in list" :key="item.id" @click="openDoc(item)">
        <view class="doc-main">
          <view class="doc-line">
            <text class="doc-name">{{ item.productName }}</text>
            <text class="doc-cas">{{ item.casNumber || '未登记' }}</text>
          </view>
          <text class="doc-alias" v-if="item.productAlias">{{ item.productAlias }}</text>
          <text class="doc-alias" v-else-if="item.productEnglishName">{{ item.productEnglishName }}</text>
          <view class="doc-tags" v-if="item.categoryNames || item.hazardCategory">
            <text class="doc-tag blue" v-if="item.categoryNames">{{ item.categoryNames }}</text>
            <text class="doc-tag red" v-if="item.hazardCategory">{{ item.hazardCategory }}</text>
          </view>
        </view>
        <uni-icons type="right" color="#C7BFA9" size="14" class="doc-tail"></uni-icons>
      </view>
    </view>

    <!-- 空态 -->
    <view class="empty" v-else-if="!loading">未找到匹配的 MSDS 文档</view>

    <!-- 底部：加载更多 / 续费引导 -->
    <view class="foot">
      <view class="foot-btn" v-if="memberEnabled && !quota.member && resultTotal > list.length" @click="goRenew">
        <text class="foot-t">免费用户仅可查看 {{ quota.limit || 3 }} 条，续费解锁全部 {{ resultTotal }} 条</text>
      </view>
      <view class="foot-btn" v-else-if="hasMore" @click="loadMore">
        <text class="foot-t">加载更多</text>
      </view>
      <text class="foot-tip" v-else-if="list.length">已显示全部匹配结果</text>
    </view>

    <view class="bottom-space"></view>
  </view>
</template>

<script>
import { publicListMsds, publicListCategories } from '@/api/msds/msds'
import { requireLogin } from '@/utils/guard'
import { checkQueryQuota } from '@/utils/quota'
import config from '@/config'

// 标签页与后端分类代码的对应关系（「一般」= 未命中三部监管名录）
const CATEGORY_LABEL = {
  ALL: '全部',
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
      currentCategory: 'ALL',
      tabs: [],
      list: [],
      resultTotal: 0,
      pageNum: 1,
      pageSize: 20,
      loading: false,
      // 会员入口总开关（config.appInfo.memberEnabled），首版提审为 false
      memberEnabled: config.appInfo.memberEnabled !== false,
      quota: { member: false, limit: 3, shown: 0, message: '', needLogin: true, needRenew: true }
    };
  },
  computed: {
    currentTabLabel() {
      const tab = this.tabs.find(t => t.categoryCode === this.currentCategory);
      return tab ? tab.label : '全部';
    },
    showQuota() {
      // 首版关闭会员体系时，整条配额营销条（含"续费"按钮）不展示
      return this.memberEnabled && !this.quota.member && !!this.quota.message;
    },
    hasMore() {
      return this.list.length < this.resultTotal;
    }
  },
  onLoad(options) {
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;

    if (options.keyword) {
      this.keyword = decodeURIComponent(options.keyword);
    }
    if (options.category && CATEGORY_LABEL[options.category]) {
      this.currentCategory = options.category;
    }
    this.loadTabs();
    this.loadList(true);
  },
  methods: {
    onBack() {
      uni.navigateBack();
    },
    /** 标签页数量：随关键词实时统计，全部来自真实接口 */
    loadTabs() {
      publicListCategories({ productName: this.keyword }).then(res => {
        const data = (res && res.data) || [];
        this.tabs = data
          .filter(item => CATEGORY_LABEL[item.categoryCode])
          .map(item => ({
            categoryCode: item.categoryCode,
            label: CATEGORY_LABEL[item.categoryCode],
            count: item.count || 0
          }));
      }).catch(() => {
        this.tabs = [];
      });
    },
    loadList(reset) {
      if (this.loading) return;
      this.loading = true;
      if (reset) {
        this.pageNum = 1;
        this.list = [];
      }
      const query = {
        pageNum: this.pageNum,
        pageSize: this.pageSize
      };
      if (this.keyword) {
        query.productName = this.keyword;
      }
      if (this.currentCategory && this.currentCategory !== 'ALL') {
        query.regulatoryCategory = this.currentCategory;
      }

      publicListMsds(query).then(res => {
        const rows = (res && res.rows) || [];
        this.resultTotal = (res && res.total) || 0;
        if (res && res.quota) {
          this.quota = res.quota;
        }
        this.list = reset ? rows : this.list.concat(rows);
        this.loading = false;
      }).catch(() => {
        this.loading = false;
      });
    },
    loadMore() {
      this.pageNum = this.pageNum + 1;
      this.loadList(false);
    },
    onTabChange(code) {
      if (this.currentCategory === code) return;
      this.currentCategory = code;
      this.loadTabs();
      this.loadList(true);
    },
    onSearch() {
      const value = this.keyword.trim();
      if (!value) return;
      // 页内重新输入关键词查询：游客前 N 次放行，第 N+1 次引导登录。
      // 注意 onLoad 带 keyword 进入的那次查询已在来源页计数，此处不重复计。
      if (!checkQueryQuota('检索文档')) return;
      this.keyword = value;
      this.loadTabs();
      this.loadList(true);
    },
    openDoc(item) {
      uni.navigateTo({ url: '/pages/detail/index?id=' + item.id });
    },
    goMember() {
      if (!requireLogin('查看会员中心')) return;
      uni.navigateTo({ url: '/pages/mine/member' });
    },
    goRenew() {
      if (!requireLogin('续费解锁全部结果')) return;
      uni.navigateTo({ url: '/pages/mine/member' });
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
  background-color: rgba(245, 242, 234, 0.97);
  border-bottom: 1px solid $rule;
}
.nav-inner {
  height: 88rpx;
  padding: 0 30rpx;
  display: flex;
  align-items: center;
}
.nav-back {
  width: 56rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  margin-right: 12rpx;
}
.brand { display: flex; flex-direction: column; }
.brand-cn {
  font-family: $serif;
  font-size: 34rpx;
  font-weight: 600;
  letter-spacing: 4rpx;
  color: $ink;
  line-height: 1.2;
}
.brand-en {
  font-family: $mono;
  font-size: 17rpx;
  letter-spacing: 2rpx;
  color: $blue;
  margin-top: 6rpx;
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

/* 检索 + 标签 */
.head-holder {
  position: sticky;
  top: 0;
  z-index: 90;
  padding: 20rpx 30rpx 0;
  background-color: $paper;
}
.search-box {
  display: flex;
  align-items: center;
  padding: 0 4rpx 0 20rpx;
  background-color: $paper-2;
  border: 1px solid $rule-2;
  border-radius: $radius;
}
.search-input {
  flex: 1;
  min-width: 0;
  height: 76rpx;
  font-size: 27rpx;
  color: $ink;
  background-color: transparent;
  border: none;
}
.search-ph { color: $ink-faint; }
.search-go {
  width: 68rpx;
  height: 76rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.tab-scroll {
  margin-top: 18rpx;
  white-space: nowrap;
  border-bottom: 1px solid $rule;
}
.tab-list { display: flex; flex-direction: row; }
.tab {
  flex-shrink: 0;
  padding: 16rpx 26rpx 18rpx;
  display: flex;
  align-items: baseline;
  border-bottom: 4rpx solid transparent;
}
.tab.active { border-bottom-color: $blue; }
.tab-t {
  font-family: $serif;
  font-size: 29rpx;
  letter-spacing: 2rpx;
  color: $ink-2;
}
.tab.active .tab-t { color: $blue; font-weight: 600; }
.tab-n {
  font-family: $mono;
  font-size: 19rpx;
  color: $ink-3;
  margin-left: 10rpx;
}
.tab.active .tab-n { color: $blue; }

/* 配额提示条 */
.quota-bar {
  margin: 20rpx 30rpx 0;
  padding: 20rpx 22rpx;
  background-color: rgba(178, 58, 50, 0.08);
  border: 1px solid rgba(178, 58, 50, 0.28);
  border-radius: $radius;
  display: flex;
  align-items: center;
}
.quota-txt { flex: 1; min-width: 0; }
.quota-line {
  display: block;
  font-size: 25rpx;
  line-height: 1.6;
  color: $red;
}
.quota-sub {
  display: block;
  margin-top: 8rpx;
  font-family: $mono;
  font-size: 19rpx;
  color: $ink-3;
}
.quota-btn {
  flex: 0 0 auto;
  margin-left: 18rpx;
  padding: 12rpx 22rpx;
  background-color: $red;
  border-radius: $radius;
  color: #FFFDF8;
  font-size: 24rpx;
  letter-spacing: 2rpx;
}

/* 结果统计 */
.result-line {
  margin: 22rpx 30rpx 6rpx;
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}
.result-t {
  font-family: $serif;
  font-size: 27rpx;
  letter-spacing: 2rpx;
  color: $ink;
}
.result-sub {
  font-family: $mono;
  font-size: 19rpx;
  color: $ink-3;
}

/* 文档列表 */
.doc-list {
  margin: 12rpx 30rpx 0;
  background-color: $paper-2;
  border: 1px solid $rule;
  border-radius: $radius;
}
.doc-row {
  display: flex;
  align-items: center;
  padding: 22rpx 20rpx;
  border-bottom: 1px solid $rule;
}
.doc-row:last-child { border-bottom: none; }
.doc-row:active { background-color: $paper-3; }
.doc-main { flex: 1; min-width: 0; }
.doc-line {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}
.doc-name {
  flex: 1;
  min-width: 0;
  font-family: $serif;
  font-size: 30rpx;
  letter-spacing: 1rpx;
  color: $ink;
}
.doc-cas {
  flex: 0 0 auto;
  margin-left: 16rpx;
  font-family: $mono;
  font-size: 21rpx;
  color: $ink-2;
}
.doc-alias {
  display: block;
  margin-top: 8rpx;
  font-size: 22rpx;
  color: $ink-3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.doc-tags {
  display: flex;
  flex-wrap: wrap;
  margin-top: 12rpx;
}
.doc-tag {
  font-family: $mono;
  font-size: 19rpx;
  padding: 2rpx 10rpx;
  border-radius: $radius;
  margin-right: 10rpx;
  border: 1px solid transparent;
}
.doc-tag.blue {
  color: $blue;
  border-color: rgba(27, 79, 140, 0.35);
  background-color: $blue-08;
}
.doc-tag.red {
  color: $red;
  border-color: rgba(178, 58, 50, 0.35);
  background-color: $red-10;
}
.doc-tail { flex: 0 0 auto; margin-left: 12rpx; }

/* 底部 */
.foot {
  margin: 26rpx 30rpx 0;
}
.foot-btn {
  padding: 22rpx 0;
  text-align: center;
  border: 1px solid $rule-2;
  border-radius: $radius;
  background-color: $paper-2;
}
.foot-t {
  font-size: 25rpx;
  letter-spacing: 2rpx;
  color: $blue;
}
.foot-tip {
  display: block;
  text-align: center;
  font-family: $mono;
  font-size: 20rpx;
  color: $ink-3;
}

.bottom-space { height: calc(60rpx + env(safe-area-inset-bottom)); }
</style>
