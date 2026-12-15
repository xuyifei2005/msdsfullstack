<template>
  <view class="page-container">
    <view class="paper-grain"></view>

    <!-- 自定义导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="nav-inner">
        <text class="brand-cn">我的</text>
        <view class="nav-btn" @click="handleToInfo">
          <uni-icons type="compose" color="#1C1B18" size="18"></uni-icons>
        </view>
      </view>
    </view>

    <view class="content-area" :style="{ paddingTop: (statusBarHeight + 96) + 'px' }">

      <!-- 用户档案 -->
      <view class="profile" @click="handleToInfo">
        <view class="avatar">
          <image v-if="avatar" :src="avatar" class="avatar-img" mode="aspectFill"></image>
          <text v-else class="avatar-ch">{{ (name || '?').charAt(0) }}</text>
        </view>
        <view class="who">
          <text class="who-name">{{ name || '点击登录' }}</text>
          <text class="who-sub">{{ name ? '已登录账号 · 档案同步开启' : '登录后可同步收藏与查阅记录' }}</text>
        </view>
        <uni-icons type="arrow-right" color="#C7BFA9" size="14"></uni-icons>
      </view>

      <!-- 常用功能 -->
      <view class="sec-head"><text class="t">常用功能</text><text class="l">COLLECTION</text></view>
      <view class="rows">
        <view class="row" v-for="item in funcList" :key="item.title" @click="onFunc(item)">
          <view class="row-ic"><uni-icons :type="item.icon" color="#1B4F8C" size="19"></uni-icons></view>
          <text class="row-t">{{ item.title }}</text>
          <text class="row-d">{{ item.desc }}</text>
          <uni-icons type="arrow-right" color="#C7BFA9" size="14" class="tail"></uni-icons>
        </view>
      </view>

      <!-- 设置 -->
      <view class="sec-head"><text class="t">设置</text><text class="l">SETTINGS</text></view>
      <view class="rows">
        <view class="row" v-for="item in setList" :key="item.title" @click="onFunc(item)">
          <view class="row-ic"><uni-icons :type="item.icon" color="#1B4F8C" size="19"></uni-icons></view>
          <text class="row-t">{{ item.title }}</text>
          <text class="row-d">{{ item.desc }}</text>
          <uni-icons type="arrow-right" color="#C7BFA9" size="14" class="tail"></uni-icons>
        </view>
      </view>

      <!-- 退出 -->
      <view class="logout" @click="handleLogout">退出登录</view>

      <view class="bottom-space"></view>
    </view>
  </view>
</template>

<script>
import { getToken } from '@/utils/auth'
import config from '@/config'

export default {
  data() {
    return {
      statusBarHeight: 20,
      funcList: [
        { title: '会员中心', desc: '订阅状态与续费', icon: 'medal-filled', path: '/pages/mine/member' },
        { title: '我的收藏', desc: '已归档的收藏条目', icon: 'star-filled', path: '/pages/favorites/index' },
        { title: '浏览历史', desc: '历史查阅记录', icon: 'eye-filled', path: '/pages/mine/history/index' },
        { title: '修改密码', desc: '更新登录凭据', icon: 'auth-filled', path: '/pages/mine/pwd/index' }
      ].filter(item => item.path !== '/pages/mine/member' || config.appInfo.memberEnabled !== false),
      setList: [
        { title: '应用设置', desc: '账号、缓存与数据管理', icon: 'settings-filled', path: '/pages/mine/setting/index' },
        { title: '意见反馈', desc: '提交问题与建议', icon: 'compose', path: '/pages/mine/feedback/index' },
        { title: '常见问题', desc: '使用说明与解答', icon: 'help-filled', path: '/pages/mine/help/index' },
        { title: '关于我们', desc: '平台与版本信息', icon: 'info-filled', path: '/pages/mine/about/index' }
      ]
    };
  },
  computed: {
    name() {
      return this.$store.state.user.name;
    },
    avatar() {
      return this.$store.state.user.avatar;
    }
  },
  onLoad() {
    const systemInfo = uni.getSystemInfoSync();
    this.statusBarHeight = systemInfo.statusBarHeight || 20;
  },
  methods: {
    handleToInfo() {
      if (!this.name) {
        this.$tab.reLaunch('/pages/login');
        return;
      }
      this.$tab.navigateTo('/pages/mine/info/index');
    },
    onFunc(item) {
      if (!item.path) return;
      if (item.path === '/pages/mine/pwd/index' && !this.name) {
        this.$modal.msgError('请先登录');
        return;
      }
      this.$tab.navigateTo(item.path);
    },
    handleLogout() {
      if (!getToken()) {
        this.$modal.msgError('尚未登录');
        return;
      }
      this.$modal.confirm('确定注销并退出系统吗？').then(() => {
        this.$store.dispatch('LogOut').then(() => {
          this.$tab.reLaunch('/pages/login');
        });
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
.brand-cn {
  font-family: $serif;
  font-size: 38rpx;
  font-weight: 600;
  letter-spacing: 6rpx;
  color: $ink;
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

.content-area {
  position: relative;
  z-index: 1;
  padding: 0 30rpx;
}

/* 用户档案 */
.profile {
  display: flex;
  align-items: center;
  margin-top: 34rpx;
  padding: 26rpx 24rpx;
  border: 1px solid $rule;
  background-color: $paper-2;
}
.avatar {
  width: 96rpx;
  height: 96rpx;
  border-radius: 50%;
  border: 1px solid $rule-2;
  background-color: $paper-3;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex: 0 0 auto;
}
.avatar-img { width: 100%; height: 100%; }
.avatar-ch {
  font-family: $serif;
  font-size: 40rpx;
  color: $ink-2;
}
.who {
  flex: 1;
  min-width: 0;
  margin-left: 22rpx;
}
.who-name {
  display: block;
  font-family: $serif;
  font-size: 34rpx;
  letter-spacing: 3rpx;
  color: $ink;
}
.who-sub {
  display: block;
  margin-top: 10rpx;
  font-size: 21rpx;
  color: $ink-3;
}

/* 功能行 */
.rows {
  border-top: 1px solid $rule;
  border-bottom: 1px solid $rule;
}
.row {
  display: flex;
  align-items: center;
  padding: 24rpx 2rpx;
  border-bottom: 1px solid $rule;
}
.row:last-child { border-bottom: none; }
.row-ic {
  width: 52rpx;
  height: 52rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid $rule-2;
  border-radius: $radius;
  flex: 0 0 auto;
}
.row-t {
  font-family: $serif;
  font-size: 30rpx;
  letter-spacing: 2rpx;
  color: $ink;
  margin-left: 18rpx;
}
.row-d {
  flex: 1;
  text-align: right;
  font-size: 21rpx;
  color: $ink-3;
  margin-left: 12rpx;
}
.tail { margin-left: 12rpx; flex: 0 0 auto; }

/* 退出 */
.logout {
  margin-top: 48rpx;
  padding: 24rpx 0;
  text-align: center;
  font-size: 27rpx;
  letter-spacing: 4rpx;
  color: $red;
  border: 1px solid rgba(178, 58, 50, 0.4);
  border-radius: $radius;
  background-color: rgba(178, 58, 50, 0.04);
}

.bottom-space { height: calc(140rpx + env(safe-area-inset-bottom)); }
</style>
