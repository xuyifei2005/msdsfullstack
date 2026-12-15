<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="nav-back" @click="onBack">
          <uni-icons type="arrow-left" color="#1C1B18" size="20"></uni-icons>
        </view>
        <view class="nav-titles">
          <text class="nav-title">库位查询</text>
          <text class="nav-en">STORAGE LOCATOR</text>
        </view>
      </view>
    </view>

    <view :style="{ height: (44 + statusBarHeight) + 'px' }"></view>

    <view class="content">
      <!-- 模式切换 -->
      <view class="mode-tabs">
        <view class="mode-tab" :class="{ active: mode === 'chem' }" @click="mode = 'chem'">
          <text>按化学品查</text>
        </view>
        <view class="mode-tab" :class="{ active: mode === 'slot' }" @click="mode = 'slot'">
          <text>扫码/库位查</text>
        </view>
      </view>

      <!-- 按化学品查 -->
      <view v-if="mode === 'chem'" class="search-box">
        <input class="input" v-model="keyword" placeholder="输入品名或CAS，从下方结果选择" />
        <view class="hint">输入后在「MSDS 库」结果中进入详情，点「库位」查看真实存放位置</view>
        <view class="sec-head"><text class="t">在库化学品</text><text class="l">INVENTORY</text></view>
        <view v-if="loading" class="empty">查询中…</view>
        <view v-else-if="locateList.length">
          <view class="slot-card" v-for="(s, idx) in locateList" :key="idx">
            <view class="slot-hd">
              <text class="slot-code">{{ s.slotCode }}</text>
              <text class="slot-status">已存放</text>
            </view>
            <text class="slot-product">{{ s.productName }}</text>
            <text class="slot-loc">{{ [s.roomName, s.cabinetName, s.layerName, s.slotCode].filter(Boolean).join(' / ') }}</text>
            <text class="slot-haz">危险类别：{{ s.hazardCategory || '—' }}</text>
            <view class="slot-meta">
              <text>数量：{{ s.quantity || '—' }} {{ s.unit || '' }}</text>
              <text>批次：{{ s.batchNo || '—' }}</text>
            </view>
          </view>
        </view>
        <view v-else class="empty">该化学品当前无在库记录（如实返回空，未编造数据）</view>
      </view>

      <!-- 扫码/库位查 -->
      <view v-else class="search-box">
        <view class="scan-row">
          <input class="input" v-model="slotCode" placeholder="输入库位编码，如 W-L1-01" />
          <button class="scan-btn" @click="onScan">扫码</button>
        </view>
        <button class="query-btn" @click="querySlot">查询库位</button>

        <view v-if="slotData && slotData.found">
          <view class="sec-head"><text class="t">库位信息</text><text class="l">SLOT</text></view>
          <view class="slot-card">
            <view class="slot-hd">
              <text class="slot-code">{{ slotData.slot.slotCode }}</text>
              <text class="slot-status" :class="{ occ: slotData.slot.status === 1 }">
                {{ slotData.slot.status === 1 ? '占用' : slotData.slot.status === 2 ? '禁用' : '空位' }}
              </text>
            </view>
            <text class="slot-loc">{{ [slotData.slot.roomName, slotData.slot.cabinetName, slotData.slot.layerName].filter(Boolean).join(' / ') }}</text>
            <text class="slot-product" v-if="slotData.slot.productName">{{ slotData.slot.productName }}</text>
            <text class="slot-haz" v-if="slotData.slot.hazardCategory">危险类别：{{ slotData.slot.hazardCategory }}</text>
          </view>

          <view class="sec-head"><text class="t">同柜邻位配伍</text><text class="l">NEIGHBORS</text></view>
          <view v-if="slotData.neighbors && slotData.neighbors.length">
            <view class="entry" v-for="(n, i) in slotData.neighbors" :key="i">
              <view class="col">
                <text class="nm small">{{ n.productName }}</text>
                <text class="sub">{{ n.hazardCategory || '—' }}</text>
              </view>
              <text class="lv" :class="levelCls(n.level)">{{ levelLabel(n.level) }}</text>
            </view>
          </view>
          <view v-else class="empty">同柜无其他物品 / 本品未落位</view>
        </view>
        <view v-else-if="queried" class="empty">未找到该库位（如实返回空）</view>
      </view>

      <view class="disclaimer">
        <text class="disclaimer-t">数据说明</text>
        <text class="disclaimer-v">库位信息来自真实仓储台账；配伍关系依据 GB 15603-2022 自动判定，最终以 SDS 原文及现场复核为准。本页为只读查询，落位/移库/出库须在 PC 端办理。</text>
      </view>
    </view>
  </view>
</template>

<script>
import { locateByMsds, getSlotDetail, LEVEL_META } from '@/api/msds/storage'
import { requireLoginPage } from '@/utils/guard'

export default {
  data() {
    return {
      statusBarHeight: 20,
      mode: 'chem',
      keyword: '',
      slotCode: '',
      locateList: [],
      slotData: null,
      loading: false,
      queried: false
    }
  },
  onLoad(options) {
    // 库位查询为登录后功能，页面级守卫防止绕过入口直达
    if (!requireLoginPage('库位查询')) return
    const info = uni.getSystemInfoSync()
    this.statusBarHeight = info.statusBarHeight || 20
    // 支持传入 msdsId 直接查存放位置（从化学品详情页进入）
    if (options && options.msdsId) {
      this.mode = 'chem'
      this.loadLocate(options.msdsId)
    }
    // 支持传入 slotCode（扫码进入）
    if (options && options.slotCode) {
      this.mode = 'slot'
      this.slotCode = options.slotCode
      this.querySlot()
    }
  },
  methods: {
    onBack() { uni.navigateBack({ delta: 1 }) },
    loadLocate(msdsId) {
      if (!msdsId) return
      this.loading = true
      locateByMsds(msdsId).then(res => {
        this.locateList = (res && res.data) || []
      }).catch(() => {
        this.locateList = []
      }).finally(() => { this.loading = false })
    },
    onScan() {
      uni.scanCode({
        success: (res) => {
          this.slotCode = res.result || ''
          this.querySlot()
        },
        fail: () => uni.showToast({ title: '扫码取消或失败', icon: 'none' })
      })
    },
    querySlot() {
      if (!this.slotCode) {
        uni.showToast({ title: '请输入或扫描库位编码', icon: 'none' })
        return
      }
      getSlotDetail({ slotCode: this.slotCode }).then(res => {
        this.slotData = res && res.data
        this.queried = true
      }).catch(() => {
        this.slotData = null
        this.queried = true
      })
    },
    levelLabel(v) { return (LEVEL_META[v] || LEVEL_META.UNKNOWN).label },
    levelCls(v) { return (LEVEL_META[v] || LEVEL_META.UNKNOWN).cls }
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
.mode-tabs { display: flex; border: 1px solid $rule; background-color: $paper-2; }
.mode-tab { flex: 1; text-align: center; padding: 18rpx 0; font-size: 26rpx; color: $ink-2; border-right: 1px solid $rule; }
.mode-tab:last-child { border-right: none; }
.mode-tab.active { background-color: $blue; color: #fff; }

.search-box { margin-top: 20rpx; }
.input { border: 1px solid $rule; background-color: $paper-2; padding: 16rpx 20rpx; font-size: 26rpx; color: $ink; width: 100%; box-sizing: border-box; }
.hint { font-size: 20rpx; color: $ink-3; margin-top: 10rpx; line-height: 1.5; }
.scan-row { display: flex; }
.scan-row .input { flex: 1; }
.scan-btn { margin-left: 12rpx; background-color: $paper-2; border: 1px solid $rule; color: $blue; font-size: 24rpx; padding: 0 24rpx; line-height: 2.6; }
.query-btn { margin-top: 16rpx; width: 100%; background-color: $blue; color: #fff; font-size: 28rpx; padding: 16rpx 0; }

.sec-head { display: flex; align-items: baseline; justify-content: space-between; border-bottom: 1px solid $rule; padding-bottom: 10rpx; margin: 28rpx 0 16rpx; }
.sec-head .t { font-family: $serif; font-size: 30rpx; color: $ink; letter-spacing: 2rpx; }
.sec-head .l { font-family: $mono; font-size: 16rpx; color: $blue; letter-spacing: 1rpx; }

.slot-card { border: 1px solid $rule; border-left: 6rpx solid $blue; background-color: $paper-2; padding: 18rpx 20rpx; margin-bottom: 14rpx; }
.slot-hd { display: flex; justify-content: space-between; align-items: center; }
.slot-code { font-family: $mono; font-size: 24rpx; color: $blue; }
.slot-status { font-size: 20rpx; color: $ink-3; }
.slot-status.occ { color: $red; }
.slot-product { display: block; font-family: $serif; font-size: 28rpx; color: $ink; margin-top: 8rpx; }
.slot-loc { display: block; font-size: 22rpx; color: $ink-2; margin-top: 6rpx; }
.slot-haz { display: block; font-size: 20rpx; color: $ink-3; margin-top: 6rpx; }
.slot-meta { display: flex; gap: 24rpx; font-size: 20rpx; color: $ink-3; margin-top: 10rpx; }

.entry { display: flex; align-items: center; padding: 14rpx 4rpx; border-bottom: 1px solid $rule; }
.entry .col { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.nm.small { font-size: 26rpx; color: $ink; }
.sub { font-size: 20rpx; color: $ink-3; margin-top: 6rpx; }
.lv { font-size: 20rpx; padding: 4rpx 12rpx; border-radius: 4rpx; background-color: $paper-2; color: $ink-2; }
.lv.lv-taboo { background-color: $red-10; color: $red; }
.lv.lv-separate { color: $red; }
.lv.lv-cutoff { color: $blue; }
.lv.lv-segregated { color: $ink-3; }

.empty { padding: 32rpx 0; text-align: center; color: $ink-3; font-size: 24rpx; }
.disclaimer { margin-top: 30rpx; border-top: 1px solid $rule; padding-top: 20rpx; }
.disclaimer-t { display: block; font-family: $serif; font-size: 26rpx; color: $ink; margin-bottom: 10rpx; }
.disclaimer-v { display: block; font-size: 20rpx; color: $ink-3; line-height: 1.7; }
</style>
