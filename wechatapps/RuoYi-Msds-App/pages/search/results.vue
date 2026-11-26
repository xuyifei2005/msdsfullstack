<template>
  <view class="page-container">
    <view class="paper-grain"></view>
    <view class="redirect-box">
      <text class="redirect-t">正在打开 MSDS 文档库…</text>
      <text class="redirect-s">检索结果已统一由「全部功能模块」页承载（含全部 / 易制毒 / 易制爆 / 剧毒 / 一般 分类标签）</text>
    </view>
  </view>
</template>

<script>
/**
 * 旧「搜索结果」页
 *
 * <p>2026-11-22 起，检索结果统一由 pages/msds/all 承载（带监管分类标签页与免费配额提示），
 * 本页保留为跳转入口，兼容历史链接与微信会话分享。</p>
 */
export default {
  onLoad(options) {
    const keyword = options && options.keyword ? decodeURIComponent(options.keyword) : '';
    const url = keyword
      ? '/pages/msds/all?keyword=' + encodeURIComponent(keyword)
      : '/pages/msds/all';
    uni.redirectTo({ url: url });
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
.redirect-box {
  position: relative;
  z-index: 1;
  padding: 200rpx 60rpx 0;
  text-align: center;
}
.redirect-t {
  display: block;
  font-family: $serif;
  font-size: 30rpx;
  letter-spacing: 3rpx;
  color: $ink;
}
.redirect-s {
  display: block;
  margin-top: 18rpx;
  font-size: 23rpx;
  line-height: 1.8;
  color: $ink-3;
}
</style>
