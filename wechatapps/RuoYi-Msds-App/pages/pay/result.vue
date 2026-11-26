<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="onBack">
          <uni-icons type="arrow-left" color="#1C1B18" size="20"></uni-icons>
        </view>
        <view class="brand">
          <text class="brand-cn">支付结果</text>
          <text class="brand-en">RESULT</text>
        </view>
      </view>
    </view>

    <view class="content-area" :style="{ paddingTop: (statusBarHeight + 96) + 'px' }">

      <view class="state-box">
        <view v-if="state === 'SUCCESS'" class="stamp">
          <text class="t">支付<small>PAID</small></text>
        </view>
        <view v-else-if="state === 'FAILED'" class="stamp stamp-grey">
          <text class="t">未完成<small>FAILED</small></text>
        </view>
        <view v-else class="stamp stamp-pending">
          <text class="t">确认中<small>PENDING</small></text>
        </view>
        <text class="state-title">{{ stateTitle }}</text>
        <text class="state-sub">{{ stateSub }}</text>
      </view>

      <view class="sec-head"><text class="t">订单信息</text><text class="l">ORDER</text></view>
      <view class="plate">
        <text class="plate-k">ORDER DETAIL · 订单明细</text>
        <view class="ledger">
          <text class="k">订单号</text>
          <text class="v">{{ outTradeNo || '—' }}</text>
        </view>
        <view class="ledger">
          <text class="k">套餐</text>
          <text class="v">{{ order.planName || '—' }}</text>
        </view>
        <view class="ledger">
          <text class="k">金额</text>
          <text class="v">{{ order.amount !== null && order.amount !== undefined ? '¥' + priceText : '—' }}</text>
        </view>
        <view class="ledger">
          <text class="k">支付时间</text>
          <text class="v" :class="{ blank: !order.paidTime }">{{ order.paidTime || '—' }}</text>
        </view>
        <view class="ledger">
          <text class="k">会员到期</text>
          <text class="v" :class="{ blank: !expireTime }">{{ expireTime || '—' }}</text>
        </view>
      </view>

      <view class="btn-ink result-btn" v-if="state === 'SUCCESS'" @click="goMember">查看会员中心</view>
      <view class="btn-ink result-btn" v-else-if="state === 'FAILED'" @click="goRenew">重新购买</view>
      <view class="btn-line result-btn" v-else @click="retry">刷新状态</view>

      <view class="bottom-space"></view>
    </view>
  </view>
</template>

<script>
import { getPayOrder } from '@/api/msds/pay'
import { getMySubscription } from '@/api/msds/msds'

export default {
  data() {
    return {
      statusBarHeight: 20,
      outTradeNo: '',
      order: {},
      expireTime: '',
      state: 'PENDING',
      timer: null,
      attempts: 0,
      maxAttempts: 20
    };
  },
  computed: {
    priceText() {
      const num = Number(this.order.amount);
      return isNaN(num) ? '0.00' : num.toFixed(2);
    },
    stateTitle() {
      if (this.state === 'SUCCESS') return '支付成功';
      if (this.state === 'FAILED') return '支付未完成';
      return '正在确认支付结果';
    },
    stateSub() {
      if (this.state === 'SUCCESS') {
        return '会员权益已生效，可返回会员中心查看有效期。';
      }
      if (this.state === 'FAILED') {
        return '未查询到成功记录，可重新发起购买。';
      }
      return '正在与支付结果核对，通常数秒内完成，请稍候。';
    }
  },
  onLoad(options) {
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;
    this.outTradeNo = (options && options.outTradeNo) || '';
    this.poll();
  },
  onUnload() {
    this.stopPoll();
  },
  methods: {
    onBack() {
      uni.navigateBack();
    },
    stopPoll() {
      if (this.timer) {
        clearTimeout(this.timer);
        this.timer = null;
      }
    },
    poll() {
      this.stopPoll();
      getPayOrder(this.outTradeNo).then(res => {
        const data = (res && res.data) || {};
        this.order = data;
        if (data.status === 'SUCCESS') {
          this.state = 'SUCCESS';
          this.loadSubscription();
          return;
        }
        if (data.status === 'CLOSED' || data.status === 'FAILED' || data.status === 'REFUNDED') {
          this.state = 'FAILED';
          return;
        }
        this.attempts += 1;
        if (this.attempts >= this.maxAttempts) {
          this.state = 'FAILED';
          return;
        }
        this.timer = setTimeout(() => this.poll(), 1500);
      }).catch(() => {
        this.attempts += 1;
        if (this.attempts >= this.maxAttempts) {
          this.state = 'FAILED';
          return;
        }
        this.timer = setTimeout(() => this.poll(), 2000);
      });
    },
    loadSubscription() {
      getMySubscription().then(res => {
        const data = (res && res.data) || {};
        this.expireTime = data.expireTime || '';
      }).catch(() => {});
    },
    retry() {
      this.attempts = 0;
      this.poll();
    },
    goMember() {
      uni.redirectTo({ url: '/pages/mine/member' });
    },
    goRenew() {
      uni.redirectTo({ url: '/pages/mine/renew' });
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

.state-box {
  padding: 70rpx 0 20rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.stamp-grey {
  border-color: $ink-3;
  color: $ink-3;
}
.stamp-pending {
  border-color: $blue;
  color: $blue;
}
.state-title {
  margin-top: 34rpx;
  font-family: $serif;
  font-size: 40rpx;
  font-weight: 600;
  letter-spacing: 6rpx;
  color: $ink;
}
.state-sub {
  margin-top: 16rpx;
  max-width: 520rpx;
  text-align: center;
  font-size: 24rpx;
  line-height: 1.8;
  color: $ink-3;
}

.ledger .v {
  font-size: 26rpx;
  word-break: break-all;
}

.result-btn { margin-top: 36rpx; }

.bottom-space { height: calc(60rpx + env(safe-area-inset-bottom)); }
</style>
