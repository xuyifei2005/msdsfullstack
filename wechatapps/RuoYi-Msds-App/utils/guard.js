import { getToken } from '@/utils/auth'
import config from '@/config'

/**
 * 需登录动作守卫
 *
 * 游客可浏览 MSDS 百科，但下载、分享、收藏等动作必须登录。
 * 未登录时弹出引导（去登录 / 去注册），返回 false 表示动作已被拦截。
 *
 * @param {String} desc 动作描述，如「下载 MSDS 文档」
 * @param {String} [tip] 可选的补充说明（默认按会员开关给出通用引导）
 * @returns {Boolean} true=已登录可继续，false=已拦截
 */
export function requireLogin(desc, tip) {
  if (getToken()) {
    return true
  }
  // 首版会员入口关闭时，提示语不得出现"续费解锁"等与实际功能不符的引导
  const memberEnabled = config.appInfo.memberEnabled !== false
  const defaultTip = memberEnabled
    ? '注册即可免费查阅，续费后解锁全部结果。'
    : '注册后即可使用收藏、查阅历史等功能。'
  uni.showModal({
    title: '需要登录',
    content: (desc || '该功能') + '需要登录账号后使用。' + (tip || defaultTip),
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
 * 页面级登录守卫：游客进入"必须登录"的页面（意见反馈/个人信息/修改密码/修改头像）时，
 * 弹窗引导去登录或注册，并自动返回上一页，避免页面内接口 401 弹出"登录状态已过期"。
 * @param {String} desc 功能描述，如「意见反馈」
 * @returns {Boolean} true=已登录可继续，false=已拦截
 */
export function requireLoginPage(desc) {
  if (getToken()) {
    return true
  }
  uni.showModal({
    title: '需要登录',
    content: (desc || '该功能') + '需要登录账号后使用。',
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
  const pages = getCurrentPages()
  setTimeout(() => {
    if (pages.length > 1) {
      uni.navigateBack()
    } else {
      uni.switchTab({ url: '/pages/mine/index' })
    }
  }, 50)
  return false
}

/**
 * 续费引导：非会员用户触发配额限制时提示
 * @param {String} message 后端返回的配额提示语
 */
export function promptRenew(message) {
  // 首版关闭会员体系时，只做温和告知，不提供"去开通会员"入口（该函数当前无调用方，保留防御）
  if (config.appInfo.memberEnabled === false) {
    uni.showModal({
      title: '提示',
      content: message || '当前为免费查询版本，可通过"加载更多"浏览全部结果。',
      showCancel: false,
      confirmText: '知道了'
    })
    return
  }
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
