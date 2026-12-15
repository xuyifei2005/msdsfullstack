<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="onBack">
          <uni-icons type="arrow-left" color="#1C1B18" size="20"></uni-icons>
        </view>
        <view class="nav-titles">
          <text class="nav-title">分析结果</text>
          <text class="nav-en">STORAGE ADVICE</text>
        </view>
      </view>
    </view>

    <view :style="{ height: (44 + statusBarHeight) + 'px' }"></view>

    <view class="content" v-if="result">
      <view class="summary">
        <view class="s-cell"><text class="s-num">{{ summary.itemCount }}</text><text class="s-lab">清单条目</text></view>
        <view class="s-cell"><text class="s-num">{{ summary.matchedCount }}</text><text class="s-lab">已匹配</text></view>
        <view class="s-cell"><text class="s-num danger">{{ summary.tabooCount }}</text><text class="s-lab">禁忌/分离对</text></view>
      </view>

      <view v-if="result.quotaTip" class="quota-tip">{{ result.quotaTip }}</view>

      <view class="sec-head"><text class="t">禁忌告警</text><text class="l">ALERT · {{ alerts.length }}</text></view>
      <view v-if="alerts.length">
        <view class="alert-item" v-for="(p, idx) in alerts" :key="'a'+idx">
          <view class="alert-hd">
            <text class="lv" :class="levelCls(p.level)">{{ levelLabel(p.level) }}</text>
            <text class="mode">{{ modeLabel(p.storageMode) }}</text>
          </view>
          <text class="pair">{{ p.nameA }} × {{ p.nameB }}</text>
          <text class="basis">依据：{{ p.basis || '-' }}</text>
        </view>
      </view>
      <view class="empty" v-else>未发现明确禁忌组合，仍须核对各物质 SDS 第10节</view>

      <view class="sec-head"><text class="t">推荐储存分区</text><text class="l">LAYOUT</text></view>
      <view v-if="result.layout && result.layout.length">
        <view class="zone" v-for="(z, idx) in result.layout" :key="'z'+idx" :class="{ 'zone-danger': dangerZone(z.zone) }">
          <view class="zone-hd">
            <text class="zone-name">{{ z.zone }}</text>
            <text class="zone-cnt">{{ z.members.length }} 项</text>
          </view>
          <view class="chips">
            <text class="chip" v-for="(m, j) in z.members" :key="j">{{ m }}</text>
          </view>
        </view>
      </view>
      <view class="empty" v-else>无可分区数据</view>
      <view class="layout-note">红色分区为高风险柜位，须与其他柜位隔开/分离；同区两种以上危险品悬挂最高等级性能标志。</view>

      <view class="sec-head"><text class="t">全部逐对判定</text><text class="l">DETAIL</text></view>
      <view class="entry" v-for="(p, idx) in result.pairs" :key="'p'+idx">
        <view class="col">
          <text class="nm small">{{ p.nameA }} × {{ p.nameB }}</text>
          <text class="sub">{{ levelLabel(p.level) }} · {{ modeLabel(p.storageMode) }} · {{ p.confidence }}</text>
        </view>
      </view>

      <view class="sec-head"><text class="t">未匹配 / 需复核</text><text class="l">CHECK</text></view>
      <view class="entry" v-for="it in unmatched" :key="'u'+it.lineNo">
        <view class="col">
          <text class="nm small">{{ it.inputName }}</text>
          <text class="sub">{{ it.warning || '需人工复核' }}</text>
        </view>
      </view>
      <view class="empty" v-if="!unmatched.length">无</view>

      <view class="disclaimer">
        <text class="disclaimer-t">免责声明</text>
        <text class="disclaimer-v">{{ result.disclaimer || '本结果为辅助建议，须经人工复核，最终以现场实际与 SDS 原文为准。' }}</text>
        <text class="disclaimer-v">规则版本：{{ result.ruleVersion }}</text>
      </view>
    </view>

    <view class="content" v-else>
      <view class="empty">暂无分析结果，请返回重新分析</view>
    </view>
  </view>
</template>

<script>
import { LEVEL_META } from '@/api/msds/compatibility'
import { requireLoginPage } from '@/utils/guard'

export default {
  data() {
    return { statusBarHeight: 20, result: null }
  },
  computed: {
    summary() { return (this.result && this.result.summary) || {} },
    alerts() {
      if (!this.result || !this.result.pairs) return []
      return this.result.pairs.filter(p => p.level === 'TABOO' || p.level === 'SEPARATE')
    },
    unmatched() {
      if (!this.result || !this.result.items) return []
      return this.result.items.filter(i => i.matched !== 1 || (i.warning && i.warning.length > 0))
    }
  },
  onLoad() {
    // 配伍分析结果为登录后功能，页面级守卫防止绕过入口直达
    if (!requireLoginPage('配伍禁忌分析')) return
    const info = uni.getSystemInfoSync()
    this.statusBarHeight = info.statusBarHeight || 20
    const app = getApp()
    this.result = (app.globalData && app.globalData.compatResult) || null
  },
  methods: {
    onBack() { uni.navigateBack({ delta: 1 }) },
    levelLabel(v) { return (LEVEL_META[v] || LEVEL_META.UNKNOWN).label },
    levelCls(v) { return (LEVEL_META[v] || LEVEL_META.UNKNOWN).cls },
    modeLabel(v) { return ({ ISOLATED: '隔离', CUT_OFF: '隔开', DETACHED: '分离' })[v] || v || '-' },
    dangerZone(name) {
      return ['氧化剂柜','易燃有机柜','剧毒品柜','遇水反应品柜','爆炸品专库'].indexOf(name) >= 0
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
.summary { display: flex; border: 1px solid $rule; background-color: $paper-2; }
.s-cell { flex: 1; text-align: center; padding: 22rpx 0; border-right: 1px solid $rule; }
.s-cell:last-child { border-right: none; }
.s-num { display: block; font-family: $serif; font-size: 44rpx; color: $blue; }
.s-num.danger { color: $red; }
.s-lab { display: block; font-size: 20rpx; color: $ink-3; margin-top: 6rpx; }
.quota-tip { margin-top: 16rpx; padding: 14rpx 18rpx; background-color: $red-10; color: $red; font-size: 22rpx; }

.sec-head { display: flex; align-items: baseline; justify-content: space-between; border-bottom: 1px solid $rule; padding-bottom: 10rpx; margin: 28rpx 0 16rpx; }
.sec-head .t { font-family: $serif; font-size: 30rpx; color: $ink; letter-spacing: 2rpx; }
.sec-head .l { font-family: $mono; font-size: 16rpx; color: $blue; letter-spacing: 1rpx; }

.alert-item { border: 1px solid $rule; border-left: 6rpx solid $red; background-color: $paper-2; padding: 18rpx 20rpx; margin-bottom: 14rpx; }
.alert-hd { display: flex; align-items: center; margin-bottom: 10rpx; }
.lv { font-size: 22rpx; padding: 4rpx 12rpx; border-radius: 4rpx; background-color: $red-10; color: $red; }
.mode { font-family: $mono; font-size: 18rpx; color: $ink-3; margin-left: 14rpx; }
.pair { display: block; font-family: $serif; font-size: 28rpx; color: $ink; }
.basis { display: block; font-size: 20rpx; color: $ink-2; margin-top: 8rpx; line-height: 1.5; }

.zone { border: 1px solid $rule; border-left: 6rpx solid $blue; background-color: $paper-2; padding: 16rpx 20rpx; margin-bottom: 14rpx; }
.zone.zone-danger { border-left-color: $red; }
.zone-hd { display: flex; align-items: baseline; justify-content: space-between; }
.zone-name { font-family: $serif; font-size: 28rpx; color: $ink; }
.zone-cnt { font-family: $mono; font-size: 18rpx; color: $ink-3; }
.chips { display: flex; flex-wrap: wrap; margin-top: 10rpx; }
.chip { font-size: 20rpx; color: $ink-2; border: 1px solid $rule; padding: 4rpx 10rpx; margin: 0 8rpx 8rpx 0; }
.layout-note { font-size: 20rpx; color: $ink-3; line-height: 1.6; margin-top: 6rpx; }

.entry { display: flex; align-items: center; padding: 14rpx 4rpx; border-bottom: 1px solid $rule; }
.entry .col { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.nm.small { font-size: 26rpx; color: $ink; }
.sub { font-size: 20rpx; color: $ink-3; margin-top: 6rpx; }
.empty { padding: 32rpx 0; text-align: center; color: $ink-3; font-size: 24rpx; }

.disclaimer { margin-top: 30rpx; border-top: 1px solid $rule; padding-top: 20rpx; }
.disclaimer-t { display: block; font-family: $serif; font-size: 26rpx; color: $ink; margin-bottom: 10rpx; }
.disclaimer-v { display: block; font-size: 20rpx; color: $ink-3; line-height: 1.7; }
</style>
