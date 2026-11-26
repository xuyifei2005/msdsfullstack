import { getToken } from '@/utils/auth'

/**
 * 需登录动作守卫
 *
 * 游客可浏览 MSDS 百科，但下载、分享、收藏等动作必须登录。
 * 未登录时弹出引导（去登录 / 去注册），返回 false 表示动作已被拦截。
 *
 * @param {String} desc 动作描述，如「下载 MSDS 文档」
 * @returns {Boolean} true=已登录可继续，false=已拦截
 */
export function requireLogin(desc) {
  if (getToken()) {
    return true
  }
  uni.showModal({
    title: '需要登录',
    content: (desc || '该功能') + '需要登录账号后使用。注册即可免费查阅，续费后解锁全部结果。',
    confirmText: '去登录',
    cancelText: '去注册',
    success: (res) => {
      if (res.confirm) {
        uni.navigateTo({ url: '/pages/login' })
      } else if (res.cancel) {
        uni.navigateTo({ url: '/pages/register' })
      }
    }
  })
  return false
}

/**
 * 续费引导：非会员用户触发配额限制时提示
 * @param {String} message 后端返回的配额提示语
 */
export function promptRenew(message) {
  uni.showModal({
    title: '免费额度已用完',
    content: (message || '免费用户单次最多查看 3 条结果，续费后可查看全部内容。') + '可在线自助开通会员。',
    showCancel: true,
    confirmText: '知道了',
    cancelText: '去开通会员',
    success: (res) => {
      if (res.cancel) {
        uni.navigateTo({ url: '/pages/mine/renew' })
      }
    }
  })
}
