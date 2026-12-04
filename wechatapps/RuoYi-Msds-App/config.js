// H5 生产环境使用同源 Nginx 代理，避免局域网地址和 HTTPS 混合内容请求。
let isH5Production = false
// #ifdef H5
isH5Production = process.env.NODE_ENV === 'production'
// #endif

// 应用全局配置
module.exports = {
  baseUrlList: isH5Production ? [] : [
    // ① 手机真机调试（手机与电脑同一 Wi-Fi）→ 走电脑局域网 IP
    //    18081 = 宿主机端口 -> msdsbackend 容器 8080（docker-compose 已发布 0.0.0.0）
    'http://192.168.1.215:18081',
    // ② PC 端微信开发者工具 / 模拟器（本机回环）
    'http://localhost:18081',
    // ③ Nginx 统一入口备用（宿主机 180 -> 容器 80，/prod-api 反代后端）
    'http://192.168.1.215:180/prod-api'
  ],
  baseUrl: isH5Production ? '/prod-api' : '',

  // 应用信息
  appInfo: {
    // 应用名称
    name: "安全智库",
    // 应用版本
    version: "1.2.0",
    // 是否在登录页展示「立即注册」入口
    // ⚠ 必须与后端 sys_config 表的 sys.account.registerUser 保持一致：
    //   后端为 false 时，前端即使放出入口，POST /register 也会返回
    //   「当前系统没有开启注册功能！」并拒绝注册（前端开关只控制入口显隐）。
    allowRegister: false,
    // 应用logo
    logo: "/static/logo_new.png",
    // 官方网站
    site_url: "http://ruoyi.vip",
    // 政策协议
    agreements: [{
        title: "隐私政策",
        url: "https://ruoyi.vip/protocol.html"
      },
      {
        title: "用户服务协议",
        url: "https://ruoyi.vip/protocol.html"
      }
    ]
  }
}
