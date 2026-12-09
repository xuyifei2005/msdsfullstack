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

// 小程序「发行」编译时 NODE_ENV = production，「运行」调试时为 development。
// 若发现正式包仍连局域网地址，先打印 process.env.NODE_ENV 核实，再改这里。
const isProd = process.env.NODE_ENV === 'production'

// 应用全局配置
module.exports = {
  // 正式包只保留生产域名，禁止把内网地址打进发行版本
  baseUrlList: (isH5Production || isProd) ? [PROD_BASE_URL] : [
    // ① 手机真机调试（手机与电脑同一 Wi-Fi）→ 走电脑局域网 IP
    //    18081 = 宿主机端口 -> msdsbackend 容器 8080（docker-compose 已发布 0.0.0.0）
    //    注意：局域网 IP 随网络变化，2026-12-09 实测电脑 WLAN 为 192.168.0.114；
    //    换网络后用 ipconfig 查新 IPv4 同步此处，或直接用体验版/正式版（走 PROD_BASE_URL，不依赖局域网）。
    'http://192.168.0.114:18081',
    // ② PC 端微信开发者工具 / 模拟器（本机回环）
    'http://localhost:18081',
    // ③ Nginx 统一入口备用（宿主机 180 -> 容器 80，/prod-api 反代后端）
    'http://192.168.0.114:180/prod-api'
  ],
  // 非空时 request.js 不再探测，直接用该地址（正式版必走这一支）
  baseUrl: isH5Production ? '/prod-api' : (isProd ? PROD_BASE_URL : ''),

  // 应用信息
  appInfo: {
    // 应用名称
    name: "试剂簿",
    // 应用版本
    version: "1.2.0",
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
