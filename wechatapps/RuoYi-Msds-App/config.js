// H5 生产环境使用同源 Nginx 代理，避免局域网地址和 HTTPS 混合内容请求。
let isH5Production = false
// #ifdef H5
isH5Production = process.env.NODE_ENV === 'production'
// #endif

// 生产环境接口域名（小程序正式版 / 体验版唯一出口）
// ⚠ 必须已在微信后台配置为 request / downloadFile / uploadFile / 业务域名，
//   且域名已完成 ICP 备案、证书在有效期内。
// ⚠ 必须带 /prod-api 前缀：线上 Nginx 只把 /prod-api/ 反代到后端（去前缀转发），
//   根路径 /system/** 会被 SPA 兜底返回 H5 的 index.html，小程序拿到 HTML 会全部解析失败。
//   微信后台合法域名只校验域名（https://aqzk.cn），不校验路径，加前缀无需改白名单。
const PROD_BASE_URL = 'https://aqzk.cn/prod-api'

// ===== 强制线上开关（关键，勿随意改）=====
// true  = 所有环境一律走 PROD_BASE_URL：小程序开发版/体验版/正式版 + H5。
//         不再依赖 NODE_ENV / envVersion 等隐式判断，彻底杜绝「发布包因环境判断失误
//         回退到局域网地址」导致的线上「后端接口连接异常」。请保持 true。
// false = 仅在需要连本机局域网后端调试时临时改为 false，并按需调整下方 DEV_BASE_URL_LIST。
const FORCE_PROD = true

// 本地调试候选地址（仅 FORCE_PROD = false 时生效）
const DEV_BASE_URL_LIST = [
  'http://192.168.0.114:18081', // 手机真机同 Wi-Fi（宿主机 18081 -> 容器 8080）
  'http://localhost:18081',     // PC 模拟器 / 微信开发者工具
  'http://192.168.0.114:180/prod-api' // Nginx 统一入口备用
]

// 锁定地址：非空时 request.js 会跳过所有探测直接使用。
// 小程序端 FORCE_PROD=true 时恒为线上地址；H5 生产沿用同源相对路径（Nginx 代理）。
const LOCKED_BASE_URL = FORCE_PROD ? PROD_BASE_URL : ''

// 应用全局配置
module.exports = {
  // 候选列表：FORCE_PROD=true 时只有线上地址，绝不回退局域网
  baseUrlList: FORCE_PROD ? [PROD_BASE_URL] : DEV_BASE_URL_LIST,
  // 锁定地址：小程序非空直连线上；H5 生产使用同源 /prod-api
  baseUrl: isH5Production ? '/prod-api' : LOCKED_BASE_URL,

  // 应用信息
  appInfo: {
    // 应用名称
    name: "试剂簿",
    // 应用版本（与 manifest.json versionName 保持一致，便于「关于我们」页展示）
    version: "1.2.1",
    // 游客（未登录）免费查询次数：用户输入关键词主动发起的查询累计到该次数后引导登录。
    // 计数按本机 storage 累计，登录用户不受限；高级功能（文档生成/分享、标签、配伍、库位）仍需登录。
    guestFreeQueries: 2,
    // 会员/付费入口总开关（首版提审关闭）：
    // 个人主体无法开通微信支付，且后端无兑换码闭环；关闭后隐藏首页/我的/检索页全部会员、续费入口与配额营销条，
    // 小程序以「免费查询工具」定位过审。待企业主体+微信支付/虚拟支付资质就绪后改为 true 并重新发版。
    memberEnabled: false,
    // 是否在登录页展示「立即注册」入口
    // ⚠ 前端开关只控制入口显隐，真正的闸门在后端 sys_config.sys.account.registerUser。
    //   提审期间两处必须同时开启，否则会出现「入口能点、注册被拒」：
    //   UPDATE sys_config SET config_value='true' WHERE config_key='sys.account.registerUser';
    allowRegister: true,
    // 应用logo
    logo: "/static/logo_new.png",
    // 官方网站（web-view 打开，必须 HTTPS 且已配置业务域名）
    site_url: "https://aqzk.cn",
    // 政策协议（必须自有域名页面，禁止使用第三方模板；aqzk.cn 需配进「业务域名」）
    // 用 .html 后缀：文件 docker cp 到 Nginx 站点根目录后，try_files 直接命中，
    // 不依赖 Nginx 精确匹配 location（干净路径 /privacy 由 Nginx 精确匹配兜底，两种都可访问）。
    agreements: [{
        title: "隐私政策",
        url: "https://aqzk.cn/privacy.html"
      },
      {
        title: "用户服务协议",
        url: "https://aqzk.cn/terms.html"
      }
    ]
  }
}
