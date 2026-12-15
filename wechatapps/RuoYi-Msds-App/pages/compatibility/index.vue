<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="onBack">
          <uni-icons type="arrow-left" color="#1C1B18" size="20"></uni-icons>
        </view>
        <view class="nav-titles">
          <text class="nav-title">配伍禁忌</text>
          <text class="nav-en">COMPATIBILITY CHECK</text>
        </view>
      </view>
    </view>

    <view :style="{ height: (44 + statusBarHeight) + 'px' }"></view>

    <view class="content">
      <view class="plate">
        <text class="plate-k">SERVICE · 储存配伍自查</text>
        <text class="plate-v">录入危化品清单，系统依据 GB 15603-2022 配存表判定禁忌并给出储存分区建议。结果为辅助建议，须人工复核。</text>
      </view>

      <view class="sec-head"><text class="t">录入方式</text><text class="l">INPUT</text></view>
      <view class="tabs">
        <view class="tab" :class="{ on: mode === 'paste' }" @click="mode = 'paste'">文本粘贴</view>
        <view class="tab" :class="{ on: mode === 'manual' }" @click="mode = 'manual'">手动录入</view>
      </view>

      <view v-if="mode === 'paste'" class="box">
        <textarea
          class="ta"
          v-model="pasteText"
          placeholder="每行一条：品名, CAS, 数量&#10;例：硫酸, 7664-93-9, 500mL"
          placeholder-class="ph"
          maxlength="-1"
        />
        <view class="btn-ink" @click="parsePaste">解析为清单</view>
      </view>

      <view v-else class="box">
        <view class="row" v-for="(it, idx) in items" :key="idx">
          <input class="inp name" v-model="it.name" placeholder="品名" placeholder-class="ph" />
          <input class="inp cas" v-model="it.cas" placeholder="CAS" placeholder-class="ph" />
          <view class="del" @click="removeItem(idx)">×</view>
        </view>
        <view class="btn-line" @click="addItem">+ 添加一行</view>
      </view>

      <view class="sec-head"><text class="t">清单明细</text><text class="l">LIST · {{ items.length }}</text></view>
      <view v-if="items.length">
        <view class="entry" v-for="(it, idx) in items" :key="'l'+idx">
          <view class="col">
            <text class="nm small">{{ idx + 1 }}. {{ it.name || '(未填写)' }}</text>
            <text class="sub">CAS {{ it.cas || '未填' }}</text>
          </view>
        </view>
      </view>
      <view class="empty" v-else>暂无清单，请先录入</view>

      <view class="btn-primary" @click="doAnalyze" :class="{ disabled: analyzing }">
        {{ analyzing ? '分析中…' : '开始配伍分析' }}
      </view>

      <view class="foot-note">依据 GB 15603-2022 附录A / §5.9 / §5.10 · 真实 SDS 数据判定</view>
    </view>
  </view>
</template>

<script>
import { analyzeCompatibility } from '@/api/msds/compatibility'
import { requireLoginPage } from '@/utils/guard'

export default {
  data() {
    return {
      statusBarHeight: 20,
      mode: 'paste',
      pasteText: '',
      items: [],
      analyzing: false
    }
  },
  onLoad() {
    // 配伍禁忌为登录后功能，页面级守卫防止绕过入口直达
    if (!requireLoginPage('配伍禁忌分析')) return
    const info = uni.getSystemInfoSync()
    this.statusBarHeight = info.statusBarHeight || 20
    // 详情页「配伍」入口预填当前化学品
    const prefill = uni.getStorageSync('compat_prefill')
    if (prefill && prefill.name) {
      this.mode = 'manual'
      this.items = [{ name: prefill.name, cas: prefill.cas || '', quantity: '' }]
      uni.removeStorageSync('compat_prefill')
    }
  },
  methods: {
    onBack() { uni.navigateBack({ delta: 1 }) },
    parsePaste() {
      const lines = this.pasteText.split(/\r?\n/).map(x => x.trim()).filter(Boolean)
      const parsed = lines.map(line => {
        const parts = line.split(/[,，\t]+/).map(p => p.trim())
        return { name: parts[0] || '', cas: parts[1] || '', quantity: parts[2] || '' }
      }).filter(x => x.name)
      this.items = parsed
      uni.showToast({ title: '已解析 ' + parsed.length + ' 条', icon: 'none' })
    },
    addItem() { this.items.push({ name: '', cas: '', quantity: '' }) },
    removeItem(idx) { this.items.splice(idx, 1) },
    doAnalyze() {
      if (!this.items.length || this.items.some(x => !x.name)) {
        uni.showToast({ title: '清单为空或有未填写项', icon: 'none' })
        return
      }
      this.analyzing = true
      analyzeCompatibility(this.items).then(res => {
        this.analyzing = false
        const data = res.data || res
        // 通过全局暂存传递结果（小程序页面间传参不宜放 URL）
        getApp().globalData.compatResult = data
        uni.navigateTo({ url: '/pages/compatibility/result' })
      }).catch(err => {
        this.analyzing = false
        const msg = (err && err.msg) || '分析失败，请重试'
        uni.showToast({ title: msg, icon: 'none' })
      })
    }
  }
}
</script>

<style lang="scss">
@import "@/static/scss/vars.scss";
page { background-color: $paper; }
</style>

<style lang="scss" scoped>
@import "@/static/scss/vars.scss";

.page-container { min-height: 100vh; background-color: $paper; position: relative; }
.paper-grain { position: absolute; inset: 0; pointer-events: none; opacity: .25; }

.nav-bar { position: fixed; top: 0; left: 0; width: 100%; z-index: 100; background-color: rgba(245,242,234,.96); border-bottom: 1px solid $rule; }
.nav-inner { height: 88rpx; padding: 0 30rpx; display: flex; align-items: center; }
.nav-back { width: 60rpx; display: flex; align-items: center; }
.nav-titles { display: flex; flex-direction: column; }
.nav-title { font-family: $serif; font-size: 34rpx; letter-spacing: 4rpx; color: $ink; line-height: 1.2; }
.nav-en { font-family: $mono; font-size: 16rpx; letter-spacing: 2rpx; color: $blue; margin-top: 6rpx; }

.content { padding: 20rpx 30rpx 60rpx; position: relative; z-index: 1; }
.plate { border-left: 6rpx solid $blue; background-color: $paper-2; padding: 20rpx 22rpx; margin-bottom: 24rpx; }
.plate-k { display: block; font-family: $mono; font-size: 18rpx; letter-spacing: 2rpx; color: $blue; }
.plate-v { display: block; font-size: 24rpx; color: $ink-2; line-height: 1.7; margin-top: 10rpx; }

.sec-head { display: flex; align-items: baseline; justify-content: space-between; border-bottom: 1px solid $rule; padding-bottom: 10rpx; margin: 24rpx 0 16rpx; }
.sec-head .t { font-family: $serif; font-size: 30rpx; color: $ink; letter-spacing: 2rpx; }
.sec-head .l { font-family: $mono; font-size: 16rpx; color: $blue; letter-spacing: 1rpx; }

.tabs { display: flex; border: 1px solid $rule; margin-bottom: 16rpx; }
.tab { flex: 1; text-align: center; padding: 16rpx 0; font-size: 24rpx; color: $ink-2; }
.tab.on { background-color: $blue; color: #fff; }
.box { background-color: $paper-2; border: 1px solid $rule; padding: 20rpx; }
.ta { width: 100%; min-height: 200rpx; font-size: 24rpx; color: $ink; line-height: 1.6; }
.ph { color: $ink-3; }
.btn-ink { text-align: center; padding: 16rpx; border: 1px solid $blue; color: $blue; font-size: 24rpx; margin-top: 12rpx; }

.row { display: flex; align-items: center; margin-bottom: 12rpx; }
.inp { border-bottom: 1px solid $rule; padding: 10rpx 4rpx; font-size: 24rpx; color: $ink; }
.inp.name { flex: 1; min-width: 0; }
.inp.cas { width: 220rpx; margin-left: 12rpx; }
.del { width: 50rpx; text-align: center; font-size: 36rpx; color: $red; }
.btn-line { text-align: center; padding: 14rpx; border: 1px dashed $rule; color: $blue; font-size: 24rpx; margin-top: 8rpx; }

.entry { display: flex; align-items: center; padding: 16rpx 4rpx; border-bottom: 1px solid $rule; }
.entry .col { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.nm.small { font-size: 26rpx; color: $ink; }
.sub { font-size: 20rpx; color: $ink-3; margin-top: 6rpx; }
.empty { padding: 40rpx 0; text-align: center; color: $ink-3; font-size: 24rpx; }

.btn-primary { margin-top: 30rpx; background-color: $blue; color: #fff; text-align: center; padding: 24rpx; font-size: 28rpx; letter-spacing: 2rpx; }
.btn-primary.disabled { opacity: .6; }
.foot-note { margin-top: 20rpx; font-family: $mono; font-size: 18rpx; color: $ink-3; text-align: center; line-height: 1.6; }
</style>
