<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="onBack">
          <uni-icons type="arrow-left" color="#1C1B18" size="20"></uni-icons>
        </view>
        <view class="brand">
          <text class="brand-cn">确认订单</text>
          <text class="brand-en">CHECKOUT</text>
        </view>
      </view>
    </view>

    <view class="content-area" :style="{ paddingTop: (statusBarHeight + 96) + 'px' }">

      <view class="sec-head"><text class="t">订单摘要</text><text class="l">SUMMARY</text></view>

      <view class="pass-card">
        <view class="hd">
          <text class="t">{{ plan ? plan.planName : '载入中' }}</text>
          <text class="e">{{ planCode || '—' }}</text>
        </view>
        <view class="bd">
          <view class="ledger">
            <text class="k">套餐价格</text>
            <text class="v price">¥{{ priceText }}</text>
          </view>
          <view class="ledger">
            <text class="k">订阅时长</text>
            <text class="v">{{ plan ? plan.days + ' 天' : '—' }}</text>
          </view>
          <view class="ledger">
            <text class="k">检索额度</text>
            <text class="v">{{ quotaText }}</text>
          </view>
          <view class="ledger">
            <text class="k">支付方式</text>
            <text class="v">{{ payChannel === 'VIRTUAL' ? '微信虚拟支付' : '微信支付' }}</text>
          </view>
        </view>
      </view>

      <!-- 金额 -->
      <view class="amount-box">
        <text class="amt-k">应付金额</text>
        <text class="amt-v">¥{{ priceText }}</text>
      </view>

      <!-- 协议勾选 -->
      <view class="agree-row" @click="agreed = !agreed">
        <view class="box" :class="{ on: agreed }">
          <text v-if="agreed" class="tick">✓</text>
        </view>
        <text class="agree-t">我已阅读并同意《服务协议与退款政策》</text>
      </view>

      <view v-if="payMock" class="notice-box notice-warn">
        <text class="notice-t">当前为模拟支付模式</text>
        <text class="notice-s">系统未接入真实商户，将直接模拟支付成功用于联调，正式环境请关闭 msds.pay.mock。</text>
      </view>

      <view v-if="payEnv === 1" class="notice-box notice-warn">
        <text class="notice-t">当前为沙箱环境</text>
        <text class="notice-s">沙箱仅供开发者工具内调试，真机预览会被微信拦截，真实联调请切换现网环境（msds.pay.env = 0）。</text>
      </view>

      <view class="pay-btn" :class="{ disabled: paying || !agreed || !plan }" @click="onPay">
        {{ paying ? '处理中…' : '微信支付 ¥' + priceText }}
      </view>

      <view class="fig-cap">
        <text class="n">TIP</text>
        <text>支付后权益立即生效，续费时长顺延</text>
      </view>

      <view class="bottom-space"></view>
    </view>
  </view>
</template>

<script>
import { listPayPlans, getPayConfig, prepayOrder } from '@/api/msds/pay'
import { requireLogin } from '@/utils/guard'

/** iOS 端虚拟支付要求微信客户端 ≥ 8.0.68 */
const IOS_MIN_WECHAT = [8, 0, 68]

export default {
  data() {
    return {
      statusBarHeight: 20,
      planCode: '',
      plan: null,
      agreed: false,
      paying: false,
      payMock: false,
      payChannel: 'JSAPI',
      payEnv: 0,
      iosTip: ''
    };
  },
  computed: {
    priceText() {
      if (!this.plan) return '0.00';
      const num = Number(this.plan.price);
      return isNaN(num) ? '0.00' : num.toFixed(2);
    },
    quotaText() {
      if (!this.plan) return '—';
      const q = Number(this.plan.quotaLimit);
      return (!q || isNaN(q)) ? '不限' : ('单次 ' + q + ' 条');
    }
  },
  onLoad(options) {
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;
    this.planCode = (options && options.planCode) || '';
    this.loadPlan();
    this.loadPayConfig();
  },
  methods: {
    onBack() {
      uni.navigateBack();
    },
    loadPlan() {
      listPayPlans().then(res => {
        const rows = (res && res.data) || [];
        const list = Array.isArray(rows) ? rows : [];
        this.plan = list.filter(item => item.planCode === this.planCode)[0] || null;
        if (!this.plan) {
          uni.showToast({ title: '套餐已下架', icon: 'none' });
        }
      }).catch(() => {});
    },
    /** 支付配置：通道 / 沙箱标记 / iOS 提示文案 */
    loadPayConfig() {
      getPayConfig().then(res => {
        const cfg = (res && res.data) || {};
        this.payMock = !!cfg.mock;
        this.payChannel = cfg.channel || 'JSAPI';
        this.payEnv = Number(cfg.env) || 0;
        this.iosTip = cfg.iosTip || '';
      }).catch(() => {});
    },
    /** 当前平台：iOS 走 Apple 支付通道 */
    sceneHint() {
      try {
        const sys = uni.getSystemInfoSync() || {};
        return sys.platform === 'ios' ? 'APPLE_IAP' : 'WECHAT_PAY';
      } catch (e) {
        return 'WECHAT_PAY';
      }
    },
    /** iOS 端需微信 8.0.68 及以上才能调起虚拟支付 */
    checkIosVersion() {
      let sys = {};
      try {
        sys = uni.getSystemInfoSync() || {};
      } catch (e) {
        return true;
      }
      if (sys.platform !== 'ios') {
        return true;
      }
      let version = sys.version || '';
      try {
        if (typeof uni.getAppBaseInfo === 'function') {
          const base = uni.getAppBaseInfo() || {};
          if (base.version) {
            version = base.version;
          }
        }
      } catch (e) {
        // 取不到版本号时按通过处理，避免误拦截
      }
      const cur = String(version).split('.').map(v => parseInt(v, 10) || 0);
      for (let i = 0; i < IOS_MIN_WECHAT.length; i++) {
        const c = cur[i] || 0;
        if (c > IOS_MIN_WECHAT[i]) return true;
        if (c < IOS_MIN_WECHAT[i]) return false;
      }
      return true;
    },
    /**
     * 拉起支付
     * 虚拟支付：wx.requestVirtualPayment（payData 由服务端用 AppKey / session_key 签名）
     * 标准支付：uni.requestPayment
     */
    invokePay(data) {
      if (this.payChannel === 'VIRTUAL') {
        const payData = data.payData || {};
        return new Promise((resolve, reject) => {
          let fn = null;
          if (typeof wx !== 'undefined' && wx.requestVirtualPayment) {
            fn = wx.requestVirtualPayment;
          } else if (typeof uni.requestVirtualPayment === 'function') {
            fn = uni.requestVirtualPayment;
          }
          if (!fn) {
            reject(new Error('当前环境不支持虚拟支付，请用微信小程序打开'));
            return;
          }
          fn({
            signData: payData.signData,
            mode: payData.mode,
            paySig: payData.paySig,
            signature: payData.signature,
            success: () => resolve(data.outTradeNo),
            fail: (err) => reject(err)
          });
        });
      }
      const params = data.payParams || {};
      return new Promise((resolve, reject) => {
        uni.requestPayment({
          provider: 'wxpay',
          timeStamp: params.timeStamp,
          nonceStr: params.nonceStr,
          package: params.package,
          signType: params.signType,
          paySign: params.paySign,
          success: () => resolve(data.outTradeNo),
          fail: (err) => reject(err)
        });
      });
    },
    /** 小程序登录取 code */
    getLoginCode() {
      return new Promise((resolve, reject) => {
        uni.login({
          provider: 'weixin',
          success: (res) => {
            if (res && res.code) {
              resolve(res.code);
            } else {
              reject(new Error('获取登录凭证失败'));
            }
          },
          fail: (err) => reject(err || new Error('获取登录凭证失败'))
        });
      });
    },
    onPay() {
      if (this.paying) return;
      if (!this.plan) {
        uni.showToast({ title: '套餐不可用', icon: 'none' });
        return;
      }
      if (!this.agreed) {
        uni.showToast({ title: '请先同意服务协议', icon: 'none' });
        return;
      }
      if (!requireLogin('购买会员')) return;
      if (this.payChannel === 'VIRTUAL' && !this.checkIosVersion()) {
        uni.showModal({
          title: '请先升级微信',
          content: this.iosTip || 'iOS 端需微信 8.0.68 及以上版本才能支付，请升级后重试。',
          showCancel: false,
          confirmText: '知道了'
        });
        return;
      }

      this.paying = true;
      this.getLoginCode().then(code => {
        return prepayOrder({ planCode: this.planCode, code: code, scene: this.sceneHint() });
      }).then(res => {
        const data = (res && res.data) || {};
        if (data.mock) {
          // 模拟支付：服务端已直接开通
          this.paying = false;
          uni.redirectTo({ url: '/pages/pay/result?outTradeNo=' + encodeURIComponent(data.outTradeNo) });
          return null;
        }
        return this.invokePay(data);
      }).then(outTradeNo => {
        if (!outTradeNo) return;
        this.paying = false;
        uni.redirectTo({ url: '/pages/pay/result?outTradeNo=' + encodeURIComponent(outTradeNo) });
      }).catch(err => {
        this.paying = false;
        const msg = (err && (err.errMsg || err.message)) || '支付未完成';
        if (String(msg).indexOf('cancel') >= 0) {
          uni.showToast({ title: '已取消支付', icon: 'none' });
        } else {
          uni.showModal({ title: '支付未完成', content: msg, showCancel: false, confirmText: '知道了' });
        }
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

.ledger .v.price {
  font-size: 34rpx;
  color: $blue;
}

.amount-box {
  margin-top: 28rpx;
  padding: 26rpx 24rpx;
  background-color: $paper-2;
  border: 1px solid $rule;
  border-left: 4rpx solid $blue;
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}
.amt-k {
  font-family: $mono;
  font-size: 20rpx;
  letter-spacing: 2rpx;
  color: $ink-3;
}
.amt-v {
  font-family: $serif;
  font-size: 48rpx;
  font-weight: 700;
  color: $ink;
  line-height: 1.1;
}

.agree-row {
  display: flex;
  align-items: flex-start;
  margin-top: 26rpx;
}
.agree-row .box {
  width: 30rpx;
  height: 30rpx;
  margin-right: 12rpx;
  margin-top: 2rpx;
  flex: 0 0 auto;
  border: 1px solid $rule-2;
  border-radius: $radius;
  background-color: $paper-2;
  display: flex;
  align-items: center;
  justify-content: center;
}
.agree-row .box.on {
  border-color: $blue;
  background-color: $blue;
}
.agree-row .tick {
  color: #F7F4EC;
  font-size: 20rpx;
  line-height: 1;
}
.agree-t {
  flex: 1;
  min-width: 0;
  font-size: 23rpx;
  line-height: 1.7;
  color: $ink-2;
}

.notice-box {
  margin-top: 24rpx;
  padding: 24rpx 22rpx;
  background-color: $paper-2;
  border: 1px solid $rule;
  border-radius: $radius;
}
.notice-warn {
  border-color: rgba(168, 117, 43, 0.45);
  background: rgba(168, 117, 43, 0.08);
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

.pay-btn {
  margin-top: 34rpx;
  background: $ink;
  color: #F7F4EC;
  font-size: 30rpx;
  letter-spacing: 4rpx;
  padding: 24rpx 0;
  text-align: center;
  border-radius: $radius;
}
.pay-btn.disabled {
  opacity: 0.45;
}

.bottom-space { height: calc(60rpx + env(safe-area-inset-bottom)); }
</style>
