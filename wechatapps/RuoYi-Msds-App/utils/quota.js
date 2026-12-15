import { getToken } from '@/utils/auth'
import config from '@/config'

// 游客（未登录）免费查询次数，按本机 storage 累计；登录用户不受限。
// 计数只记录「用户主动输入关键词发起的查询」，浏览/分类切换/加载更多不计入。
const GUEST_QUERY_COUNT_KEY = 'MSDS_GUEST_QUERY_COUNT'

/** 免费查询额度：优先取配置，缺省 2 次 */
export function getGuestFreeLimit() {
  const v = parseInt(config.appInfo && config.appInfo.guestFreeQueries, 10)
  return v > 0 ? v : 2
}

/** 已使用的游客查询次数 */
export function getGuestQueryCount() {
  const v = parseInt(uni.getStorageSync(GUEST_QUERY_COUNT_KEY), 10)
  return v > 0 ? v : 0
}

/** 游客剩余免费次数（登录用户返回 Infinity） */
export function getGuestRemaining() {
  if (getToken()) return Infinity
  return Math.max(0, getGuestFreeLimit() - getGuestQueryCount())
}

/**
 * 查询配额守卫：在任何「用户输入关键词发起查询」的动作前调用。
 * - 已登录：直接放行，不计数、不限量。
 * - 游客未超额：计数 +1，放行。
 * - 游客已超额：弹登录引导，返回 false 拦截本次查询。
 * @param {String} desc 被拦截时展示的动作描述
 * @returns {Boolean} true=可继续查询，false=已拦截
 */
export function checkQueryQuota(desc) {
  // 登录用户完全不限量
  if (getToken()) return true

  const used = getGuestQueryCount()
  const limit = getGuestFreeLimit()
  if (used < limit) {
    uni.setStorageSync(GUEST_QUERY_COUNT_KEY, used + 1)
    return true
  }

  // 超额：引导登录。会员入口关闭时文案不得出现"续费"等与实际不符的引导。
  const memberEnabled = config.appInfo.memberEnabled !== false
  const tip = memberEnabled
    ? '免费查询 ' + limit + ' 次已用完，登录后解锁不限量查询与文档生成、分享、标签打印等全部功能。'
    : '免费查询 ' + limit + ' 次已用完，登录后即可不限量查询，并使用文档生成与分享、标签预览、配伍禁忌、库位查询等功能。'
  uni.showModal({
    title: '登录后继续查询',
    content: (desc || '查询') + '：游客免费查询 ' + limit + ' 次已用完。' + tip,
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
