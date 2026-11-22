
const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');
const APP = "D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\wechatapps\\RuoYi-Msds-App\\";
const OUT = "D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\aboutproject\\UX_Spec\\preview\\";
const WORK = path.join(OUT, '_preview_l2');

// 1) 抽取真实 login.vue 的样式
const vue = fs.readFileSync(path.join(APP, 'pages/login.vue'), 'utf8');
const scopedTag = '<style lang="scss" scoped>';
const sIdx = vue.indexOf(scopedTag) + scopedTag.length;
const scoped = vue.slice(sIdx, vue.indexOf('</style>', sIdx));
const passScss = fs.readFileSync(path.join(APP, 'static/scss/auth-pass.scss'), 'utf8');
const loginScss = scoped.replace(/@import ['"]@\/static\/scss\/auth-pass\.scss['"];?/, passScss);

// 2) 页面级 page 背景（来自非 scoped 块）
const pgTag = '<style lang="scss">';
const pIdx = vue.indexOf(pgTag) + pgTag.length;
const pageCss = vue.slice(pIdx, vue.indexOf('</style>', pIdx));

fs.mkdirSync(WORK, { recursive: true });
fs.writeFileSync(path.join(WORK, 'login.scss'), loginScss);
execSync('npx --yes sass@1.77.8 --no-source-map login.scss login.css', { cwd: WORK, stdio: 'inherit' });

// 3) rpx -> px (750rpx = 375px)
const css = fs.readFileSync(path.join(WORK, 'login.css'), 'utf8')
  .replace(/(-?\d*\.?\d+)rpx/g, (m, v) => (parseFloat(v) * 0.5).toFixed(2).replace(/\.00$/, '') + 'px')
  // fixed -> absolute（预览容器内定位）
  .replace(/position:\s*fixed/g, 'position:absolute');

const icons = {
  fire: '<svg viewBox="0 0 24 24" width="42" height="42" fill="#111111"><path d="M12 2.6c2.2 3.1 4.8 5.2 4.8 8.9 0 2.1-1.5 3.7-3.2 3.7-1 0-1.7-.4-2.1-.8-.4.8-1.3 1.4-2.3 1.4C7.3 15.8 6.2 14 6.2 12.1c0-1.7.7-2.8 1.8-3.7-.1 1 .3 1.7.9 2.2C8.9 7 9.2 4.3 12 2.6z"/></svg>',
  eyeOff: '<svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="#8C8677" stroke-width="1.7"><path d="M3 12s3.4-6 9-6c1.3 0 2.4.3 3.4.8M21 12s-3.4 6-9 6c-1.3 0-2.4-.3-3.4-.8"/><circle cx="12" cy="12" r="2.8"/><path d="M4 20L20 4"/></svg>',
  arrow: '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="#F5F2EA" stroke-width="2" stroke-linecap="round"><path d="M5 12h13m-5-6l6 6-6 6"/></svg>'
};

const html = `<!DOCTYPE html><html lang="zh-CN"><head><meta charset="utf-8">
<style>
html,body{margin:0;padding:0;width:375px;background:#F2EFE7;}
.phone{width:375px;position:relative;overflow:hidden;}
${css}
</style></head><body>
<div class="phone">
  <div class="auth-page">
    <div class="bg-layer"></div>
    <div class="auth-shell" style="padding-top:20px">
      <div class="topbar">
        <div class="topbar-logo">安</div>
        <div class="topbar-idblock">
          <span class="topbar-id">SAFETY-DB / MSDS</span>
          <span class="topbar-idsub">实验室安全数据系统 · 高校版</span>
        </div>
        <span class="topbar-ver">v1.0.0</span>
      </div>
      <div class="brand">
        <div class="ghs-mark"><img class="ghs-img" src="D:/XUYIFEI/XUPROJECTS/msdsfullstack/wechatapps/RuoYi-Msds-App/static/images/auth/ghs-mark.png" /></div>
        <span class="brand-name">安全智库</span>
        <span class="brand-desc">危险化学品安全技术说明书 · 检索与合规管理</span>
        <div class="hazard-tape"></div>
      </div>
      <div class="pass">
        <div class="pass-head"><span class="pass-title">实验室安全准入证</span><span class="pass-en">LAB ACCESS</span></div>
        <div class="pass-body">
          <div class="pass-no"><span class="pass-no-key">NO.</span><span> — — —</span><span> · </span><span class="pass-no-blank">有效期待核验</span></div>
          <div class="pass-meta">单位 / 实验室　　工号 / 学号　　准入类别：化学品操作</div>
          <div class="pass-bar"></div>
        </div>
      </div>
      <div class="panel">
        <div class="panel-head"><span class="panel-title">身份验证</span><span class="panel-title-en">Authenticate</span></div>
        <div class="field">
          <div class="field-head"><span class="field-label">账号</span><span class="field-tag">ACC-01</span></div>
          <div class="field-row"><input class="field-input" placeholder="请输入账号" /></div>
        </div>
        <div class="field">
          <div class="field-head"><span class="field-label">密码</span><span class="field-tag">PWD-02</span></div>
          <div class="field-row"><input class="field-input" type="password" placeholder="请输入密码" /><div class="field-toggle">${icons.eyeOff}</div></div>
        </div>
        <div class="field">
          <div class="field-head"><span class="field-label">验证码</span><span class="field-tag">VER-03</span></div>
          <div class="field-row">
            <input class="field-input" placeholder="请输入验证码" />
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
</body></html>`;

fs.writeFileSync(path.join(OUT, '_preview-login-l2.html'), html);
console.log('L2 login preview generated');
