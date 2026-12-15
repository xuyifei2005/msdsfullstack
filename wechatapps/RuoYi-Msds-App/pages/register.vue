<template>
  <view class="auth-page">
    <!-- 背景层：顶部学术蓝光晕 / 竖向纸纹 / 纸色渐变 -->
    <view class="bg-layer"></view>

    <view class="auth-shell" :style="{ paddingTop: statusBarHeight + 'px' }">
      <!-- 顶部系统标识条 -->
      <view class="topbar">
        <view class="topbar-logo">安</view>
        <view class="topbar-idblock">
          <text class="topbar-id">SAFETY-DB / SIGNUP</text>
          <text class="topbar-idsub">实验室安全数据系统 · 高校版</text>
        </view>
        <text class="topbar-ver">v{{ globalConfig.appInfo.version }}</text>
      </view>

      <!-- 品牌区：GHS 菱形标识 + 宋体标题 + 警示胶带 -->
      <view class="brand">
        <view class="ghs-mark">
          <image class="ghs-img" src="/static/images/auth/ghs-mark.png" mode="widthFix"></image>
        </view>
        <text class="brand-name">试剂簿</text>
        <text class="brand-desc">创建账户 · 危险化学品安全技术说明书管理平台</text>
        <view class="hazard-tape"></view>
      </view>

      <!-- 实验室账户登记表：编号与有效期为空白待核验 -->
      <view class="pass">
        <view class="pass-head">
          <text class="pass-title">实验室账户登记表</text>
          <text class="pass-en">REGISTRATION</text>
        </view>
        <view class="pass-body">
          <view class="pass-no">
            <text class="pass-no-key">NO.</text>
            <text> — — —</text>
            <text> · </text>
            <text class="pass-no-blank">有效期待核验</text>
          </view>
          <view class="pass-meta">单位 / 实验室　　工号 / 学号　　账户类别：档案检索</view>
          <view class="pass-bar"></view>
        </view>
      </view>

      <!-- 表单面板 -->
      <view class="panel">
        <view class="panel-head">
          <text class="panel-title">新建账户</text>
          <text class="panel-title-en">New Account</text>
        </view>

        <!-- 账号 -->
        <view class="field" :class="{ 'is-focus': focusedInput === 'username' }">
          <view class="field-head">
            <text class="field-label">账号</text>
            <text class="field-tag">ACC-01</text>
          </view>
          <view class="field-row">
            <input
              v-model="registerForm.username"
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
              v-model="registerForm.password"
              type="password"
              class="field-input"
              :class="{ 'is-focus': focusedInput === 'password' }"
              placeholder="请输入密码"
              placeholder-style="color:#B3AC9C;font-size:28rpx;"
              maxlength="20"
              @focus="focusedInput = 'password'"
              @blur="focusedInput = ''"
              @input="checkPasswordStrength"
            />
            <input
              v-else
              v-model="registerForm.password"
              type="text"
              class="field-input"
              :class="{ 'is-focus': focusedInput === 'password' }"
              placeholder="请输入密码"
              placeholder-style="color:#B3AC9C;font-size:28rpx;"
              maxlength="20"
              @focus="focusedInput = 'password'"
              @blur="focusedInput = ''"
              @input="checkPasswordStrength"
            />
            <view class="field-toggle" @click="showPassword = !showPassword">
              <uni-icons :type="showPassword ? 'eye-filled' : 'eye-slash-filled'" color="#8C8677" size="19"></uni-icons>
            </view>
          </view>

          <!-- 密码强度 -->
          <view class="strength">
            <view class="strength-bars">
              <view class="strength-bar" :class="strengthLevel > 0 ? 'is-' + strengthColor : ''"></view>
              <view class="strength-bar" :class="strengthLevel > 1 ? 'is-' + strengthColor : ''"></view>
              <view class="strength-bar" :class="strengthLevel > 2 ? 'is-' + strengthColor : ''"></view>
              <view class="strength-bar" :class="strengthLevel > 3 ? 'is-' + strengthColor : ''"></view>
            </view>
            <text class="strength-text" :style="{ color: strengthColorValue }">{{ strengthText }}</text>
          </view>
        </view>

        <!-- 确认密码 -->
        <view class="field" :class="{ 'is-focus': focusedInput === 'confirmPassword' }">
          <view class="field-head">
            <text class="field-label">确认密码</text>
            <text class="field-tag">PWD-03</text>
          </view>
          <view class="field-row">
            <input
              v-if="!showConfirmPassword"
              v-model="registerForm.confirmPassword"
              type="password"
              class="field-input"
              :class="{ 'is-focus': focusedInput === 'confirmPassword' }"
              placeholder="请再次输入密码"
              placeholder-style="color:#B3AC9C;font-size:28rpx;"
              maxlength="20"
              @focus="focusedInput = 'confirmPassword'"
              @blur="focusedInput = ''"
            />
            <input
              v-else
              v-model="registerForm.confirmPassword"
              type="text"
              class="field-input"
              :class="{ 'is-focus': focusedInput === 'confirmPassword' }"
              placeholder="请再次输入密码"
              placeholder-style="color:#B3AC9C;font-size:28rpx;"
              maxlength="20"
              @focus="focusedInput = 'confirmPassword'"
              @blur="focusedInput = ''"
            />
            <view class="field-toggle" @click="showConfirmPassword = !showConfirmPassword">
              <uni-icons :type="showConfirmPassword ? 'eye-filled' : 'eye-slash-filled'" color="#8C8677" size="19"></uni-icons>
            </view>
          </view>
        </view>

        <!-- 验证码 -->
        <view class="field" v-if="captchaEnabled" :class="{ 'is-focus': focusedInput === 'code' }">
          <view class="field-head">
            <text class="field-label">验证码</text>
            <text class="field-tag">VER-04</text>
          </view>
          <view class="field-row">
            <input
              v-model="registerForm.code"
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

        <!-- 协议勾选 -->
        <view class="agree-box" @click="agree = !agree">
          <view class="agree-check" :class="{ 'is-checked': agree }">
            <uni-icons v-if="agree" type="checkmarkempty" color="#F5F2EA" size="17"></uni-icons>
          </view>
          <view class="agree-body">
            <text class="agree-text">我已阅读并同意</text>
            <view class="agree-links">
              <text class="link" @click.stop="handleUserAgrement">《用户服务协议》</text>
              <text class="link-sep">·</text>
              <text class="link" @click.stop="handlePrivacy">《隐私政策》</text>
            </view>
          </view>
        </view>

        <!-- 注册按钮 -->
        <button
          class="btn-primary"
          hover-class="is-pressed"
          @click="handleRegister"
        >
          <text class="btn-label">注 册</text>
          <view class="btn-arrow">
            <uni-icons type="arrow-right" color="#F5F2EA" size="18"></uni-icons>
          </view>
        </button>

        <!-- 返回登录 -->
        <view class="agreements">
          <text class="agreements-text">
            已有账户？
            <text class="link" @click="handleUserLogin">返回登录</text>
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
  import { getCodeImg, register } from '@/api/login'

  export default {
    data() {
      return {
        codeUrl: "",
        captchaEnabled: true,
        globalConfig: getApp().globalData.config,
        statusBarHeight: 20,
        focusedInput: '',
        showPassword: false,
        showConfirmPassword: false,
        agree: false,
        strengthLevel: 0,
        registerForm: {
          username: "",
          password: "",
          confirmPassword: "",
          code: "",
          uuid: ""
        }
      }
    },
    computed: {
      strengthText() {
        const texts = ['强度：未设置', '强度：弱', '强度：弱', '强度：中', '强度：强']
        return texts[this.strengthLevel] || '强度：未设置'
      },
      strengthColor() {
        if (this.strengthLevel <= 1) return 'weak'
        if (this.strengthLevel <= 2) return 'medium'
        return 'strong'
      },
      strengthColorValue() {
        if (this.strengthLevel <= 1) return '#B23A32'
        if (this.strengthLevel <= 2) return '#A8752B'
        return '#4A7C59'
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
    },
    methods: {
      checkPasswordStrength() {
        const password = this.registerForm.password
        let strength = 0
        if (password.length >= 8) strength++
        if (/[a-z]/.test(password)) strength++
        if (/[A-Z]/.test(password)) strength++
        if (/[0-9]/.test(password)) strength++
        if (/[^A-Za-z0-9]/.test(password)) strength++

        this.strengthLevel = Math.min(strength, 4)
      },
      handleUserLogin() {
        this.$tab.redirectTo(`/pages/login`)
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
            this.registerForm.uuid = res.uuid
          }
        })
      },
      async handleRegister() {
        if (!this.agree) {
          this.$modal.msgError("请先同意用户协议和隐私政策")
          return
        }
        if (this.registerForm.username === "") {
          this.$modal.msgError("请输入您的账号")
        } else if (this.registerForm.password === "") {
          this.$modal.msgError("请输入您的密码")
        } else if (this.registerForm.confirmPassword === "") {
          this.$modal.msgError("请再次输入您的密码")
        } else if (this.registerForm.password !== this.registerForm.confirmPassword) {
          this.$modal.msgError("两次输入的密码不一致")
        } else if (this.registerForm.code === "" && this.captchaEnabled) {
          this.$modal.msgError("请输入验证码")
        } else {
          this.$modal.loading("注册中，请耐心等待...")
          this.register()
        }
      },
      async register() {
        register(this.registerForm).then(() => {
          this.$modal.closeLoading()
          uni.showModal({
            title: "注册申请已提交",
            content: "账号 " + this.registerForm.username + " 的注册申请已提交，需经管理员审核通过后才能登录使用。请等待审核结果。",
            showCancel: false,
            confirmText: "知道了",
            success: () => {
              uni.redirectTo({ url: `/pages/login` })
            }
          })
        }).catch(() => {
          if (this.captchaEnabled) {
            this.getCode()
          }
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
