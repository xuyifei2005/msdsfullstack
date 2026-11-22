
const fs = require('fs');
const path = require('path');
const OUT = "D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\aboutproject\\UX_Spec\\preview\\";

const GHS = `<svg viewBox="0 0 100 100" class="ghs"><g transform="rotate(45 50 50)"><rect x="12" y="12" width="76" height="76" fill="#fff" stroke="#D8443C" stroke-width="5"/></g><g transform="translate(12 12) scale(0.76)"><path d="M50 14c9 12 18 19 18 33 0 6-1.7 11.5-4.6 15.6 1.2-7.4-1-13.8-5.4-19-5.4 7.4-9.8 11.6-13 17.8-3.2 6.2-2 13.4 2.2 18.6-10.6-2.2-17.2-10.8-17.2-21.2 0-6.4 2.2-11.6 5.6-16.8-.2 4.2 1 7.4 4 10-1.2-12.6.8-25 10.4-38z" fill="#111"/></g></svg>`;

const BODY = `
  <div class="bg-layer"></div>
  <div class="status"><span>9:41</span><span class="sig"><i class="b b1"></i><i class="b b2"></i><i class="b b3"></i><i class="b b4"></i><span class="wifi"></span><span class="batt"></span></span></div>
  <div class="sheet">
    <div class="topbar">
      <div class="logo">安</div>
      <div class="idblock">
        <div class="id">SAFETY-DB / MSDS</div>
        <div class="idsub">实验室安全数据系统 · 高校版</div>
      </div>
      <div class="ver">v1.0.0</div>
    </div>

    <div class="brand">
      <div class="mark">${GHS}</div>
      <h1 class="btitle">安全智库</h1>
      <p class="tagline">危险化学品安全技术说明书 · 检索与合规管理</p>
      <div class="tape"></div>
    </div>

    <!--EXTRA-->

    <div class="panel">
      <div class="panel-head">
        <span class="pt">身份验证</span>
        <span class="pte">AUTHENTICATE</span>
      </div>

      <div class="field">
        <div class="fhead"><span class="lab">账号</span><span class="code">ACC-01</span></div>
        <input class="fin" placeholder="请输入账号" />
      </div>

      <div class="field">
        <div class="fhead"><span class="lab">密码</span><span class="code">PWD-02</span></div>
        <input class="fin" type="password" placeholder="请输入密码" />
      </div>

      <div class="field">
        <div class="fhead"><span class="lab">验证码</span><span class="code">VER-03</span></div>
        <div class="frow">
          <input class="fin" placeholder="请输入验证码" />
          <div class="cap">8F3K</div>
        </div>
      </div>

      <button class="submit">登 录 <span class="ar">→</span></button>

      <div class="agree">登录即代表您已阅读并同意 <a>《用户服务协议》</a> · <a>《隐私政策》</a></div>
      <div class="agree">还没有账号？<a>立即注册</a></div>
    </div>

    <div class="footer">
      <div class="frule"></div>
      <div class="frow2"><span>安全智库 · v1.0.0</span><span>GB/T 16483 · 16 部分</span></div>
    </div>
  </div>
`;

const SHELL = (title, css, body) => `<!DOCTYPE html>
<html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>${title}</title>
<style>
*{box-sizing:border-box;margin:0;padding:0}
html,body{background:#11140F;overflow-x:hidden}
.phone{width:375px;height:812px;position:relative;overflow:hidden;background:#000}
.screen{width:100%;height:100%;position:relative;overflow:hidden}
${css}
</style></head>
<body><div class="phone"><div class="screen">${body}</div></div></body></html>`;

const base = `
.status{position:absolute;top:0;left:0;right:0;height:44px;z-index:5;display:flex;align-items:center;justify-content:space-between;padding:0 22px;font-family:"SF Mono",Consolas,monospace;font-size:12px;color:var(--muted)}
.sig{display:flex;align-items:center;gap:2.5px}
.b{display:block;width:2.5px;background:currentColor;border-radius:.5px}
.b1{height:4px}.b2{height:6px}.b3{height:8px}.b4{height:10px}
.wifi{width:13px;height:11px;margin:0 4px;background:currentColor;
 -webkit-mask:radial-gradient(circle at 50% 100%, transparent 3px, #000 3.5px) ,
   radial-gradient(ellipse at 50% 100%, transparent 5px, #000 5.5px) ,
   radial-gradient(ellipse at 50% 100%, transparent 8px, #000 8.5px);
 -webkit-mask-composite:source-over;mask-composite:add;opacity:.85}
.batt{width:22px;height:11px;border:1px solid currentColor;border-radius:3px;position:relative}
.batt::after{content:"";position:absolute;inset:1.5px;right:6px;background:currentColor;border-radius:1px}
.sheet{position:absolute;inset:0;z-index:2;display:flex;flex-direction:column;padding:46px 24px 16px;overflow-y:auto}
.sheet>*{flex:0 0 auto}
.topbar{display:flex;align-items:center;gap:10px}
.logo{width:34px;height:34px;border-radius:8px;display:grid;place-items:center;font-family:"Songti SC",serif;font-size:15px}
.idblock{flex:1;min-width:0}
.id{font-family:"SF Mono",Consolas,monospace;font-size:10px;letter-spacing:.18em}
.idsub{font-size:9.5px;letter-spacing:.08em;margin-top:4px;opacity:.72}
.ver{font-family:"SF Mono",Consolas,monospace;font-size:10px;letter-spacing:.1em}
.brand{margin-top:14px}
.mark{width:52px;height:52px}
.ghs{width:100%;height:100%;display:block}
.btitle{font-size:40px;line-height:1.1;letter-spacing:.14em;margin-top:14px}
.tagline{font-size:12px;line-height:1.7;margin-top:10px}
.tape{height:6px;margin-top:12px}
.panel{margin-top:16px;padding:18px 18px 20px}
.panel-head{display:flex;align-items:baseline;justify-content:space-between;padding-bottom:14px;margin-bottom:4px}
.pt{font-size:15px;letter-spacing:.14em}
.pte{font-family:"SF Mono",Consolas,monospace;font-size:9.5px;letter-spacing:.2em}
.field{margin-top:10px}
.fhead{display:flex;align-items:baseline;justify-content:space-between;margin-bottom:8px}
.lab{font-size:12.5px;letter-spacing:.12em}
.code{font-family:"SF Mono",Consolas,monospace;font-size:9px;letter-spacing:.16em}
.fin{width:100%;height:40px;background:transparent;border:0;outline:0;font-size:14px;color:var(--ink);font-family:inherit;padding:0}
.frow{display:flex;align-items:center;gap:10px}
.frow .fin{flex:1}
.cap{width:96px;height:40px;display:grid;place-items:center;font-family:"SF Mono",Consolas,monospace;font-size:14px;letter-spacing:.28em}
.submit{width:100%;height:46px;margin-top:14px;display:flex;align-items:center;justify-content:center;gap:10px;font-size:15px;letter-spacing:.34em;border:0;cursor:pointer;font-family:inherit}
.ar{font-size:14px;letter-spacing:0}
.agree{font-size:11px;line-height:1.8;margin-top:6px;text-align:center}
.agree a{text-decoration:none}
.footer{margin-top:auto}
.frule{height:1px;margin-bottom:8px}
.frow2{display:flex;justify-content:space-between;font-family:"SF Mono",Consolas,monospace;font-size:9px;letter-spacing:.12em}
`;

const L1 = base + `
:root{--bg:#0D1A16;--bg2:#12241E;--plate:#1A2E27;--brass:#C9A227;--brass2:#E3C05B;--ink:#EFE6CE;--muted:#8FA294;--line:rgba(201,162,39,.28);--red:#D8443C;--serif:"Songti SC","STSong","Noto Serif CJK SC",serif}
.phone{background:#0D1A16}
.bg-layer{position:absolute;inset:0;z-index:0;
 background:
  radial-gradient(120% 60% at 20% 0%, rgba(201,162,39,.14), transparent 60%),
  radial-gradient(90% 50% at 100% 100%, rgba(216,68,60,.10), transparent 65%),
  linear-gradient(180deg,#0E1C18 0%,#0C1814 60%,#0A1512 100%);
}
.bg-layer::after{content:"";position:absolute;inset:0;opacity:.05;
 background-image:repeating-linear-gradient(0deg,rgba(239,230,206,.5) 0 1px,transparent 1px 3px)}
.status{color:#8FA294}
.logo{background:linear-gradient(150deg,var(--brass2),#8C6E17);color:#20180A;font-weight:700;box-shadow:inset 0 1px 0 rgba(255,255,255,.45), 0 2px 8px rgba(0,0,0,.5)}
.id{color:var(--brass2)}
.idsub{color:#7C8F82}
.ver{color:#6E8074}
.brand{position:relative;padding:14px 18px 16px;border:1px solid var(--line);border-radius:3px;
 background:linear-gradient(155deg,#22392F 0%,#172A23 52%,#132220 100%);
 box-shadow:inset 0 1px 0 rgba(227,192,91,.18), 0 18px 40px -22px rgba(0,0,0,.9)}
.brand::before{content:"";position:absolute;inset:6px;border:1px solid rgba(201,162,39,.16);border-radius:2px;pointer-events:none}
.brand::after{content:"";position:absolute;left:0;top:0;bottom:0;width:3px;background:linear-gradient(180deg,var(--brass2),transparent)}
.btitle{font-family:var(--serif);font-size:34px;font-weight:700;color:var(--brass2);text-shadow:0 2px 12px rgba(0,0,0,.6)}
.tagline{color:#BFCBBE}
.tape{background:repeating-linear-gradient(45deg,var(--brass) 0 10px,#1A1F1C 10px 20px);box-shadow:0 0 18px rgba(201,162,39,.22)}
.panel{background:linear-gradient(180deg,rgba(226,217,190,.05),rgba(226,217,190,.02));border:1px solid rgba(201,162,39,.22);border-radius:3px}
.panel-head{border-bottom:1px solid var(--line)}
.pt{font-family:var(--serif);font-weight:700;color:var(--ink);letter-spacing:.18em}
.pte{color:var(--brass)}
.lab{color:var(--muted)}
.code{color:rgba(201,162,39,.75)}
.fin{border-bottom:1px solid rgba(201,162,39,.32);color:var(--ink)}
.fin::placeholder{color:#5E7064}
.cap{background:#0E1A16;border:1px solid var(--line);color:var(--brass2);letter-spacing:.3em}
.submit{background:linear-gradient(140deg,var(--brass2),#A8861B);color:#20180A;font-weight:700;box-shadow:0 8px 20px -10px rgba(201,162,39,.7)}
.ar{color:#20180A}
.agree{color:#7C8F82}
.agree a{color:var(--brass2)}
.frule{background:rgba(201,162,39,.22)}
.frow2{color:#6E8074}
`;

const L2 = base + `
:root{--bg:#F2EFE7;--bg2:#EAE6DB;--card:#FFFDF8;--ink:#1C1B18;--muted:#8C8677;--rule:#D8D1BF;--blue:#1B4F8C;--red:#B23A32;--line:#C9C2AE;--serif:"Songti SC","STSong","Noto Serif CJK SC",serif}
.phone{background:#F2EFE7}
.bg-layer{position:absolute;inset:0;z-index:0;
 background:
  radial-gradient(90% 45% at 50% 0%, rgba(27,79,140,.08), transparent 62%),
  repeating-linear-gradient(90deg, rgba(28,27,24,.014) 0 1px, transparent 1px 5px),
  linear-gradient(180deg,#F6F3EB,#EDE9DE);
}
.status{color:#8C8677}
.logo{background:#1C1B18;color:#F5F2EA;font-weight:700}
.id{color:#1B4F8C}
.idsub{color:#8C8677}
.ver{color:#8C8677}
.brand{margin-top:16px;padding:0}
.btitle{font-family:var(--serif);font-size:34px;font-weight:700;color:var(--ink);letter-spacing:.18em}
.tagline{color:#6E6858;margin-top:8px}
.tape{background:repeating-linear-gradient(45deg,var(--red) 0 10px,#FFFDF8 10px 20px);border:1px solid rgba(178,58,50,.35)}
.panel{background:var(--card);border:1px solid var(--rule);border-radius:3px;box-shadow:0 18px 40px -28px rgba(60,50,30,.5)}
.panel-head{border-bottom:1px solid var(--rule)}
.pt{font-family:var(--serif);font-weight:700;color:var(--ink);letter-spacing:.18em}
.pte{color:var(--blue)}
.lab{color:#4A463D}
.code{color:#A8A191}
.fin{border-bottom:1px solid #C9C2AE;color:var(--ink)}
.fin::placeholder{color:#B3AC9C}
.cap{background:#EFEBE1;border:1px solid var(--rule);color:#4A463D;letter-spacing:.3em}
.pass{margin-top:9px;border:1px solid var(--rule);background:var(--card);border-radius:3px;overflow:hidden}
.pass-head{background:var(--red);color:#FFFDF8;font-size:12.5px;letter-spacing:.2em;padding:9px 12px;display:flex;justify-content:space-between;align-items:baseline}
.pass-head span{font-family:"SF Mono",Consolas,monospace;font-size:8.5px;letter-spacing:.18em;opacity:.85}
.pass-body{padding:10px 12px 11px}
.pass-no{font-family:"SF Mono",Consolas,monospace;font-size:11px;color:var(--ink);letter-spacing:.1em}
.pass-no b{color:var(--red)}
.pass-meta{font-size:10.5px;color:#8C8677;margin-top:8px;letter-spacing:.06em}
.pass-bar{margin-top:9px;height:12px;background:repeating-linear-gradient(90deg,#1C1B18 0 2px,transparent 2px 4px,#1C1B18 4px 6px,transparent 6px 9px)}
.submit{background:var(--ink);color:#F5F2EA;font-weight:600;letter-spacing:.4em}
.ar{color:#F5F2EA}
.agree{color:#8C8677}
.agree a{color:var(--blue)}
.frule{background:var(--rule)}
.frow2{color:#9A9384}
`;

const L3 = base + `
:root{--bg:#17352C;--bg2:#102620;--chalk:#F2EFE4;--chalk2:#D8E3DA;--muted:#93AFA2;--wood:#8B6A46;--frame:#5E4530;--serif:"Kaiti SC","STKaiti","KaiTi","Songti SC",serif;--mono:"SF Mono",Consolas,monospace}
.phone{background:#17352C}
.bg-layer{position:absolute;inset:0;z-index:0;
 background:
  radial-gradient(80% 40% at 30% 12%, rgba(242,239,228,.07), transparent 60%),
  linear-gradient(180deg,#1B3D33 0%,#16332A 55%,#122A23 100%);
 box-shadow:inset 0 0 0 10px #5E4530, inset 0 0 0 11px #7A5A3E, inset 0 0 70px rgba(0,0,0,.45);
}
.bg-layer::after{content:"";position:absolute;inset:10px;opacity:.10;
 background-image:
  radial-gradient(ellipse at 18% 24%, rgba(242,239,228,.7) 0 1.4px, transparent 1.6px),
  radial-gradient(ellipse at 62% 52%, rgba(242,239,228,.5) 0 1.2px, transparent 1.4px),
  radial-gradient(ellipse at 38% 78%, rgba(242,239,228,.4) 0 1px, transparent 1.2px),
  radial-gradient(ellipse at 84% 34%, rgba(242,239,228,.5) 0 1.3px, transparent 1.5px);
 background-size:150px 130px,190px 170px,120px 150px,220px 160px}
.status{color:#B9CFC2}
.logo{background:#F2EFE4;color:#17352C;font-family:var(--serif);font-weight:700;box-shadow:0 3px 8px rgba(0,0,0,.4)}
.id{color:#E7F0E9;letter-spacing:.22em}
.idsub{color:#9DB8AB}
.ver{color:#7F9A8D}
.brand{margin-top:16px}
.btitle{font-family:var(--serif);font-size:36px;font-weight:700;color:#F4F1E6;letter-spacing:.2em;text-shadow:0 2px 10px rgba(0,0,0,.35)}
.tagline{color:#BDD0C5;font-family:var(--serif);letter-spacing:.06em}
.tape{background:repeating-linear-gradient(90deg,rgba(242,239,228,.55) 0 14px,transparent 14px 28px);height:4px;opacity:.5}
.panel{background:linear-gradient(180deg,#FBF8EE,#F1EEE2);border:1px solid #D9D2BE;border-radius:2px;box-shadow:0 16px 34px -20px rgba(0,0,0,.7)}
.panel-head{border-bottom:1px dashed #C9C2AE}
.pt{font-family:var(--serif);font-weight:700;color:#1C1B18;letter-spacing:.2em}
.pte{color:var(--blue,#8A9A8E)}
.lab{color:#4A463D;font-family:var(--serif);letter-spacing:.16em}
.code{color:#A8A191}
.fin{border-bottom:1px solid #C9C2AE;color:#1C1B18}
.fin::placeholder{color:#B3AC9C}
.cap{background:#E8E4D6;border:1px solid #C9C2AE;color:#3C3A33;letter-spacing:.3em}
.submit{background:#1C1B18;color:#F5F2EA;font-weight:600;letter-spacing:.4em}
.ar{color:#F5F2EA}
.agree{color:#7E7466}
.agree a{color:#1B4F8C}
.frule{background:rgba(242,239,228,.28)}
.frow2{color:#8FA79A}
`;

const files = [
  ['login-lab-a-plaque.html','方案 L1 · 仪器铭牌（黄铜墨绿）', L1],
  ['login-lab-b-pass.html','方案 L2 · 实验室准入证（学术蓝纸面）', L2],
  ['login-lab-c-board.html','方案 L3 · 课堂黑板（粉笔板书）', L3]
];
const PASS = `<div class="pass">
  <div class="pass-head">实验室安全准入证 <span>LAB ACCESS</span></div>
  <div class="pass-body">
    <div class="pass-no"><b>NO.</b> 2026-0317 · 有效期至 2027-09-01</div>
    <div class="pass-meta">单位 / 实验室　　工号 / 学号　　准入类别：化学品操作</div>
    <div class="pass-bar"></div>
  </div>
</div>`;
const extras = { 'login-lab-a-plaque.html': '', 'login-lab-b-pass.html': PASS, 'login-lab-c-board.html': '' };
for (const [fn, title, css] of files) {
  fs.writeFileSync(path.join(OUT, fn), SHELL(title, css, BODY.replace('<!--EXTRA-->', extras[fn] || '')));
}

// 对比总览页
const cards = [
  ['L1','仪器铭牌','黄铜 × 墨绿','深墨绿底 + 黄铜蚀刻铭牌，像实验室仪器上的蚀刻标牌与设备编号','login-lab-a-plaque.html','#C9A227'],
  ['L2','实验室准入证','纸白 × 学术蓝','白卡 + 朱红标头 + 磁条/条码，像一张实验室安全准入证','login-lab-b-pass.html','#1B4F8C'],
  ['L3','课堂黑板','墨绿 × 粉笔','木框黑板 + 粉笔字 + 粉笔灰，最像教室/实验室的黑板','login-lab-c-board.html','#8B6A46']
].map(c => `<div class="card">
  <div class="frame"><iframe src="${c[4]}" width="375" height="812" scrolling="no"></iframe></div>
  <div class="meta">
    <div class="row1"><b>${c[0]}</b><h2>${c[1]}</h2><span class="tag" style="border-color:${c[5]};color:${c[5]}">${c[2]}</span></div>
    <p>${c[3]}</p>
    <a class="open" href="${c[4]}">在新标签打开完整页面 →</a>
  </div>
</div>`).join('\n');

const index = `<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>登录页重设计 · 三个实验室方向</title>
<style>
*{box-sizing:border-box;margin:0;padding:0}
:root{--ink:#E9EDF2;--tx2:#98A3B0;--tx3:#6B7583;--line:#232830;--mono:"SF Mono",Consolas,monospace}
body{background:#0A0C0F;color:var(--ink);font-family:-apple-system,"PingFang SC","Microsoft YaHei",sans-serif;min-height:100vh}
.wrap{max-width:1320px;margin:0 auto;padding:64px 40px 90px}
.eyebrow{font-family:var(--mono);font-size:11px;letter-spacing:.26em;color:#8FA4B8;text-transform:uppercase}
h1{font-size:38px;letter-spacing:2px;margin:16px 0 12px}
h1 em{font-style:normal;color:#C9A227}
.lead{font-size:14.5px;line-height:1.9;color:var(--tx2);max-width:820px}
.rule{height:1px;background:var(--line);margin:34px 0}
.grid{display:grid;grid-template-columns:repeat(3,1fr);gap:26px}
.card{border:1px solid var(--line);background:#101317;display:flex;flex-direction:column}
.frame{height:700px;overflow:hidden;display:flex;justify-content:center;background:#000;border-bottom:1px solid var(--line)}
.frame iframe{border:0;transform:scale(.83);transform-origin:top center;margin-top:-8px}
.meta{padding:22px 22px 24px;display:flex;flex-direction:column;gap:12px}
.row1{display:flex;align-items:baseline;gap:10px}
.row1 b{font-family:var(--mono);font-size:12px;color:#8FA4B8}
.row1 h2{font-size:17px;letter-spacing:1px}
.tag{margin-left:auto;font-family:var(--mono);font-size:9.5px;letter-spacing:.12em;padding:3px 8px;border:1px solid}
.meta p{font-size:12.5px;line-height:1.85;color:var(--tx2)}
.open{margin-top:auto;font-family:var(--mono);font-size:11px;letter-spacing:.12em;color:#C9A227;text-decoration:none;border-top:1px solid var(--line);padding-top:14px}
.open:hover{color:#fff}
.note{margin-top:48px;border:1px solid var(--line);background:#0E1114;padding:28px 30px}
.note h3{font-family:var(--mono);font-size:11px;letter-spacing:.22em;color:#C9A227;text-transform:uppercase;margin-bottom:14px}
.note p{font-size:13px;line-height:1.95;color:var(--tx2)}
.note li{font-size:12.5px;line-height:1.95;color:var(--tx2);list-style:none;padding-left:14px;position:relative}
.note li::before{content:"—";position:absolute;left:0;color:#C9A227}
@media(max-width:1100px){.grid{grid-template-columns:1fr}}
</style></head><body>
<div class="wrap">
 <div class="eyebrow">MSDS 安全智库 · Login Redesign · 3 Directions</div>
 <h1>登录页重设计 · <em>学校与实验室场景</em></h1>
 <p class="lead">三套都以"高校实验室"为母题，但场景不同：L1 是仪器铭牌（工业/设备管理），L2 是实验室准入证（校园/通行证），L3 是课堂黑板（教学/板书）。表单结构、验证码位与协议区均按真实实现保留，选定后直接落进 login.vue + auth.scss。</p>
 <div class="rule"></div>
 <div class="grid">${cards}</div>
 <div class="note">
  <h3>落地说明</h3>
  <ul>
   <li>三套共用同一套表单逻辑：账号 / 密码 / 验证码（验证码图由 /captchaImage 接口返回），登录接口与错误提示保持不变。</li>
   <li>注册入口仍受 config.js 的 appInfo.allowRegister 控制，真正的闸门在后端 sys_config 的 sys.account.registerUser。</li>
   <li>底部标准号 GB/T 16483（MSDS 16 部分）为真实依据，勿删。</li>
  </ul>
 </div>
</div>
</body></html>`;

fs.writeFileSync(path.join(OUT, 'login-lab-options.html'), index);
console.log('login options generated');
