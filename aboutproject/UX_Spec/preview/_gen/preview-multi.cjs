
const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');
const APP = 'D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\wechatapps\\RuoYi-Msds-App\\';
const OUT = 'D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\aboutproject\\UX_Spec\\preview\\';
const WORK = path.join(OUT, '_preview_multi');
const EDGE = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
fs.mkdirSync(WORK, { recursive: true });

const readScss = (rel) => fs.readFileSync(path.join(APP, rel), 'utf8');
const vars = readScss('static/scss/vars.scss');
const theme = readScss('static/scss/theme.scss').replace('@import "./vars.scss";', vars);
const bridge = readScss('static/scss/bridge.scss').replace('@import "@/static/scss/vars.scss";', vars);
const authPass = readScss('static/scss/auth-pass.scss');

function pageScss(vueRel) {
  const vue = fs.readFileSync(path.join(APP, vueRel), 'utf8');
  const tag = '<style lang="scss" scoped>';
  const i = vue.indexOf(tag) + tag.length;
  let scss = vue.slice(i, vue.indexOf('</style>', i));
  scss = scss.replace(/@import ['"]@\/static\/scss\/vars\.scss['"];?/g, vars);
  scss = scss.replace(/@import ['"]@\/static\/scss\/theme\.scss['"];?/g, theme);
  scss = scss.replace(/@import ['"]@\/static\/scss\/bridge\.scss['"];?/g, bridge);
  scss = scss.replace(/@import ['"]@\/static\/scss\/auth-pass\.scss['"];?/g, authPass);
  // theme.scss 在真实环境由 App.vue 全局引入（app.wxss 先、页面 wxss 后），
  // 预览时统一编译到一个文件，故放在页面样式之前保持层叠顺序
  if (!scss.includes('.plate')) scss = theme + '\n' + scss;
  return scss;
}
function compile(name, scss) {
  fs.writeFileSync(path.join(WORK, name + '.scss'), scss);
  execSync('npx --yes sass@1.77.8 --no-source-map ' + name + '.scss ' + name + '.css', { cwd: WORK, stdio: 'inherit' });
  return fs.readFileSync(path.join(WORK, name + '.css'), 'utf8')
    .replace(/(-?\d*\.?\d+)rpx/g, (m, v) => (parseFloat(v) * 0.5).toFixed(2).replace(/\.00$/, '') + 'px')
    .replace(/position:\s*fixed/g, 'position:absolute');
}

const ic = (color) => '<svg viewBox="0 0 24 24" width="21" height="21" fill="none" stroke="' + color + '" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="7"/></svg>';
const ic18 = (color) => '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="' + color + '" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="7"/></svg>';
const arrow = (color, s) => '<svg viewBox="0 0 24 24" width="' + s + '" height="' + s + '" fill="none" stroke="' + color + '" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6"/></svg>';
const GHS = APP.replace(/\\/g,'/') + 'static/images/auth/ghs-mark.png';

const shell = (css, inner, extraCss) => `<!DOCTYPE html><html lang="zh-CN"><head><meta charset="utf-8"><style>
html,body{margin:0;padding:0;width:375px;background:#F2EFE7;}
.phone{width:375px;position:relative;overflow:hidden;}
${css}
${extraCss || ''}
</style></head><body><div class="phone">${inner}</div></body></html>`;

const pages = {};

// ---- 登录页 ----
pages.login = () => {
  const css = compile('login', pageScss('pages/login.vue'));
  const inner = `
  <div class="auth-page"><div class="bg-layer"></div>
  <div class="auth-shell" style="padding-top:20px">
    <div class="topbar"><div class="topbar-logo">安</div>
      <div class="topbar-idblock"><span class="topbar-id">SAFETY-DB / MSDS</span><span class="topbar-idsub">实验室安全数据系统 · 高校版</span></div>
      <span class="topbar-ver">v1.0.0</span></div>
    <div class="brand"><div class="ghs-mark"><img class="ghs-img" src="${GHS}"/></div>
      <span class="brand-name">安全智库</span>
      <span class="brand-desc">危险化学品安全技术说明书 · 检索与合规管理</span>
      <div class="hazard-tape"></div></div>
    <div class="pass"><div class="pass-head"><span class="pass-title">实验室安全准入证</span><span class="pass-en">LAB ACCESS</span></div>
      <div class="pass-body"><div class="pass-no"><span class="pass-no-key">NO.</span><span> — — —</span><span> · </span><span class="pass-no-blank">有效期待核验</span></div>
      <div class="pass-meta">单位 / 实验室　　工号 / 学号　　准入类别：化学品操作</div>
      <div class="pass-bar"></div></div></div>
    <div class="panel"><div class="panel-head"><span class="panel-title">身份验证</span><span class="panel-title-en">Authenticate</span></div>
      <div class="field"><div class="field-head"><span class="field-label">账号</span><span class="field-tag">ACC-01</span></div>
        <div class="field-row"><input class="field-input" placeholder="请输入账号"/></div></div>
      <div class="field"><div class="field-head"><span class="field-label">密码</span><span class="field-tag">PWD-02</span></div>
        <div class="field-row"><input class="field-input" type="password" placeholder="请输入密码"/></div></div>
      <div class="field"><div class="field-head"><span class="field-label">验证码</span><span class="field-tag">VER-03</span></div>
        <div class="field-row"><input class="field-input" placeholder="请输入验证码"/>
          <div class="captcha-plate"><div style="width:100%;height:100%;background:linear-gradient(90deg,#e9e4d9,#d8d2c4);display:flex;align-items:center;justify-content:center;font-family:monospace;font-size:13px;color:#6b6558;letter-spacing:3px">8F3K</div></div></div></div>
      <button class="btn-primary"><span class="btn-label">登 录</span><span class="btn-arrow">${arrow('#F5F2EA',18)}</span></button>
      <div class="agreements"><span class="agreements-text">登录即代表您已阅读并同意</span>
        <div class="agreements-links"><span class="link">《用户服务协议》</span><span class="link-sep">·</span><span class="link">《隐私政策》</span></div></div>
      <div class="agreements"><span class="agreements-text">还没有账号？ <span class="link">立即注册</span></span></div>
    </div>
    <div class="footer"><div class="footer-rule"></div>
      <div class="footer-row"><span class="footer-left">安全智库 · v1.0.0</span><span class="footer-right">GB/T 16483 · 16 部分</span></div></div>
  </div></div>`;
  return shell(css, inner);
};

// ---- 注册页 ----
pages.register = () => {
  const css = compile('register', pageScss('pages/register.vue'));
  const inner = `
  <div class="auth-page"><div class="bg-layer"></div>
  <div class="auth-shell" style="padding-top:20px">
    <div class="topbar"><div class="topbar-logo">安</div>
      <div class="topbar-idblock"><span class="topbar-id">SAFETY-DB / SIGNUP</span><span class="topbar-idsub">实验室安全数据系统 · 高校版</span></div>
      <span class="topbar-ver">v1.0.0</span></div>
    <div class="brand"><div class="ghs-mark"><img class="ghs-img" src="${GHS}"/></div>
      <span class="brand-name">安全智库</span>
      <span class="brand-desc">创建账户 · 危险化学品安全技术说明书管理平台</span>
      <div class="hazard-tape"></div></div>
    <div class="pass"><div class="pass-head"><span class="pass-title">实验室账户登记表</span><span class="pass-en">REGISTRATION</span></div>
      <div class="pass-body"><div class="pass-no"><span class="pass-no-key">NO.</span><span> — — —</span><span> · </span><span class="pass-no-blank">有效期待核验</span></div>
      <div class="pass-meta">单位 / 实验室　　工号 / 学号　　账户类别：档案检索</div>
      <div class="pass-bar"></div></div></div>
    <div class="panel"><div class="panel-head"><span class="panel-title">新建账户</span><span class="panel-title-en">New Account</span></div>
      <div class="field"><div class="field-head"><span class="field-label">账号</span><span class="field-tag">ACC-01</span></div>
        <div class="field-row"><input class="field-input" placeholder="请输入账号"/></div></div>
      <div class="field"><div class="field-head"><span class="field-label">密码</span><span class="field-tag">PWD-02</span></div>
        <div class="field-row"><input class="field-input" type="password" placeholder="请输入密码"/></div>
        <div class="strength"><div class="strength-bars"><div class="strength-bar is-medium"></div><div class="strength-bar is-medium"></div><div class="strength-bar"></div><div class="strength-bar"></div></div>
        <span class="strength-text" style="color:#A8752B">强度：中</span></div></div>
      <div class="field"><div class="field-head"><span class="field-label">确认密码</span><span class="field-tag">PWD-03</span></div>
        <div class="field-row"><input class="field-input" type="password" placeholder="请再次输入密码"/></div></div>
      <div class="field"><div class="field-head"><span class="field-label">验证码</span><span class="field-tag">VER-04</span></div>
        <div class="field-row"><input class="field-input" placeholder="请输入验证码"/>
          <div class="captcha-plate"><div style="width:100%;height:100%;background:linear-gradient(90deg,#e9e4d9,#d8d2c4);display:flex;align-items:center;justify-content:center;font-family:monospace;font-size:13px;color:#6b6558;letter-spacing:3px">8F3K</div></div></div></div>
      <div class="agree-box"><div class="agree-check"></div>
        <div class="agree-body"><span class="agree-text">我已阅读并同意</span>
          <div class="agree-links"><span class="link">《用户服务协议》</span><span class="link-sep">·</span><span class="link">《隐私政策》</span></div></div></div>
      <button class="btn-primary"><span class="btn-label">注 册</span><span class="btn-arrow">${arrow('#F5F2EA',18)}</span></button>
      <div class="agreements"><span class="agreements-text">已有账户？ <span class="link">返回登录</span></span></div>
    </div>
    <div class="footer"><div class="footer-rule"></div>
      <div class="footer-row"><span class="footer-left">安全智库 · v1.0.0</span><span class="footer-right">GB/T 16483 · 16 部分</span></div></div>
  </div></div>`;
  return shell(css, inner);
};

// ---- 首页 ----
pages.index = () => {
  const css = compile('idx', pageScss('pages/index.vue'));
  const inner = `
  <div class="page-container"><div class="paper-grain"></div>
    <div class="nav-bar" style="padding-top:20px"><div class="nav-inner">
      <div class="brand"><span class="brand-cn">安全智库</span><span class="brand-en">SAFETY ARCHIVE · MSDS_CN</span></div>
      <div class="nav-btn">${ic18('#1C1B18')}</div></div></div>
    <div class="content-area" style="padding-top:116px">
      <div class="plate"><span class="plate-k">COLLECTION · 档案编号</span><span class="plate-v">MSDS_CN 第四版 · 已收录 2,845 份安全技术说明书</span></div>
      <div class="hero"><span class="hero-t">化学品安全</span><span class="hero-t accent">数据档案</span>
        <span class="hero-lead">按名称、CAS 号或 UN 号检索档案，含 GHS 危险性分类、应急处置措施与法规依据条款。</span></div>
      <div class="search-line">${ic18('#8C8677')}<span class="ph">搜索化学品名称或 CAS 号</span>
        <div class="scan-btn">${ic18('#1B4F8C')}</div></div>
      <div class="metrics"><div class="metric"><span class="num">2,845</span><span class="lab">文档总量</span></div>
        <div class="metric"><span class="num">37</span><span class="lab">危险类别</span></div>
        <div class="metric"><span class="num">6</span><span class="lab">通知公告</span></div></div>
      <div class="sec-head"><span class="t">常用功能</span><span class="l">QUICK ACCESS</span></div>
      <div class="acts">
        <div class="act"><div class="act-ic">${ic('#1B4F8C')}</div><span class="act-t">扫码查阅</span><span class="act-d">扫描化学品二维码</span></div>
        <div class="act"><div class="act-ic">${ic('#1B4F8C')}</div><span class="act-t">检索文档</span><span class="act-d">按名称或 CAS 号查询</span></div>
        <div class="act"><div class="act-ic">${ic('#1B4F8C')}</div><span class="act-t">我的收藏</span><span class="act-d">已归档的收藏条目</span></div>
        <div class="act"><div class="act-ic">${ic('#1B4F8C')}</div><span class="act-t">查阅历史</span><span class="act-d">历史浏览与扫码记录</span></div>
      </div>
      <div class="sec-head"><span class="t">最近查阅</span><span class="l">RECENT</span></div>
      <div class="entry"><span class="n">01</span><div class="col"><span class="nm">硫酸</span><span class="sub">CAS 7664-93-9</span></div>${arrow('#C7BFA9',14)}</div>
      <div class="entry"><span class="n">02</span><div class="col"><span class="nm">氢氧化钠</span><span class="sub">CAS 1310-73-2</span></div>${arrow('#C7BFA9',14)}</div>
      <div class="entry"><span class="n">03</span><div class="col"><span class="nm">乙醇</span><span class="sub">CAS 64-17-5</span></div>${arrow('#C7BFA9',14)}</div>
      <div class="sec-head"><span class="t">通知公告</span><span class="l">NOTICE</span></div>
      <div class="entry"><div class="col"><span class="nm small">关于 MSDS 数据库第四版更新的说明</span><span class="sub">公告 · 2026-10-31</span></div>${arrow('#C7BFA9',14)}</div>
      <div class="bottom-space"></div>
    </div></div>`;
  return shell(css, inner);
};

// ---- 工作台 ----
pages.work = () => {
  const css = compile('work', pageScss('pages/work/index.vue'));
  const cell = (t,d) => '<div class="cell"><div class="cell-ic">' + ic('#1B4F8C') + '</div><span class="cell-t">' + t + '</span><span class="cell-d">' + d + '</span></div>';
  const inner = `
  <div class="page-container"><div class="paper-grain"></div>
    <div class="nav-bar" style="padding-top:20px"><div class="nav-inner">
      <div class="brand"><span class="brand-cn">工作台</span><span class="brand-en">LABORATORY SAFETY SERVICE</span></div></div></div>
    <div class="content-area" style="padding-top:116px">
      <div class="plate"><span class="plate-k">SERVICE · 服务指引</span><span class="plate-v">安全数据查阅、扫码识别、收藏归档与个人设置，均由下列入口进入。</span></div>
      <div class="sec-head"><span class="t">常用服务</span><span class="l">SERVICE</span></div>
      <div class="grid">${cell('检索文档','按名称或 CAS 号查询')}${cell('扫码查阅','扫描化学品二维码')}${cell('我的收藏','已归档的收藏条目')}${cell('查阅历史','历史浏览与扫码记录')}</div>
      <div class="sec-head"><span class="t">学习与帮助</span><span class="l">GUIDE</span></div>
      <div class="grid">${cell('常见问题','使用中的高频解答')}${cell('意见反馈','提交问题与建议')}${cell('关于我们','版本与标准依据')}</div>
      <div class="sec-head"><span class="t">系统设置</span><span class="l">SETTINGS</span></div>
      <div class="grid">${cell('个人信息','账号资料与头像')}${cell('修改密码','更新登录凭据')}${cell('应用设置','网络与缓存')}</div>
      <div class="sec-head"><span class="t">通知公告</span><span class="l">NOTICE</span></div>
      <div class="entry"><div class="col"><span class="nm small">关于 MSDS 数据库第四版更新的说明</span><span class="sub">公告 · 2026-10-31</span></div>${arrow('#C7BFA9',14)}</div>
      <div class="bottom-space"></div>
    </div></div>`;
  return shell(css, inner);
};

// ---- 我的 ----
pages.mine = () => {
  const css = compile('mine', pageScss('pages/mine/index.vue'));
  const row = (t,d) => '<div class="row"><div class="row-ic">' + ic18('#1B4F8C') + '</div><span class="row-t">' + t + '</span><span class="row-d">' + d + '</span>' + arrow('#C7BFA9',14) + '</div>';
  const inner = `
  <div class="page-container"><div class="paper-grain"></div>
    <div class="nav-bar" style="padding-top:20px"><div class="nav-inner">
      <span class="brand-cn">我的</span><div class="nav-btn">${ic18('#1C1B18')}</div></div></div>
    <div class="content-area" style="padding-top:116px">
      <div class="profile"><div class="avatar"><span class="avatar-ch">安</span></div>
        <div class="who"><span class="who-name">实验室安全员</span><span class="who-sub">已登录账号 · 档案同步开启</span></div>${arrow('#C7BFA9',14)}</div>
      <div class="sec-head"><span class="t">常用功能</span><span class="l">COLLECTION</span></div>
      <div class="rows">${row('我的收藏','已归档的收藏条目')}${row('查阅历史','历史浏览与扫码记录')}</div>
      <div class="sec-head"><span class="t">设置</span><span class="l">SETTINGS</span></div>
      <div class="rows">${row('个人信息','账号资料与头像')}${row('修改密码','更新登录凭据')}${row('应用设置','网络与缓存')}${row('意见反馈','提交问题与建议')}${row('关于我们','版本与标准依据')}</div>
      <div class="logout">退出登录</div>
      <div class="bottom-space"></div>
    </div></div>`;
  return shell(css, inner);
};

const names = Object.keys(pages);
for (const n of names) {
  const html = pages[n]();
  fs.writeFileSync(path.join(OUT, '_pv-' + n + '.html'), html);
}
console.log('generated: ' + names.join(', '));
