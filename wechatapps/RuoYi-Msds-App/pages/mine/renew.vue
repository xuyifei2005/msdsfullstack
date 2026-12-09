<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="onBack">
          <uni-icons type="arrow-left" color="#1C1B18" size="20"></uni-icons>
        </view>
        <view class="brand">
          <text class="brand-cn">会员套餐</text>
          <text class="brand-en">PLANS</text>
        </view>
      </view>
    </view>

    <view class="content-area" :style="{ paddingTop: (statusBarHeight + 96) + 'px' }">

      <!-- 当前身份 -->
      <view class="plate">
        <text class="plate-k">CURRENT STATUS · 当前身份</text>
        <text class="plate-v">{{ statusLine }}</text>
      </view>

      <!-- 支付不可用提示（iOS / 功能关闭） -->
      <view v-if="payBlocked" class="notice-box notice-warn">
        <text class="notice-t">{{ payBlockedText }}</text>
      </view>

      <!-- 套餐列表 -->
      <view class="sec-head"><text class="t">可选套餐</text><text class="l">OPTIONS</text></view>

      <view v-if="loading" class="empty">正在读取套餐…</view>
      <view v-else-if="!plans.length" class="empty">暂无可购买的套餐</view>

      <view v-for="item in plans" :key="item.planId" class="plan-item">
        <view class="pass-card">
          <view class="hd">
            <text class="t">{{ item.planName }}</text>
            <text class="e">{{ item.planCode }}</text>
          </view>
          <view class="bd">
            <view class="ledger">
              <text class="k">套餐价格</text>
              <text class="v price">¥{{ formatPrice(item.price) }}</text>
            </view>
            <view class="ledger">
              <text class="k">订阅时长</text>
              <text class="v">{{ item.days }} 天</text>
            </view>
            <view class="ledger">
              <text class="k">检索额度</text>
              <text class="v">{{ quotaText(item.quotaLimit) }}</text>
            </view>
            <view v-if="item.remark" class="ledger">
              <text class="k">说明</text>
              <text class="v">{{ item.remark }}</text>
            </view>
            <view class="btn-ink plan-btn" @click="onChoose(item)">立即开通</view>
          </view>
        </view>
      </view>

      <!-- 协议与支付说明 -->
      <view class="sec-head"><text class="t">支付说明</text><text class="l">PAYMENT</text></view>
      <view class="notice-box">
        <text class="notice-t">{{ payNote }}</text>
        <text class="notice-s">{{ payNoteSub }}</text>
      </view>

      <view v-if="agreementUrl" class="fig-cap">
        <text class="n">AGREEMENT</text>
        <text class="link" @click="openAgreement">《服务协议与退款政策》</text>
      </view>

      <view class="bottom-space"></view>
    </view>
  </view>
</template>

<script>
import { listPayPlans, getPayConfig } from '@/api/msds/pay'
import { getMySubscription } from '@/api/msds/msds'
import config from '@/config'

export default {
  data() {
    return {
      statusBarHeight: 20,
      // 首版会员入口关闭时，直达本页也立即跳回（config.appInfo.memberEnabled）
      memberDisabled: false,
      plans: [],
      loading: true,
      payEnabled: true,
      payMock: false,
      iosTip: '',
      notifyUrl: '',
      isIOS: false,
      member: false,
      planName: '',
      expireTime: '',
      agreementUrl: '',
      payNote: '支付完成后会员权益立即生效；未到期的会员续费将在原到期时间上顺延。',
      payNoteSub: '支付由微信支付提供，金额与套餐以本页展示为准，由服务端按套餐表核算。'
    };
  },
  computed: {
    statusLine() {
      if (this.member) {
        return this.planName + ' · 有效期至 ' + (this.expireTime || '—');
      }
      return '当前为免费版，单次检索额度受限，续费后解锁全部结果。';
    },
    payBlocked() {
      return !this.payEnabled || this.isIOS;
    },
    payBlockedText() {
      if (!this.payEnabled) {
        return '支付功能暂未开放，请联系管理员在电脑端开通会员。';
      }
      return this.iosTip || 'iOS 端暂不支持小程序内支付，请联系管理员在电脑端开通或续费。';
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
    const platform = systemInfo.platform || systemInfo.osName || '';
    this.isIOS = String(platform).toLowerCase().indexOf('ios') === 0;
  },
  onShow() {
    if (this.memberDisabled) return;
    this.loadPlans();
    this.loadConfig();
    this.loadSubscription();
  },
  methods: {
    onBack() {
      uni.navigateBack();
    },
    loadPlans() {
      this.loading = true;
      listPayPlans().then(res => {
        const rows = (res && res.data) || [];
        this.plans = Array.isArray(rows) ? rows : [];
        const first = this.plans[0];
        this.agreementUrl = (first && first.agreementUrl) || '';
        this.loading = false;
      }).catch(() => {
        this.plans = [];
        this.loading = false;
      });
    },
    loadConfig() {
      getPayConfig().then(res => {
        const data = (res && res.data) || {};
        this.payEnabled = data.enabled !== false;
        this.payMock = !!data.mock;
        this.iosTip = data.iosTip || '';
        this.notifyUrl = data.notifyUrl || '';
      }).catch(() => {});
    },
    loadSubscription() {
      getMySubscription().then(res => {
        const data = (res && res.data) || {};
        this.member = !!data.member;
        this.planName = data.planName || '';
        this.expireTime = data.expireTime || '';
      }).catch(() => {});
    },
    formatPrice(price) {
      const num = Number(price);
      return isNaN(num) ? '0.00' : num.toFixed(2);
    },
    quotaText(quotaLimit) {
      const q = Number(quotaLimit);
      return (!q || isNaN(q)) ? '不限' : ('单次 ' + q + ' 条');
    },
    onChoose(item) {
      if (this.payBlocked) {
        uni.showModal({
          title: '暂不可支付',
          content: this.payBlockedText,
          showCancel: false,
          confirmText: '知道了'
        });
        return;
      }
      uni.navigateTo({ url: '/pages/pay/confirm?planCode=' + encodeURIComponent(item.planCode) });
    },
    openAgreement() {
      uni.navigateTo({ url: '/pages/common/webview/index?url=' + encodeURIComponent(this.agreementUrl) });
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
  background-color: rgba(242, 239, 231, 0.96);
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

.plan-item { margin-top: 24rpx; }
.plan-btn { margin-top: 24rpx; }

.ledger .v.price {
  font-size: 34rpx;
  color: $blue;
}

.notice-box {
  padding: 24rpx 22rpx;
  margin-top: 24rpx;
  background-color: $paper-2;
  border: 1px solid $rule;
  border-radius: $radius;
}
.notice-warn {
  border-color: rgba(178, 58, 50, 0.45);
  background: $red-10;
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

.fig-cap .link {
  color: $blue;
  text-decoration: underline;
}

.bottom-space { height: calc(60rpx + env(safe-area-inset-bottom)); }
</style>
