
const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');
const APP = "D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\wechatapps\\RuoYi-Msds-App\\";
const OUT = "D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\aboutproject\\UX_Spec\\preview\\";
const WORK = path.join(OUT, '_preview');

// 1) 取出样式源码
const idx = fs.readFileSync(path.join(APP,'pages/index.vue'),'utf8');
const _s = idx.slice(idx.indexOf('<style lang="scss" scoped>') + '<style lang="scss" scoped>'.length);
const idxStyle = _s.slice(0, _s.indexOf('</style>'));
const vars = fs.readFileSync(path.join(APP,'static/scss/vars.scss'),'utf8');
const homeScss = idxStyle.replace(/@import "@\/static\/scss\/vars.scss";/, vars);
const authScss = fs.readFileSync(path.join(APP,'static/scss/auth.scss'),'utf8');

fs.mkdirSync(WORK, { recursive: true });
fs.writeFileSync(path.join(WORK,'home.scss'), homeScss);
fs.writeFileSync(path.join(WORK,'auth.scss'), authScss);
fs.copyFileSync(path.join(APP,'static/scss/vars.scss'), path.join(WORK,'vars.scss'));
fs.copyFileSync(path.join(APP,'static/scss/theme.scss'), path.join(WORK,'theme.scss'));

// 2) sass 编译
for (const n of ['home','auth','theme']) {
  execSync('npx --yes sass@1.77.8 --no-source-map ' + n + '.scss ' + n + '.css', { cwd: WORK, stdio: 'inherit' });
}

// 3) rpx -> px (750rpx = 375px)
const toCss = (f) => fs.readFileSync(path.join(WORK,f),'utf8').replace(/(-?\d*\.?\d+)rpx/g, (m,v)=> (parseFloat(v)*0.5).toFixed(2).replace(/\.00$/,'')+'px');
const homeCss = toCss('home.css');
const themeCss = toCss('theme.css');
const authCss = toCss('auth.css');

const icons = {
  fire:'<svg viewBox="0 0 24 24" fill="#1C1B18"><path d="M12 3c2 3 4.5 5 4.5 8.5 0 2-1.4 3.5-3 3.5-1 0-1.6-.4-2-.8-.4.8-1.2 1.3-2.2 1.3C7.6 15.5 6.5 13.8 6.5 12c0-1.6.7-2.6 1.7-3.5-.1.9.3 1.6.9 2 0-3 .3-5.6 2.9-7.5z"/></svg>',
  user:'<svg viewBox="0 0 24 24" fill="none" stroke="#8C8677" stroke-width="1.8"><circle cx="12" cy="8" r="3.6"/><path d="M5 19.5c1.3-3.8 3.7-5.6 7-5.6s5.7 1.8 7 5.6"/></svg>',
  lock:'<svg viewBox="0 0 24 24" fill="none" stroke="#8C8677" stroke-width="1.8"><rect x="5.5" y="10.5" width="13" height="9.5" rx="2"/><path d="M8.5 10.5V8a3.5 3.5 0 017 0v2.5"/></svg>',
  img:'<svg viewBox="0 0 24 24" fill="none" stroke="#8C8677" stroke-width="1.7"><rect x="3.5" y="5" width="17" height="14" rx="2"/><circle cx="9" cy="10" r="1.6"/><path d="M4.5 17l5-5 4.5 4.5 2.5-2.5 3 3"/></svg>',
  arrow:'<svg viewBox="0 0 24 24" fill="none" stroke="#FFFDF8" stroke-width="2" stroke-linecap="round"><path d="M5 12h13m-5-6l6 6-6 6"/></svg>',
  search:'<svg viewBox="0 0 24 24" fill="none" stroke="#1C1B18" stroke-width="1.8"><circle cx="11" cy="11" r="6.4"/><path d="M15.8 15.8L20 20"/></svg>',
  scan:'<svg viewBox="0 0 24 24" fill="none" stroke="#1B4F8C" stroke-width="1.8"><path d="M4 8.5V6a2 2 0 012-2h2.5M15.5 4H18a2 2 0 012 2v2.5M20 15.5V18a2 2 0 01-2 2h-2.5M8.5 20H6a2 2 0 01-2-2v-2.5M4 12h16"/></svg>'
};

const loginHtml = `
<div class="phone"><div class="screen">
  <div class="auth-page">
    <div class="bg-grid"></div>
    <div class="bg-glow bg-glow-amber"></div>
    <div class="bg-glow bg-glow-red"></div>
    <div class="bg-diamond"></div>
    <div class="bg-scan"></div>
    <div class="auth-shell" style="padding-top:20px">
      <div class="sysbar">
        <div class="sysbar-left">
          <div class="sysbar-logo"><div class="sysbar-logo-img" style="width:100%;height:100%;background:#B23A32;color:#fff;display:flex;align-items:center;justify-content:center;font-size:11px;font-family:serif">安</div></div>
          <span class="sysbar-id">SAFETY-DB / MSDS</span>
        </div>
        <span class="sysbar-ver">v1.0.0</span>
      </div>
      <div class="auth-body">
        <div class="placard">
          <div class="ghs">
            <div class="ghs-diamond"><div class="ghs-field">${icons.fire}</div></div>
            <div class="ghs-badge"><span class="ghs-badge-text">GHS</span></div>
          </div>
          <span class="brand-name">安全智库</span>
          <span class="brand-desc">危险化学品安全技术说明书 · 检索与合规管理</span>
          <div class="hazard-tape"></div>
        </div>
        <div class="panel">
          <view class="panel-corner"></view>
          <div class="panel-head"><span class="panel-title">身份验证</span><span class="panel-title-en">Authenticate</span></div>
          <div class="field">
            <div class="field-head"><span class="field-label">账号</span><span class="field-tag">ACC-01</span></div>
            <div class="field-box"><div class="field-icon">${icons.user}</div><input class="field-input" placeholder="请输入账号" /></div>
          </div>
          <div class="field">
            <div class="field-head"><span class="field-label">密码</span><span class="field-tag">PWD-02</span></div>
            <div class="field-box"><div class="field-icon">${icons.lock}</div><input class="field-input" placeholder="请输入密码" /></div>
          </div>
          <div class="field">
            <div class="field-head"><span class="field-label">验证码</span><span class="field-tag">VER-03</span></div>
            <div class="field-captcha">
              <div class="field-box"><div class="field-icon">${icons.img}</div><input class="field-input" placeholder="请输入验证码" /></div>
              <div class="captcha-plate"><div style="width:100%;height:100%;background:linear-gradient(90deg,#e9e4d9,#d8d2c4);display:flex;align-items:center;justify-content:center;font-family:monospace;font-size:13px;color:#6b6558;letter-spacing:3px">8F3K</div></div>
            </div>
          </div>
          <button class="btn-primary"><span class="btn-label">登 录</span><span class="btn-arrow">${icons.arrow}</span></button>
          <div class="agreements">
            <span class="agreements-text">登录即代表您已阅读并同意</span>
            <div class="agreements-links"><span class="link">《用户服务协议》</span><span class="link-sep">·</span><span class="link">《隐私政策》</span></div>
          </div>
          <div class="agreements"><span class="agreements-text">还没有账号？ <span class="link">立即注册</span></span></div>
        </div>
        <div class="footer">
          <div class="footer-rule"></div>
          <div class="footer-row"><span class="footer-left">安全智库 · v1.0.0</span><span class="footer-right">GB/T 16483 · 16 部分</span></div>
        </div>
      </div>
    </div>
  </div>
</div></div>`;

const homeHtml = `
<div class="phone"><div class="screen">
  <div class="page-container">
    <div class="paper-grain"></div>
    <div class="nav-bar" style="padding-top:20px">
      <div class="nav-inner">
        <div class="brand"><span class="brand-cn">安全智库</span><span class="brand-en">SAFETY ARCHIVE · MSDS_CN</span></div>
        <div class="nav-btn">${icons.search}</div>
      </div>
    </div>
    <div class="content-area" style="padding-top:116px">
      <div class="plate"><span class="plate-k">COLLECTION · 档案编号</span><span class="plate-v">MSDS_CN 第四版 · 已收录 2,845 份安全技术说明书</span></div>
      <div class="hero"><span class="hero-t">化学品安全</span><span class="hero-t accent">数据档案</span><span class="hero-lead">按名称、CAS 号或 UN 号检索档案，含 GHS 危险性分类、应急处置措施与法规依据条款。</span></div>
      <div class="search-line"><span style="color:#8C8677;font-size:17px">⌕</span><span class="ph">搜索化学品名称或 CAS 号</span><div class="scan-btn">${icons.scan}</div></div>
      <div class="metrics">
        <div class="metric"><span class="num">2,845</span><span class="lab">文档总量</span></div>
        <div class="metric"><span class="num">24</span><span class="lab">危险类别</span></div>
        <div class="metric"><span class="num">6</span><span class="lab">通知公告</span></div>
      </div>
      <div class="sec-head"><span class="t">常用功能</span><span class="l">QUICK ACCESS</span></div>
      <div class="acts">
        <div class="act"><div class="act-ic">${icons.scan}</div><span class="act-t">扫码查阅</span><span class="act-d">扫描化学品二维码</span></div>
        <div class="act"><div class="act-ic">${icons.search}</div><span class="act-t">检索文档</span><span class="act-d">按名称或 CAS 号查询</span></div>
        <div class="act"><div class="act-ic">${icons.search}</div><span class="act-t">我的收藏</span><span class="act-d">已归档的收藏条目</span></div>
        <div class="act"><div class="act-ic">${icons.scan}</div><span class="act-t">查阅历史</span><span class="act-d">历史浏览与扫码记录</span></div>
      </div>
      <div class="sec-head"><span class="t">最近查阅</span><span class="l">RECENT</span></div>
      <div class="entry"><span class="n">01</span><div class="col"><span class="nm">硫酸</span><span class="sub">CAS 7664-93-9</span></div><span class="tail">›</span></div>
      <div class="entry"><span class="n">02</span><div class="col"><span class="nm">乙醇（无水）</span><span class="sub">CAS 64-17-5</span></div><span class="tail">›</span></div>
      <div class="entry"><span class="n">03</span><div class="col"><span class="nm">硝酸</span><span class="sub">CAS 7697-37-2</span></div><span class="tail">›</span></div>
      <div class="sec-head"><span class="t">通知公告</span><span class="l">NOTICE</span></div>
      <div class="entry"><div class="col"><span class="nm small">关于实验室安全准入教育的通知</span><span class="sub">公告 · 2024-03-12</span></div><span class="tail">›</span></div>
    </div>
  </div>
</div></div>`;

const html = `<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8">
<style>
html,body{margin:0;padding:0;background:#E9E5DC;overflow-x:hidden;}
.phone{width:375px;height:812px;overflow:hidden;position:relative;background:#fff}
.screen{width:100%;height:100%;overflow:hidden;position:relative}
.board{display:flex;gap:24px;padding:24px;background:#E9E5DC;width:auto}
${themeCss}
${homeCss}
${authCss}
.phone{position:relative;overflow:hidden}
.phone .nav-bar,.phone .custom-navbar,.phone .paper-grain,.phone .bg-grid,.phone .bg-glow,.phone .bg-diamond,.phone .bg-scan{position:absolute!important}
.phone svg{width:20px;height:20px}
.act-ic svg,.cell-ic svg{width:21px;height:21px}
.ghs-field svg{width:23px;height:23px}
.btn-arrow svg{width:18px;height:18px}
</style></head><body>
<div class="board">${loginHtml}${homeHtml}</div>
</body></html>`;

fs.writeFileSync(path.join(OUT,'_preview-login-home.html'), html);
console.log('preview built');
