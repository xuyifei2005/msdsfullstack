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
          <text class="brand-cn">会员中心</text>
          <text class="brand-en">MEMBERSHIP</text>
        </view>
      </view>
    </view>

    <view class="content-area" :style="{ paddingTop: (statusBarHeight + 96) + 'px' }">

      <!-- 状态卡 -->
      <view class="pass-card">
        <view class="hd">
          <text class="t">{{ member ? '有效会员' : '免费用户' }}</text>
          <text class="e">{{ planCode || 'FREE' }}</text>
        </view>
        <view class="bd">
          <view class="ledger">
            <text class="k">当前套餐</text>
            <text class="v" :class="{ blank: !planName }">{{ planName || '免费版' }}</text>
          </view>
          <view class="ledger">
            <text class="k">订阅状态</text>
            <text class="v" :class="{ blank: !statusText }">{{ statusText || '未订阅' }}</text>
          </view>
          <view class="ledger">
            <text class="k">到期时间</text>
            <text class="v" :class="{ blank: !expireTime }">{{ expireTime || '未开通' }}</text>
          </view>
          <view class="ledger">
            <text class="k">剩余天数</text>
            <text class="v" :class="{ blank: !member }">{{ member ? remainDays + ' 天' : '—' }}</text>
          </view>
          <view class="ledger">
            <text class="k">单次可见</text>
            <text class="v">{{ limitText }}</text>
          </view>
        </view>
      </view>

      <!-- 说明 -->
      <view class="sec-head"><text class="t">配额说明</text><text class="l">QUOTA</text></view>
      <view class="notice-box">
        <text class="notice-t">{{ quotaText }}</text>
        <text class="notice-s">免费用户与游客单次检索最多查看 {{ freeLimitText }} 条结果；订阅有效后自动解锁全部 {{ stats.total }} 份文档的检索与下载。</text>
      </view>

      <!-- 统计 -->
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
          <text class="num">{{ renewCount }}</text>
          <text class="lab">续费次数</text>
        </view>
      </view>

      <!-- 续费入口 -->
      <view class="sec-head"><text class="t">续费开通</text><text class="l">RENEW</text></view>
      <view class="plate">
        <text class="plate-k">SELF-SERVICE · 办理方式</text>
        <text class="plate-v">可在手机端自助开通或续费，微信支付完成后权益立即生效；未到期的会员，续费时长在原到期时间上顺延。</text>
      </view>
      <view class="btn-ink renew-btn" @click="onRenew">开通 / 续费会员</view>
      <view class="btn-line renew-btn contact-btn" @click="onContact">联系管理员代为办理</view>

      <view class="bottom-space"></view>
    </view>
  </view>
</template>

<script>
import { getMySubscription, publicStatistics } from '@/api/msds/msds'
import config from '@/config'

export default {
  data() {
    return {
      statusBarHeight: 20,
      // 首版会员入口关闭时，直达本页也立即跳回（config.appInfo.memberEnabled）
      memberDisabled: false,
      member: false,
      planCode: '',
      planName: '',
      status: '',
      expireTime: '',
      remainDays: 0,
      renewCount: 0,
      limit: 3,
      quotaText: '',
      stats: { total: 0, categoryCount: 0 }
    };
  },
  computed: {
    statusText() {
      const map = { ACTIVE: '有效', EXPIRED: '已过期', CANCELLED: '已取消', FREE: '免费版', GUEST: '游客' };
      return map[this.status] || this.status;
    },
    limitText() {
      return this.limit === null ? '不限' : this.limit + ' 条';
    },
    /** 说明文案里的免费额度（会员为不限量，这里按免费档位说明） */
    freeLimitText() {
      return this.limit === null ? 3 : this.limit;
    }
  },
  onLoad() {
    if (config.appInfo.memberEnabled === false) {
      this.memberDisabled = true;
      uni.showToast({ title: '会员服务暂未开放', icon: 'none' });
      setTimeout(() => uni.reLaunch({ url: '/pages/index' }), 400);
      return;
    }
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;
  },
  onShow() {
    if (this.memberDisabled) return;
    this.loadSubscription();
    this.loadStatistics();
  },
  methods: {
    onBack() {
      uni.navigateBack();
    },
    loadSubscription() {
      getMySubscription().then(res => {
        const data = (res && res.data) || {};
        this.member = !!data.member;
        this.planCode = data.planCode || '';
        this.planName = data.planName || '';
        this.status = data.status || '';
        this.expireTime = data.expireTime || '';
        this.remainDays = data.remainDays || 0;
        this.renewCount = data.renewCount || 0;
        // limit 为 null 表示会员不限量
        this.limit = data.limit === undefined ? 3 : data.limit;
        this.quotaText = data.message || (this.member ? '订阅有效，可查看全部检索结果。' : '当前为免费额度，续费后解锁全部结果。');
      }).catch(() => {});
    },
    loadStatistics() {
      publicStatistics().then(res => {
        const data = (res && res.data) || {};
        this.stats = {
          total: data.total || 0,
          categoryCount: data.categoryCount || 0
        };
      }).catch(() => {});
    },
    onRenew() {
      uni.navigateTo({ url: '/pages/mine/renew' });
    },
    onContact() {
      uni.showModal({
        title: '联系管理员',
        content: '如需由管理员代为办理，请将您的账号（用户名）提供给系统管理员，由管理员在 PC 端「会员管理」中办理开通或续费。',
        showCancel: false,
        confirmText: '知道了'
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

.content-area {
  position: relative;
  z-index: 1;
  padding: 0 30rpx;
}

.notice-box {
  padding: 24rpx 22rpx;
  background-color: $paper-2;
  border: 1px solid $rule;
  border-radius: $radius;
}
.notice-t {
  display: block;
  font-family: $serif;
  font-size: 27rpx;
  letter-spacing: 2rpx;
  color: $ink;
  line-height: 1.6;
}
.notice-s {
  display: block;
  margin-top: 12rpx;
  font-size: 23rpx;
  line-height: 1.8;
  color: $ink-3;
}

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
  font-size: 44rpx;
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

.renew-btn {
  margin-top: 28rpx;
}
.contact-btn {
  margin-top: 18rpx;
}

.bottom-space { height: calc(60rpx + env(safe-area-inset-bottom)); }
</style>
