<template>
  <view class="auth-page">
    <!-- 背景层：顶部学术蓝光晕 / 竖向纸纹 / 纸色渐变 -->
    <view class="bg-layer"></view>

    <view class="auth-shell" :style="{ paddingTop: statusBarHeight + 'px' }">
      <!-- 顶部系统标识条 -->
      <view class="topbar">
        <view class="topbar-logo">安</view>
        <view class="topbar-idblock">
          <text class="topbar-id">SAFETY-DB / MSDS</text>
          <text class="topbar-idsub">实验室安全数据系统 · 高校版</text>
        </view>
        <text class="topbar-ver">v{{ globalConfig.appInfo.version }}</text>
      </view>

      <!-- 品牌区：GHS 菱形标识 + 宋体标题 + 警示胶带 -->
      <view class="brand">
        <view class="ghs-mark">
          <image class="ghs-img" src="/static/images/auth/ghs-mark.png" mode="widthFix"></image>
        </view>
        <text class="brand-name">安全智库</text>
        <text class="brand-desc">危险化学品安全技术说明书 · 检索与合规管理</text>
        <view class="hazard-tape"></view>
      </view>

      <!-- 实验室安全准入证：证号与有效期为空白待核验 -->
      <view class="pass">
        <view class="pass-head">
          <text class="pass-title">实验室安全准入证</text>
          <text class="pass-en">LAB ACCESS</text>
        </view>
        <view class="pass-body">
          <view class="pass-no">
            <text class="pass-no-key">NO.</text>
            <text> — — —</text>
            <text> · </text>
            <text class="pass-no-blank">有效期待核验</text>
          </view>
          <view class="pass-meta">单位 / 实验室　　工号 / 学号　　准入类别：化学品操作</view>
          <view class="pass-bar"></view>
        </view>
      </view>

      <!-- 表单面板 -->
      <view class="panel">
        <view class="panel-head">
          <text class="panel-title">身份验证</text>
          <text class="panel-title-en">Authenticate</text>
        </view>

        <!-- 账号 -->
        <view class="field" :class="{ 'is-focus': focusedInput === 'username' }">
          <view class="field-head">
            <text class="field-label">账号</text>
            <text class="field-tag">ACC-01</text>
          </view>
          <view class="field-row">
            <input
              v-model="loginForm.username"
              class="field-input"
              :class="{ 'is-focus': focusedInput === 'username' }"
              type="text"
              placeholder="请输入账号"
              placeholder-style="color:#B3AC9C;font-size:28rpx;"
              maxlength="30"
              @focus="focusedInput = 'username'"
              @blur="focusedInput = ''"
            />
          </view>
        </view>

        <!-- 密码 -->
        <view class="field" :class="{ 'is-focus': focusedInput === 'password' }">
          <view class="field-head">
            <text class="field-label">密码</text>
            <text class="field-tag">PWD-02</text>
          </view>
          <view class="field-row">
            <input
              v-if="!showPassword"
              v-model="loginForm.password"
              type="password"
              class="field-input"
              :class="{ 'is-focus': focusedInput === 'password' }"
              placeholder="请输入密码"
              placeholder-style="color:#B3AC9C;font-size:28rpx;"
              maxlength="20"
              @focus="focusedInput = 'password'"
              @blur="focusedInput = ''"
            />
            <input
              v-else
              v-model="loginForm.password"
              type="text"
              class="field-input"
              :class="{ 'is-focus': focusedInput === 'password' }"
              placeholder="请输入密码"
              placeholder-style="color:#B3AC9C;font-size:28rpx;"
              maxlength="20"
              @focus="focusedInput = 'password'"
              @blur="focusedInput = ''"
            />
            <view class="field-toggle" @click="togglePassword">
              <uni-icons :type="showPassword ? 'eye-filled' : 'eye-slash-filled'" color="#8C8677" size="19"></uni-icons>
            </view>
          </view>
        </view>

        <!-- 验证码 -->
        <view class="field" v-if="captchaEnabled" :class="{ 'is-focus': focusedInput === 'code' }">
          <view class="field-head">
            <text class="field-label">验证码</text>
            <text class="field-tag">VER-03</text>
          </view>
          <view class="field-row">
            <input
              v-model="loginForm.code"
              type="number"
              class="field-input"
              :class="{ 'is-focus': focusedInput === 'code' }"
              placeholder="请输入验证码"
              placeholder-style="color:#B3AC9C;font-size:28rpx;"
              maxlength="4"
              @focus="focusedInput = 'code'"
              @blur="focusedInput = ''"
            />
            <view class="captcha-plate" hover-class="opacity-hover" @click="getCode">
              <image class="captcha-img" :src="codeUrl" mode="aspectFit"></image>
            </view>
          </view>
        </view>

        <!-- 登录按钮 -->
        <button
          class="btn-primary"
          hover-class="is-pressed"
          @click="handleLogin"
        >
          <text class="btn-label">登 录</text>
          <view class="btn-arrow">
            <uni-icons type="arrowright" color="#F5F2EA" size="18"></uni-icons>
          </view>
        </button>

        <!-- 协议 -->
        <view class="agreements">
          <text class="agreements-text">登录即代表您已阅读并同意</text>
          <view class="agreements-links">
            <text class="link" @click="handleUserAgrement">《用户服务协议》</text>
            <text class="link-sep">·</text>
            <text class="link" @click="handlePrivacy">《隐私政策》</text>
          </view>
        </view>

        <!-- 注册入口 -->
        <view class="agreements" v-if="register">
          <text class="agreements-text">
            还没有账号？
            <text class="link" @click="handleUserRegister">立即注册</text>
          </text>
        </view>
      </view>

      <!-- 页脚 -->
      <view class="footer">
        <view class="footer-rule"></view>
        <view class="footer-row">
          <text class="footer-left">{{ globalConfig.appInfo.name }} · v{{ globalConfig.appInfo.version }}</text>
          <text class="footer-right">GB/T 16483 · 16 部分</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
  import { getCodeImg } from '@/api/login'
  import { getToken } from '@/utils/auth'
  import cfg from '@/config'

  export default {
    data() {
      return {
        codeUrl: "",
        captchaEnabled: true,
        // 注册入口开关，与后端 sys_config.sys.account.registerUser 同步（见 config.js）
        register: !!(cfg.appInfo.allowRegister),
        globalConfig: getApp().globalData.config,
        statusBarHeight: 20,
        focusedInput: '',      // 当前聚焦的输入框
        showPassword: false,
        loginForm: {
          username: "",
          password: "",
          code: "",
          uuid: ""
        }
      }
    },
    created() {
      this.getCode()
    },
    onLoad() {
      try {
        const info = uni.getSystemInfoSync()
        this.statusBarHeight = info.statusBarHeight || 20
      } catch (e) {
        this.statusBarHeight = 20
      }
      //#ifdef H5
      if (getToken()) {
        this.$tab.reLaunch('/pages/index')
      }
      //#endif
    },
    methods: {
      togglePassword() {
        this.showPassword = !this.showPassword
      },
      handleUserRegister() {
        this.$tab.redirectTo(`/pages/register`)
      },
      handlePrivacy() {
        let site = this.globalConfig.appInfo.agreements[0]
        this.$tab.navigateTo(`/pages/common/webview/index?title=${site.title}&url=${site.url}`)
      },
      handleUserAgrement() {
        let site = this.globalConfig.appInfo.agreements[1]
        this.$tab.navigateTo(`/pages/common/webview/index?title=${site.title}&url=${site.url}`)
      },
      getCode() {
        getCodeImg().then(res => {
          this.captchaEnabled = res.captchaEnabled === undefined ? true : res.captchaEnabled
          if (this.captchaEnabled) {
            this.codeUrl = 'data:image/gif;base64,' + res.img
            this.loginForm.uuid = res.uuid
          }
        })
      },
      async handleLogin() {
        if (this.loginForm.username === "") {
          this.$modal.msgError("请输入账号")
        } else if (this.loginForm.password === "") {
          this.$modal.msgError("请输入密码")
        } else if (this.loginForm.code === "" && this.captchaEnabled) {
          this.$modal.msgError("请输入验证码")
        } else {
          this.$modal.loading("登录中，请耐心等待...")
          this.pwdLogin()
        }
      },
      async pwdLogin() {
        this.$store.dispatch('Login', this.loginForm).then(() => {
          this.$modal.closeLoading()
          this.loginSuccess()
        }).catch(() => {
          if (this.captchaEnabled) {
            this.getCode()
          }
        })
      },
      loginSuccess(result) {
        this.$store.dispatch('GetInfo').then(res => {
          this.$tab.reLaunch('/pages/index')
        })
      }
    }
  }
</script>

<!-- 页面级背景必须用非 scoped 样式块，scoped 下的 page 选择器不会生效 -->
<style lang="scss">
  page {
    background-color: #F2EFE7;
    background-image: linear-gradient(180deg, #F6F3EB 0%, #EDE9DE 100%);
  }
</style>

<style lang="scss" scoped>
  @import '@/static/scss/auth-pass.scss';
</style>
