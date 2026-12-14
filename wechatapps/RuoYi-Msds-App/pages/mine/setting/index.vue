<template>
  <view class="page-container">
    <view class="glass-bg"></view>
    
    <!-- 导航栏 -->
    <view class="nav-bar">
      <view class="nav-left" @click="handleBack">
        <uni-icons type="left" color="#007AFF" size="24"></uni-icons>
      </view>
      <view class="nav-title">设置</view>
      <view class="nav-right" @click="handleUserProfile">
        <uni-icons type="compose" color="#007AFF" size="24"></uni-icons>
      </view>
    </view>

    <view class="content">
      <!-- 用户信息 -->
      <view class="user-profile" @click="handleUserProfile">
        <view class="user-avatar">
          <uni-icons type="person-filled" color="#ffffff" size="30"></uni-icons>
        </view>
        <view class="user-info">
          <view class="user-name">{{ userInfo.nickName || '管理员' }}</view>
          <view class="user-email" v-if="userInfo.email">{{ userInfo.email }}</view>
        </view>
        <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
      </view>

      <!-- 通用设置 -->
      <view class="settings-group-title">通用</view>
      <view class="settings-group">
        <view class="settings-item" @click="handleLanguage">
          <view class="settings-icon" style="background-color: #FF9500;">
            <uni-icons type="more-filled" color="#ffffff" size="18"></uni-icons> <!-- language icon substitute -->
          </view>
          <view class="settings-info">
            <view class="settings-title">语言</view>
          </view>
          <view class="settings-value">简体中文</view>
          <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
        </view>
      </view>

      <!-- 网络诊断 -->
      <view class="settings-group-title">网络诊断</view>
      <view class="settings-group">
        <view class="settings-item" @click="handleNetworkDiag">
          <view class="settings-icon" style="background-color: #007AFF;">
            <uni-icons type="wifi" color="#ffffff" size="18"></uni-icons>
          </view>
          <view class="settings-info">
            <view class="settings-title">当前后端地址</view>
            <view class="settings-subtitle api-url">{{ apiBaseUrl || '未获取' }}</view>
          </view>
          <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
        </view>

        <view class="settings-item" @click="handleTestApi">
          <view class="settings-icon" style="background-color: #34C759;">
            <uni-icons type="checkmarkempty" color="#ffffff" size="18"></uni-icons>
          </view>
          <view class="settings-info">
            <view class="settings-title">测试接口连通性</view>
            <view class="settings-subtitle">点击实测后端是否可达</view>
          </view>
          <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
        </view>

        <view class="settings-item" @click="handleResetApiCache">
          <view class="settings-icon" style="background-color: #FF9500;">
            <uni-icons type="reload" color="#ffffff" size="18"></uni-icons>
          </view>
          <view class="settings-info">
            <view class="settings-title">重置后端地址缓存</view>
            <view class="settings-subtitle">清除旧地址缓存并重新加载</view>
          </view>
          <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
        </view>
      </view>

      <!-- 数据管理 -->
      <view class="settings-group-title">数据管理</view>
      <view class="settings-group">
        <view class="settings-item" @click="handleCleanTmp">
          <view class="settings-icon" style="background-color: #32D74B;">
            <uni-icons type="trash-filled" color="#ffffff" size="18"></uni-icons>
          </view>
          <view class="settings-info">
            <view class="settings-title">缓存管理</view>
            <view class="settings-subtitle">已使用 {{ cacheSizeText }}</view>
          </view>
          <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
        </view>

        <view class="settings-item" @click="handleDataExport">
          <view class="settings-icon" style="background-color: #FF6B35;">
            <uni-icons type="upload-filled" color="#ffffff" size="18"></uni-icons>
          </view>
          <view class="settings-info">
            <view class="settings-title">数据导出</view>
            <view class="settings-subtitle">导出收藏和历史记录</view>
          </view>
          <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
        </view>
      </view>

      <!-- 安全设置 -->
      <view class="settings-group-title">安全</view>
      <view class="settings-group">
        <view class="settings-item" @click="handleToPwd">
          <view class="settings-icon" style="background-color: #8E8E93;">
            <uni-icons type="auth-filled" color="#ffffff" size="18"></uni-icons>
          </view>
          <view class="settings-info">
            <view class="settings-title">修改密码</view>
          </view>
          <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
        </view>
      </view>

      <!-- 关于 -->
      <view class="settings-group-title">关于</view>
      <view class="settings-group">
        <view class="settings-item" @click="handleToUpgrade">
          <view class="settings-icon" style="background-color: #007AFF;">
            <uni-icons type="info-filled" color="#ffffff" size="18"></uni-icons>
          </view>
          <view class="settings-info">
            <view class="settings-title">关于试剂簿</view>
            <view class="settings-subtitle">版本 1.2.0</view>
          </view>
          <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
        </view>

        <view class="settings-item" @click="handleHelpFeedback">
          <view class="settings-icon" style="background-color: #FF9500;">
            <uni-icons type="help-filled" color="#ffffff" size="18"></uni-icons>
          </view>
          <view class="settings-info">
            <view class="settings-title">帮助与反馈</view>
          </view>
          <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
        </view>
      </view>

      <!-- 危险操作 -->
      <view class="settings-group-title">危险操作</view>
      <view class="settings-group">
        <view class="settings-item danger-item" @click="handleClearAllData">
          <view class="settings-icon" style="background-color: #FF3B30;">
            <uni-icons type="trash-filled" color="#ffffff" size="18"></uni-icons>
          </view>
          <view class="settings-info">
            <view class="settings-title" style="color: #FF3B30;">清除所有数据</view>
            <view class="settings-subtitle">此操作不可恢复</view>
          </view>
          <uni-icons type="right" color="#c7c7cc" size="14"></uni-icons>
        </view>
      </view>

      <!-- 退出登录 -->
      <view class="settings-group">
        <view class="settings-item" @click="handleLogout">
          <view class="settings-icon" style="background-color: #FF3B30;">
            <uni-icons type="minus-filled" color="#ffffff" size="18"></uni-icons>
          </view>
          <view class="settings-info">
            <view class="settings-title" style="color: #FF3B30;">退出登录</view>
          </view>
        </view>
      </view>
      
      <view class="version-info">
        试剂簿 · 化学品安全技术说明书查询工具
      </view>
    </view>
  </view>
</template>

<script>
  import { mapGetters } from 'vuex'
  import cfg from '@/config'

  export default {
    computed: {
      ...mapGetters(['userInfo'])
    },
    data() {
      return {
        cacheSizeText: '0KB',
        apiBaseUrl: ''
      }
    },
    onShow() {
      this.refreshCacheSize()
      this.refreshApiBaseUrl()
    },
    methods: {
      refreshApiBaseUrl() {
        // 显示 request.js 实际使用的地址：storage 缓存优先，其次 config 锁定值
        let url = ''
        try { url = uni.getStorageSync('baseUrl') || '' } catch (e) {}
        this.apiBaseUrl = url || (cfg && cfg.baseUrl) || '(自动探测中)'
      },
      handleNetworkDiag() {
        const cached = (() => { try { return uni.getStorageSync('baseUrl') || '' } catch (e) { return '' } })()
        const ended = this.apiBaseUrl
        uni.showModal({
          title: '当前后端地址',
          content: '实际使用：' + ended + '\n本地缓存：' + (cached || '无') + '\n配置锁定：' + ((cfg && cfg.baseUrl) || '空(自动探测)'),
          showCancel: false,
          confirmText: '知道了'
        })
      },
      handleTestApi() {
        const base = this.apiBaseUrl && this.apiBaseUrl !== '(自动探测中)' ? this.apiBaseUrl : ((cfg && cfg.baseUrl) || 'https://aqzk.cn/prod-api')
        uni.showLoading({ title: '测试中...' })
        uni.request({
          url: base.replace(/\/$/, '') + '/captchaImage',
          method: 'GET',
          timeout: 10000,
          header: { isToken: false },
          success: (res) => {
            uni.hideLoading()
            if (res.statusCode === 200) {
              this.$modal.msgSuccess('连接正常（HTTP 200）')
            } else {
              this.$modal.msgError('响应异常（HTTP ' + res.statusCode + '）')
            }
          },
          fail: (err) => {
            uni.hideLoading()
            this.$modal.msgError('连接失败：' + (err.errMsg || '未知错误'))
          }
        })
      },
      handleResetApiCache() {
        this.$modal.confirm('清除本地缓存的后端地址，按最新配置重新加载？（不影响登录状态与收藏）').then(() => {
          try {
            uni.removeStorageSync('baseUrl')
            this.refreshApiBaseUrl()
            this.$modal.msgSuccess('已重置为：' + this.apiBaseUrl)
          } catch (e) {
            this.$modal.msgError('重置失败')
          }
        })
      },
      handleUserProfile() {
        this.$tab.navigateTo('/pages/mine/info/index')
      },
      handleBack() {
        this.$tab.navigateBack()
      },
      handleLanguage() {
        this.$modal.showToast('暂只支持简体中文')
      },
      handleToPwd() {
        this.$tab.navigateTo('/pages/mine/pwd/index')
      },
      handleToUpgrade() {
        this.$tab.navigateTo('/pages/mine/about/index')
      },
      refreshCacheSize() {
        try {
          const info = uni.getStorageInfoSync()
          const kb = info.currentSize || 0
          this.cacheSizeText = kb >= 1024 ? (kb / 1024).toFixed(1) + 'MB' : kb + 'KB'
        } catch (e) {
          this.cacheSizeText = '0KB'
        }
      },
      handleCleanTmp() {
        this.$modal.confirm('确定清理缓存吗？收藏、浏览历史与登录状态不会被清除。').then(() => {
          try {
            const keepKeys = ['App-Token', 'MSDS_FAVORITES', 'MSDS_HISTORY', 'baseUrl']
            const info = uni.getStorageInfoSync()
            ;(info.keys || []).forEach(k => {
              if (keepKeys.indexOf(k) === -1) uni.removeStorageSync(k)
            })
            this.refreshCacheSize()
            this.$modal.msgSuccess('缓存已清理')
          } catch (e) {
            this.$modal.msgError('清理失败，请重试')
          }
        })
      },
      handleDataExport() {
        const favorites = uni.getStorageSync('MSDS_FAVORITES') || []
        const history = uni.getStorageSync('MSDS_HISTORY') || []
        if (!favorites.length && !history.length) {
          this.$modal.showToast('暂无收藏或浏览记录可导出')
          return
        }
        const pad = n => String(n).padStart(2, '0')
        const now = new Date()
        const stamp = `${now.getFullYear()}${pad(now.getMonth() + 1)}${pad(now.getDate())}-${pad(now.getHours())}${pad(now.getMinutes())}`
        const esc = s => String(s == null ? '' : s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
        let body = `<h2>试剂簿 · 我的数据导出</h2><p>导出时间：${now.toLocaleString()}</p>`
        body += `<h3>我的收藏（${favorites.length} 条）</h3><ol>`
        favorites.forEach(f => {
          body += `<li>${esc(f.name)}${f.cas ? ' [' + esc(f.cas) + ']' : ''}${f.englishName ? '（' + esc(f.englishName) + '）' : ''}</li>`
        })
        body += `</ol><h3>浏览历史（${history.length} 条）</h3><ol>`
        history.forEach(h => {
          body += `<li>${esc(h.title)}　${esc(h.date || '')} ${esc(h.time || '')}（浏览 ${h.count || 1} 次）</li>`
        })
        body += '</ol>'
        const html = `<html xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:w="urn:schemas-microsoft-com:office:word" xmlns="http://www.w3.org/TR/REC-html40"><head><meta charset="utf-8"></head><body>${body}</body></html>`
        const filePath = `${wx.env.USER_DATA_PATH}/试剂簿-我的数据-${stamp}.doc`
        const fs = uni.getFileSystemManager()
        this.$modal.loading('正在生成文件...')
        fs.writeFile({
          filePath,
          data: html,
          encoding: 'utf8',
          success: () => {
            this.$modal.closeLoading()
            uni.openDocument({
              filePath,
              fileType: 'doc',
              showMenu: true,
              fail: () => {
                uni.setClipboardData({
                  data: body.replace(/<[^>]+>/g, ''),
                  success: () => this.$modal.msgSuccess('文件打开失败，内容已复制到剪贴板')
                })
              }
            })
          },
          fail: () => {
            this.$modal.closeLoading()
            this.$modal.msgError('导出失败，请重试')
          }
        })
      },
      handleHelpFeedback() {
        this.$tab.navigateTo('/pages/mine/help/index')
      },
      handleClearAllData() {
        this.$modal.confirm('此操作将清除本机全部收藏、浏览历史与登录状态，且不可恢复，确定继续吗？').then(() => {
          uni.clearStorageSync()
          this.$modal.msgSuccess('已清除全部本地数据')
          setTimeout(() => {
            this.$tab.reLaunch('/pages/login')
          }, 800)
        })
      },
      handleLogout() {
        this.$modal.confirm('确定注销并退出系统吗？').then(() => {
          this.$store.dispatch('LogOut').then(() => {
            this.$tab.reLaunch('/pages/login')
          })
        })
      }
    }
  }
</script>

<style lang="scss" scoped>
@import "@/static/scss/bridge.scss";
  .page-container {
    min-height: 100vh;
    background-color: #f5f5f7;
    position: relative;
    overflow: hidden;
  }

  .glass-bg {
    position: fixed;
    top: 0;
    left: 0;
    width: 100%;
    height: 100%;
    background: linear-gradient(180deg, #EFEAE0 0%, #f5f5f7 55%);
    opacity: 0.6;
    z-index: 0;
    pointer-events: none;
    animation: subtle-move 30s infinite alternate ease-in-out;
  }

  @keyframes subtle-move {
    0% {
      background-position: 0% 0%;
      transform: scale(1.02);
    }
    50% {
      transform: scale(1.0);
    }
    100% {
      background-position: 100% 100%;
      transform: scale(1.02);
    }
  }

  .nav-bar {
    height: 44px;
    background-color: rgba(255, 255, 255, 0.8);
    backdrop-filter: blur(10px);
    -webkit-backdrop-filter: blur(10px);
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 16px;
    position: sticky;
    top: 0; /* Adjust based on status bar height if needed */
    z-index: 50;
    border-bottom: 1px solid rgba(0, 0, 0, 0.1);
    /* Add status bar padding for mobile */
    padding-top: var(--status-bar-height);
    box-sizing: content-box;
  }
  
  .nav-left, .nav-right {
    width: 40px;
    display: flex;
    align-items: center;
    justify-content: center;
  }
  
  .nav-left {
    justify-content: flex-start;
  }
  
  .nav-right {
    justify-content: flex-end;
  }

  .nav-title {
    font-size: 18px;
    font-weight: bold;
    color: #000;
    flex: 1;
    text-align: center;
  }

  .content {
    padding: 16px;
    position: relative;
    z-index: 1;
    padding-bottom: calc(40px + env(safe-area-inset-bottom));
  }

  .user-profile {
    background-color: rgba(255, 255, 255, 0.8);
    backdrop-filter: blur(5px);
    -webkit-backdrop-filter: blur(5px);
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 20px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
    display: flex;
    align-items: center;
  }

  .user-avatar {
    width: 60px;
    height: 60px;
    border-radius: 30px;
    background: linear-gradient(135deg, #007AFF, #5856D6);
    display: flex;
    align-items: center;
    justify-content: center;
    margin-right: 16px;
  }

  .user-info {
    flex: 1;
  }

  .user-name {
    font-size: 20px;
    font-weight: 600;
    color: #1d1d1f;
    margin-bottom: 4px;
  }

  .user-email {
    font-size: 14px;
    color: #6e6e73;
  }

  .settings-group-title {
    font-size: 14px;
    font-weight: 600;
    color: #6e6e73;
    text-transform: uppercase;
    letter-spacing: 0.5px;
    margin: 20px 16px 8px 16px;
  }

  .settings-group {
    background-color: rgba(255, 255, 255, 0.8);
    backdrop-filter: blur(5px);
    -webkit-backdrop-filter: blur(5px);
    border-radius: 12px;
    margin-bottom: 20px;
    box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
    overflow: hidden;
  }

  .settings-item {
    display: flex;
    align-items: center;
    padding: 16px;
    border-bottom: 1px solid rgba(0, 0, 0, 0.05);
    transition: all 0.2s ease;
    
    &:last-child {
      border-bottom: none;
    }

    &:active {
      background-color: rgba(0, 0, 0, 0.05);
    }
  }

  .settings-icon {
    width: 32px;
    height: 32px;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    margin-right: 12px;
  }

  .settings-info {
    flex: 1;
  }

  .settings-title {
    font-size: 16px;
    font-weight: 500;
    color: #1d1d1f;
    margin-bottom: 2px;
  }

  .settings-subtitle {
    font-size: 14px;
    color: #6e6e73;
  }

  .settings-subtitle.api-url {
    font-size: 13px;
    word-break: break-all;
    line-height: 1.4;
  }

  .settings-value {
    font-size: 16px;
    color: #6e6e73;
    margin-right: 8px;
  }

  .version-info {
    text-align: center;
    padding: 20px;
    color: #8e8e93;
    font-size: 14px;
  }

  .custom-row {
    display: flex;
    gap: 8px;
    align-items: center;
    padding: 12px 16px;
  }
</style>
