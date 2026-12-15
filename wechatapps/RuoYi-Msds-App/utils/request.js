import store from '@/store'
import cfg from '@/config'
import { getToken } from '@/utils/auth'
import errorCode from '@/utils/errorCode'
import { toast, showConfirm, tansParams } from '@/utils/common'

let timeout = 10000
let detecting = null

const normalize = (u) => (u && u.startsWith('http')) ? u : (u ? 'http://' + u : '')

const ensureBaseUrl = async () => {
  if (cfg.baseUrl) return cfg.baseUrl
  if (!detecting) {
    detecting = new Promise((resolve) => {
      const list = (cfg.baseUrlList || []).map(normalize)
      const cached = uni.getStorageSync('baseUrl')
      if (cached) {
        cfg.baseUrl = normalize(cached)
        detecting = null
        resolve(cfg.baseUrl)
        return
      }
      const tryNext = (i) => {
        if (i >= list.length) {
          cfg.baseUrl = list[0] || ''
          detecting = null
          resolve(cfg.baseUrl)
          return
        }
        const candidate = list[i]
        uni.request({
          method: 'get',
          timeout: 1500,
          url: candidate + '/captchaImage',
          header: { isToken: false },
          dataType: 'json'
        }).then(r => {
          const [, res] = r
          if (res && res.statusCode === 200) {
            cfg.baseUrl = candidate
            uni.setStorageSync('baseUrl', candidate)
            detecting = null
            resolve(candidate)
          } else {
            tryNext(i + 1)
          }
        }).catch(() => tryNext(i + 1))
      }
      tryNext(0)
    })
  }
  return detecting
}

const getList = () => (cfg.baseUrlList || []).map(normalize)
const detectOne = (u) => new Promise((resolve) => {
  uni.request({ method: 'get', timeout: 1500, url: u + '/captchaImage', header: { isToken: false }, dataType: 'json' })
    .then(r => { const [, res] = r; resolve(!!(res && res.statusCode === 200)) })
    .catch(() => resolve(false))
})

const request = options => {
  // 是否需要设置 token
  const isToken = (options.headers || {}).isToken === false
  // 静默请求：后台预加载类接口（如公告）失败时不弹错误提示或登录过期弹窗
  const silent = options.silent === true
  options.header = options.header || {}
  if (getToken() && !isToken) {
    options.header['Authorization'] = 'Bearer ' + getToken()
  }
  // get请求映射params参数
  if (options.params) {
    let url = options.url + '?' + tansParams(options.params)
    url = url.slice(0, -1)
    options.url = url
  }
  return new Promise(async (resolve, reject) => {
    await ensureBaseUrl()
    const send = () => uni.request({
        method: options.method || 'get',
        timeout: options.timeout ||  timeout,
        url: options.baseUrl || cfg.baseUrl + options.url,
        data: options.data,
        header: options.header,
        dataType: 'json'
      })
    // 网络层瞬时错误重试：iOS 微信 Cronet 偶发 ERR_CONNECTION_RESET（errno 600001），微信官方建议增加重试
    const sendWithRetry = async (maxRetry = 2) => {
      let last = null
      for (let i = 0; i <= maxRetry; i++) {
        last = await send()
        const e = last && last[0]
        if (!e) return last
        const msg = (e.errMsg || e.message || '')
        if (!/CONNECTION_RESET|CONNECTION_ABORTED|NETWORK_ERROR|timeout/i.test(msg)) return last
        if (i < maxRetry) {
          console.warn('[REQ_RETRY] url=' + (options.baseUrl || cfg.baseUrl + options.url), 'attempt=' + (i + 1), msg)
          await new Promise(r => setTimeout(r, 300 * (i + 1)))
        }
      }
      return last
    }
    sendWithRetry().then(response => {
        let [error, res] = response
        if (error) {
          console.error('[REQ_FAIL] url=' + (options.baseUrl || cfg.baseUrl + options.url), 'error=', error)
          const list = getList()
          const idx = Math.max(0, list.indexOf(normalize(cfg.baseUrl)))
          const tryNext = async (i) => {
            if (i >= list.length) {
              const detail = (error && error.errMsg) || (error && error.message) || ''
              console.error('[REQ_FAIL_FINAL]', detail)
              toast('后端接口连接异常' + (detail ? ': ' + detail : ''))
              reject('后端接口连接异常: ' + detail)
              return
            }
            const candidate = list[i]
            const ok = await detectOne(candidate)
            if (ok) {
              cfg.baseUrl = candidate
              uni.setStorageSync('baseUrl', candidate)
              sendWithRetry().then(r => resolve(r[1].data)).catch(e => reject(e))
            } else {
              tryNext(i + 1)
            }
          }
          tryNext(idx + 1)
          return
        }
        const code = res.data.code || 200
        const msg = errorCode[code] || res.data.msg || errorCode['default']
        if (code === 401) {
          if (!silent) {
            showConfirm('登录状态已过期，您可以继续留在该页面，或者重新登录?').then(res => {
              if (res.confirm) {
                store.dispatch('LogOut').then(res => {
                  uni.reLaunch({ url: '/pages/login' })
                })
              }
            })
          }
          reject('无效的会话，或者会话已过期，请重新登录。')
        } else if (code === 500) {
          if (!silent) toast(msg)
          reject('500')
        } else if (code !== 200) {
          if (!silent) toast(msg)
          reject(code)
        }
        resolve(res.data)
      })
      .catch(error => {
        let { message } = error
        if (message === 'Network Error') {
          message = '后端接口连接异常'
        } else if (message.includes('timeout')) {
          message = '系统接口请求超时'
        } else if (message.includes('Request failed with status code')) {
          message = '系统接口' + message.substr(message.length - 3) + '异常'
        }
        if (!silent) toast(message)
        reject(error)
      })
  })
}
export default request
