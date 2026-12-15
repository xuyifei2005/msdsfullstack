<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <!-- 自定义导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <view class="brand">
          <text class="brand-cn">工作台</text>
          <text class="brand-en">LABORATORY SAFETY SERVICE</text>
        </view>
      </view>
    </view>

    <view class="content-area" :style="{ paddingTop: (statusBarHeight + 96) + 'px' }">

      <view class="plate">
        <text class="plate-k">SERVICE · 服务指引</text>
        <text class="plate-v">安全数据查阅、扫码识别、收藏归档与个人设置，均由下列入口进入。</text>
      </view>

      <!-- 常用服务 -->
      <view class="sec-head"><text class="t">常用服务</text><text class="l">SERVICE</text></view>
      <view class="grid">
        <view class="cell" v-for="item in serviceList" :key="item.title" @click="go(item)">
          <view class="cell-ic"><uni-icons :type="item.icon" color="#1B4F8C" size="21"></uni-icons></view>
          <text class="cell-t">{{ item.title }}</text>
          <text class="cell-d">{{ item.desc }}</text>
        </view>
      </view>

      <!-- 学习与帮助 -->
      <view class="sec-head"><text class="t">学习与帮助</text><text class="l">GUIDE</text></view>
      <view class="grid">
        <view class="cell" v-for="item in helpList" :key="item.title" @click="go(item)">
          <view class="cell-ic"><uni-icons :type="item.icon" color="#1B4F8C" size="21"></uni-icons></view>
          <text class="cell-t">{{ item.title }}</text>
          <text class="cell-d">{{ item.desc }}</text>
        </view>
      </view>

      <!-- 系统设置 -->
      <view class="sec-head"><text class="t">系统设置</text><text class="l">SETTINGS</text></view>
      <view class="grid">
        <view class="cell" v-for="item in settingsList" :key="item.title" @click="onSettings(item)">
          <view class="cell-ic"><uni-icons :type="item.icon" color="#1B4F8C" size="21"></uni-icons></view>
          <text class="cell-t">{{ item.title }}</text>
          <text class="cell-d">{{ item.desc }}</text>
        </view>
      </view>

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

      <view class="bottom-space"></view>
    </view>
  </view>
</template>

<script>
import { listNotice } from '@/api/system/notice'
import { requireLogin } from '@/utils/guard'

export default {
  data() {
    return {
      statusBarHeight: 20,
      noticeList: [],
      serviceList: [
        { title: '扫码查阅', desc: '扫描化学品二维码', icon: 'scan', path: '/pages/scan/index' },
        { title: '检索文档', desc: '按名称或 CAS 号查询', icon: 'search', path: '/pages/search/index' },
        { title: '我的收藏', desc: '已归档的收藏条目', icon: 'star-filled', path: '/pages/favorites/index' },
        { title: '查阅历史', desc: '浏览与扫码记录', icon: 'refresh-filled', path: '/pages/mine/history/index' },
        { title: '标签预览', desc: '查看危化品法定标签', icon: 'paperplane', path: '/pages/label/preview', needLogin: true },
        { title: '配伍禁忌', desc: '清单配伍与储存建议', icon: 'fire', path: '/pages/compatibility/index', needLogin: true },
        { title: '库位查询', desc: '扫码/查真实存放位置', icon: 'location-filled', path: '/pages/compatibility/locate', needLogin: true }
      ],
      helpList: [
        { title: '常见问题', desc: '使用说明与解答', icon: 'help-filled', path: '/pages/mine/help/index' },
        { title: '意见反馈', desc: '提交问题与建议', icon: 'compose', path: '/pages/mine/feedback/index', needLogin: true },
        { title: '关于我们', desc: '平台与版本信息', icon: 'info-filled', path: '/pages/mine/about/index' },
        { title: '个人信息', desc: '资料与账号安全', icon: 'person-filled', path: '/pages/mine/info/index', needLogin: true }
      ],
      settingsList: [
        { title: '应用设置', desc: '账号、缓存与数据管理', icon: 'settings-filled', path: '/pages/mine/setting/index' },
        { title: '修改密码', desc: '更新登录凭据', icon: 'auth-filled', path: '/pages/mine/pwd/index', needLogin: true },
        { title: '修改头像', desc: '更新个人图像', icon: 'camera-filled', path: '/pages/mine/avatar/index', needLogin: true },
        { title: '清理缓存', desc: '释放本地存储空间', icon: 'trash', action: 'clear' }
      ]
    };
  },
  onLoad() {
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;
  },
  onShow() {
    this.loadNotices();
  },
  methods: {
    loadNotices() {
      listNotice({ pageNum: 1, pageSize: 3 }).then(res => {
        this.noticeList = (res && res.rows) || [];
      }).catch(() => {
        this.noticeList = [];
      });
    },
    go(itemOrPath) {
      // 兼容两种调用：go('/path') 与 go({ path, needLogin })
      const isObj = typeof itemOrPath === 'object' && itemOrPath !== null;
      const path = isObj ? itemOrPath.path : itemOrPath;
      if (!path) return;
      if (isObj && itemOrPath.needLogin && !requireLogin(itemOrPath.title || '该功能', '登录后即可使用该功能。')) return;
      uni.navigateTo({
        url: path,
        fail: () => uni.showToast({ title: '页面暂不可用', icon: 'none' })
      });
    },
    openNotice(n) {
      this.go('/pages/common/notice/detail?noticeId=' + n.noticeId);
    },
    onSettings(item) {
      if (item.action === 'clear') {
        // 真实清理：保留登录态、收藏与浏览历史，仅清除其余本地缓存
        try {
          const keepKeys = ['App-Token', 'MSDS_FAVORITES', 'MSDS_HISTORY', 'baseUrl']
          const info = uni.getStorageInfoSync()
          ;(info.keys || []).forEach(k => {
            if (keepKeys.indexOf(k) === -1) uni.removeStorageSync(k)
          })
          uni.showToast({ title: '缓存清理完成', icon: 'success' })
        } catch (e) {
          uni.showToast({ title: '清理失败，请重试', icon: 'none' })
        }
        return;
      }
      this.go(item);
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

.content-area {
  position: relative;
  z-index: 1;
  padding: 0 30rpx;
}

/* 服务网格 */
.grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  border-top: 1px solid $rule;
  border-left: 1px solid $rule;
}
.cell {
  padding: 24rpx 22rpx;
  border-right: 1px solid $rule;
  border-bottom: 1px solid $rule;
  background-color: $paper-2;
}
.cell-ic { margin-bottom: 14rpx; }
.cell-t {
  display: block;
  font-family: $serif;
  font-size: 30rpx;
  letter-spacing: 2rpx;
  color: $ink;
}
.cell-d {
  display: block;
  margin-top: 8rpx;
  font-size: 21rpx;
  color: $ink-3;
}

.bottom-space { height: calc(140rpx + env(safe-area-inset-bottom)); }
</style>
