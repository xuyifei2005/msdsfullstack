
const fs = require('fs');
const path = require('path');
const OUT = "D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\aboutproject\\UX_Spec\\preview\\";

const GHS = `<svg viewBox="0 0 100 100" class="ghs"><g transform="rotate(45 50 50)"><rect x="12" y="12" width="76" height="76" fill="#fff" stroke="#C8453C" stroke-width="5"/></g><g transform="translate(12 12) scale(0.76)"><path d="M50 14c9 12 18 19 18 33 0 6-1.7 11.5-4.6 15.6 1.2-7.4-1-13.8-5.4-19-5.4 7.4-9.8 11.6-13 17.8-3.2 6.2-2 13.4 2.2 18.6-10.6-2.2-17.2-10.8-17.2-21.2 0-6.4 2.2-11.6 5.6-16.8-.2 4.2 1 7.4 4 10-1.2-12.6.8-25 10.4-38z" fill="#111"/></g></svg>`;

const COMMON = `
*{box-sizing:border-box;margin:0;padding:0}
.status{position:absolute;top:0;left:0;right:0;height:44px;z-index:6;display:flex;align-items:center;justify-content:space-between;padding:0 22px;font-family:"SF Mono",Consolas,monospace;font-size:12px;color:var(--muted)}
.sig{display:flex;align-items:center;gap:2.5px}
.b{display:block;width:2.5px;background:currentColor;border-radius:.5px}
.b1{height:4px}.b2{height:6px}.b3{height:8px}.b4{height:10px}
.wifi{width:13px;height:11px;margin:0 4px;background:currentColor;opacity:.85}
.batt{width:22px;height:11px;border:1px solid currentColor;border-radius:3px;position:relative}
.batt::after{content:"";position:absolute;inset:1.5px;right:6px;background:currentColor;border-radius:1px}
.sheet{position:absolute;inset:0;z-index:4;display:flex;flex-direction:column;padding:48px 24px 16px;overflow-y:auto}
.sheet>*{flex:0 0 auto}
.topbar{display:flex;align-items:center;gap:10px}
.logo{width:34px;height:34px;border-radius:8px;display:grid;place-items:center;font-family:"Songti SC",serif;font-size:15px}
.idblock{flex:1;min-width:0}
.id{font-family:"SF Mono",Consolas,monospace;font-size:10px;letter-spacing:.18em}
.idsub{font-size:9.5px;letter-spacing:.06em;margin-top:4px;opacity:.72}
.ver{font-family:"SF Mono",Consolas,monospace;font-size:10px;letter-spacing:.1em}
.brand{margin-top:18px}
.mark{width:46px;height:46px}
.ghs{width:100%;height:100%;display:block}
.btitle{font-family:"Songti SC","STSong","Noto Serif CJK SC",serif;font-size:36px;line-height:1.14;letter-spacing:.14em;margin-top:14px}
.tagline{font-size:12px;line-height:1.7;margin-top:10px}
.panel{margin-top:16px;padding:18px 18px 20px}
.panel-head{display:flex;align-items:baseline;justify-content:space-between;padding-bottom:13px;margin-bottom:3px}
.pt{font-size:15px;letter-spacing:.14em}
.pte{font-family:"SF Mono",Consolas,monospace;font-size:9.5px;letter-spacing:.2em}
.field{margin-top:11px}
.fhead{display:flex;align-items:baseline;justify-content:space-between;margin-bottom:7px}
.lab{font-size:12.5px;letter-spacing:.1em}
.code{font-family:"SF Mono",Consolas,monospace;font-size:9px;letter-spacing:.16em}
.fin{width:100%;height:38px;background:transparent;border:0;outline:0;font-size:14px;color:var(--ink);font-family:inherit;padding:0}
.frow{display:flex;align-items:center;gap:10px}
.frow .fin{flex:1}
.cap{width:94px;height:38px;display:grid;place-items:center;font-family:"SF Mono",Consolas,monospace;font-size:13px;letter-spacing:.26em}
.submit{width:100%;height:46px;margin-top:16px;display:flex;align-items:center;justify-content:center;gap:10px;font-size:15px;letter-spacing:.34em;border:0;cursor:pointer;font-family:inherit}
.ar{font-size:14px;letter-spacing:0}
.agree{font-size:11px;line-height:1.8;margin-top:7px;text-align:center}
.agree a{text-decoration:none}
.footer{margin-top:auto;padding-top:18px}
.frule{height:1px;margin-bottom:8px}
.frow2{display:flex;justify-content:space-between;font-family:"SF Mono",Consolas,monospace;font-size:9px;letter-spacing:.12em}
`;

const BODY = (brand, deco) => `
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

    ${brand}
    ${deco}

    <div class="panel">
      <div class="panel-head"><span class="pt">身份验证</span><span class="pte">AUTHENTICATE</span></div>
      <div class="field"><div class="fhead"><span class="lab">账号</span><span class="code">ACC-01</span></div><input class="fin" placeholder="请输入账号" /></div>
      <div class="field"><div class="fhead"><span class="lab">密码</span><span class="code">PWD-02</span></div><input class="fin" type="password" placeholder="请输入密码" /></div>
      <div class="field"><div class="fhead"><span class="lab">验证码</span><span class="code">VER-03</span></div><div class="frow"><input class="fin" placeholder="请输入验证码" /><div class="cap">8F3K</div></div></div>
      <button class="submit">登 录 <span class="ar">→</span></button>
      <div class="agree">登录即代表您已阅读并同意 <a>《用户服务协议》</a> · <a>《隐私政策》</a></div>
      <div class="agree">还没有账号？<a>立即注册</a></div>
    </div>

    <div class="footer"><div class="frule"></div><div class="frow2"><span>安全智库 · v1.0.0</span><span>GB/T 16483 · 16 部分</span></div></div>
  </div>
`;

/* ===================== L4 实验记录本 ===================== */
const L4_BRAND = `
    <div class="cover">
      <div class="spine"></div>
      <div class="cover-inner">
        <div class="cover-top">
          <span class="ct-l">实验室安全数据 · 登记簿</span>
          <span class="ct-r">NO. 04</span>
        </div>
        ${GHS}
        <div class="cover-title">安全智库</div>
        <div class="cover-sub">危险化学品安全技术说明书 · 检索与合规管理</div>
        <div class="cover-line"></div>
      </div>
      <div class="tab">MSDS<br>档案</div>
    </div>`;

const L4_CSS = `
:root{--ink:#1B1F2A;--muted:#8A8578;--paper:#F6F1E3;--navy:#1E2A44;--gold:#C9A227;--gold2:#EBCE72;--rule:#D8D0BB;--red:#C8453C}
.phone{background:#16203A}
.bg-layer{position:absolute;inset:0;z-index:0;background:
 radial-gradient(110% 55% at 78% 4%, rgba(201,162,39,.14), transparent 58%),
 linear-gradient(170deg,#1E2A44 0%,#182338 52%,#121A2C 100%)}
.bg-layer::after{content:"";position:absolute;inset:0;opacity:.16;
 background-image:
  repeating-linear-gradient(45deg,rgba(255,255,255,.16) 0 1px,transparent 1px 3px),
  repeating-linear-gradient(-45deg,rgba(0,0,0,.22) 0 1px,transparent 1px 3px)}
.status{color:#8FA0BC}
.logo{background:linear-gradient(150deg,var(--gold2),#8C6E17);color:#1B1503;font-weight:700}
.id{color:var(--gold2)}
.idsub{color:#7E8FAE}
.ver{color:#74849F}
.sheet{padding:46px 22px 14px}
.brand{margin:0}
.cover{position:relative;padding:22px 22px 24px;border:1px solid rgba(201,162,39,.30);border-radius:2px;
 background:linear-gradient(165deg,#27375A 0%,#1E2A44 48%,#182238 100%);
 box-shadow:inset 0 1px 0 rgba(235,206,114,.22),0 26px 50px -26px rgba(0,0,0,.95)}
.cover-inner{position:relative;z-index:2}
.spine{position:absolute;left:0;top:0;bottom:0;width:9px;background:linear-gradient(90deg,#0F1728,#243454)}
.cover-top{display:flex;justify-content:space-between;font-family:"SF Mono",Consolas,monospace;font-size:9px;letter-spacing:.2em;color:#93A3BF;margin-bottom:16px}
.ct-r{color:var(--gold2)}
.cover .ghs{width:42px;height:42px}
.cover-title{font-family:"Songti SC",serif;font-size:38px;letter-spacing:.2em;margin-top:16px;
 background:linear-gradient(100deg,#F3DE9B 8%,#C9A227 38%,#F0D890 62%,#A8861B 92%);
 -webkit-background-clip:text;background-clip:text;color:transparent}
.cover-sub{font-size:11.5px;letter-spacing:.08em;color:#C2CCDC;margin-top:10px}
.cover-line{margin-top:16px;height:1px;background:linear-gradient(90deg,rgba(201,162,39,.65),transparent)}
.tab{position:absolute;right:-8px;top:34px;background:var(--red);color:#FFF6F4;font-size:10px;letter-spacing:.14em;
 text-align:center;line-height:1.35;padding:9px 7px;border-radius:2px 0 0 2px;box-shadow:0 6px 16px rgba(0,0,0,.5)}
.panel{margin-top:16px;background:var(--paper);border:1px solid #CFC7B0;border-radius:1px;
 box-shadow:0 20px 40px -26px rgba(0,0,0,.9);position:relative;overflow:hidden}
.panel::before{content:"";position:absolute;inset:0;pointer-events:none;
 background-image:repeating-linear-gradient(180deg,transparent 0 35px,rgba(27,31,42,.055) 35px 36px)}
.panel>*{position:relative}
.panel-head{border-bottom:1px solid #CFC7B0;padding-bottom:12px}
.pt{font-family:"Songti SC",serif;font-weight:700;color:var(--ink);letter-spacing:.2em}
.pte{color:#9A927C}
.lab{font-family:"Songti SC",serif;color:#4A463D;letter-spacing:.16em}
.code{color:#A79E86}
.fin{border-bottom:1px solid #B9B19A;color:var(--ink)}
.fin::placeholder{color:#B2AA93}
.cap{background:#EDE7D6;border:1px solid #CFC7B0;color:#3C3A33;letter-spacing:.26em}
.submit{background:linear-gradient(140deg,#C9A227,#A8861B);color:#1B1503;font-weight:700;box-shadow:0 10px 22px -12px rgba(201,162,39,.85)}
.ar{color:#1B1503}
.agree{color:#8A8578}
.agree a{color:#8C6E17}
.frule{background:rgba(201,162,39,.35)}
.frow2{color:#74849F}
`;

const L5_BRAND = `
    <div class="permit">
      <div class="permit-head">
        <div class="ph-l">实验室安全作业许可单</div>
        <div class="ph-r">PERMIT&nbsp;NO.<span class="ph-no">— —</span></div>
      </div>
      <div class="permit-grid">
        <div class="pg-cell"><span class="pg-k">申请单位</span><span class="pg-v">实验室 / 课题组</span></div>
        <div class="pg-cell"><span class="pg-k">作业类别</span><span class="pg-v">化学品操作</span></div>
      </div>
    </div>`;

const L5_CSS = `
:root{--ink:#15181C;--muted:#8C8677;--paper:#F4F2EC;--red:#C0392E;--rule:#C9C6BC;--blue:#1B4F8C;--serif:"Songti SC",serif}
.phone{background:#F4F2EC}
.bg-layer{position:absolute;inset:0;z-index:0;background:
 repeating-linear-gradient(0deg,rgba(21,24,28,.045) 0 1px,transparent 1px 22px),
 repeating-linear-gradient(90deg,rgba(21,24,28,.045) 0 1px,transparent 1px 22px),
 radial-gradient(90% 40% at 50% 0%, rgba(192,57,46,.06), transparent 60%),
 linear-gradient(180deg,#F8F6F1,#EFEDE6)}
.status{color:#8C8677}
.logo{background:#15181C;color:#F4F2EC;font-weight:700}
.id{color:#15181C}
.idsub{color:#8C8677}
.ver{color:#8C8677}
.sheet{padding:46px 20px 14px}
.brand{margin-top:16px}
.cover-title,.btitle{font-family:var(--serif);font-size:34px;font-weight:700;letter-spacing:.16em;color:var(--ink);margin-top:0}
.cover-sub,.tagline{font-size:11.5px;color:#6E6858;margin-top:8px;letter-spacing:.06em}
.permit{margin-top:16px;border:1.5px solid var(--ink);background:rgba(255,255,255,.72)}
.permit-head{background:var(--red);color:#FFF7F5;display:flex;justify-content:space-between;align-items:center;padding:10px 12px}
.ph-l{font-family:var(--serif);font-size:15px;letter-spacing:.22em;font-weight:700}
.ph-r{font-family:"SF Mono",Consolas,monospace;font-size:8.5px;letter-spacing:.14em;opacity:.9}
.ph-no{color:#FFE3A8;letter-spacing:.1em}
.permit-grid{display:grid;grid-template-columns:1fr 1fr}
.pg-cell{padding:9px 12px;border-right:1px solid var(--rule)}
.pg-cell:last-child{border-right:0}
.pg-k{display:block;font-family:var(--serif);font-size:10px;letter-spacing:.16em;color:var(--muted)}
.pg-v{display:block;margin-top:5px;font-size:12px;color:#3A3830}
.panel{margin-top:14px;background:transparent;border:0;border-radius:0;padding:0}
.panel-head{border-bottom:2px solid var(--ink);padding-bottom:9px;margin-bottom:2px}
.pt{font-family:var(--serif);font-weight:700;color:var(--ink);letter-spacing:.2em}
.pte{color:var(--red)}
.field{margin-top:0;border-bottom:1px solid var(--rule);padding:11px 2px 9px}
.fhead{margin-bottom:6px}
.lab{font-family:var(--serif);font-size:12px;color:#3A3830;letter-spacing:.18em}
.code{color:#A8A191}
.fin{height:26px;border-bottom:1px dashed #B9B6AB;color:var(--ink)}
.fin::placeholder{color:#B2AFA5}
.cap{width:88px;height:26px;background:#EDEBE3;border:1px solid #B9B6AB;color:#2E2C26;letter-spacing:.24em}
.submit{background:var(--ink);color:#F4F2EC;font-weight:600;letter-spacing:.42em;margin-top:18px}
.ar{color:#F4F2EC}
.agree{color:#8C8677}
.agree a{color:var(--blue)}
.frule{background:var(--ink);height:2px}
.frow2{color:#9A9384}
`;

const L6_BRAND = `
    <div class="plate">
      <svg class="gear" viewBox="0 0 340 168" fill="none" stroke="#2A3B4D" stroke-width="1.4" stroke-linecap="round" stroke-linejoin="round">
        <path d="M46 26v34l-20 34a12 12 0 0010.5 18h53a12 12 0 0010.5-18l-20-34V26" fill="#EDF2F4"/>
        <path d="M38 26h24M40 60h20M46 86h34M52 96h22" stroke-width="1"/>
        <path d="M120 40h34v76a10 10 0 01-10 10h-14a10 10 0 01-10-10z" fill="#F5EFE2"/>
        <path d="M120 52h34M120 66h34M120 80h34M126 96h22M126 108h22" stroke-width="1"/>
        <path d="M196 44c0-8 6-14 14-14h6v22h-8v56a22 22 0 11-44 0v-30h-8V30h6c8 0 14 6 14 14z" fill="#EDF2F4"/>
        <path d="M182 84h16M182 96h16" stroke-width="1"/>
        <path d="M250 36v34l-22 38a13 13 0 0011 19h58a13 13 0 0011-19l-22-38V36z" fill="#F0EAE0"/>
        <path d="M242 36h16M244 66h12M244 84h34" stroke-width="1"/>
        <path d="M316 28v46M316 74l-12 34M316 74l12 34" stroke-width="1"/>
        <circle cx="316" cy="24" r="5" fill="#EDF2F4"/>
        <path d="M20 140h300" stroke="#C3CBD1" stroke-width="1"/>
      </svg>
      <div class="caption"><span>FIG. 1</span><span>常用危险化学品器皿与标识</span></div>
    </div>`;

const L6_CSS = `
:root{--ink:#1A2430;--muted:#8C8677;--paper:#F6F3EC;--blue:#1B4F8C;--rule:#D8D1BF;--red:#B23A32;--serif:"Songti SC",serif;--kai:"Kaiti SC","STKaiti",serif}
.phone{background:#F6F3EC}
.bg-layer{position:absolute;inset:0;z-index:0;background:
 repeating-linear-gradient(0deg,rgba(26,36,48,.035) 0 1px,transparent 1px 20px),
 repeating-linear-gradient(90deg,rgba(26,36,48,.035) 0 1px,transparent 1px 20px),
 radial-gradient(100% 45% at 50% 0%, rgba(27,79,140,.07), transparent 62%),
 linear-gradient(180deg,#FAF8F2,#F1EEE5)}
.status{color:#8C8677}
.logo{background:#1A2430;color:#F6F3EC;font-weight:700}
.id{color:#1A2430}
.idsub{color:#8C8677}
.ver{color:#8C8677}
.sheet{padding:46px 22px 14px}
.brand{margin-top:14px}
.plate{border:1px solid var(--rule);background:rgba(255,253,248,.8);padding:14px 16px 12px}
.gear{width:100%;height:auto;display:block}
.caption{display:flex;justify-content:space-between;margin-top:10px;padding-top:9px;border-top:1px solid var(--rule);
 font-family:var(--kai);font-size:11px;letter-spacing:.1em;color:var(--muted)}
.caption span:first-child{font-family:"SF Mono",Consolas,monospace;font-size:9px;letter-spacing:.18em;color:var(--blue)}
.btitle{font-family:var(--serif);font-size:34px;font-weight:700;letter-spacing:.16em;color:var(--ink);margin-top:18px}
.tagline{font-family:var(--kai);font-size:12.5px;color:#6E6858;margin-top:9px;letter-spacing:.06em}
.panel{margin-top:18px;background:transparent;border:0;padding:0}
.panel-head{border-bottom:1.5px solid var(--ink);padding-bottom:9px}
.pt{font-family:var(--serif);font-weight:700;color:var(--ink);letter-spacing:.2em}
.pte{color:var(--blue)}
.field{margin-top:0;border-bottom:1px solid var(--rule);padding:11px 2px 8px}
.fhead{margin-bottom:6px}
.lab{font-family:var(--kai);font-size:13px;color:#3A3830;letter-spacing:.14em}
.code{color:#A8A191}
.fin{height:26px;border-bottom:1px dashed #BDB6A5;color:var(--ink)}
.fin::placeholder{color:#B2AA93}
.cap{width:88px;height:26px;background:#EDEAE0;border:1px solid var(--rule);color:#2E2C26;letter-spacing:.24em}
.submit{background:var(--blue);color:#F6F3EC;font-weight:600;letter-spacing:.42em;margin-top:20px;box-shadow:0 12px 26px -16px rgba(27,79,140,.9)}
.ar{color:#F6F3EC}
.agree{color:#8C8677}
.agree a{color:var(--blue)}
.frule{background:var(--ink);height:1.5px}
.frow2{color:#9A9384}
`;

const defs = [
  ['login-lab-d-ledger.html','方案 L4 · 实验记录本（靛蓝布面账本）', L4_CSS, L4_BRAND, ''],
  ['login-lab-e-permit.html','方案 L5 · 作业许可单（工程表格）', L5_CSS, L5_BRAND, ''],
  ['login-lab-f-diagram.html','方案 L6 · 教科书插图（手绘器皿）', L6_CSS, '', L6_BRAND]
];

for (const [fn, title, css, brand, deco] of defs) {
  const html = `<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>${title}</title><style>
${COMMON}
${css}
.phone{width:375px;height:812px;position:relative;overflow:hidden}
.screen{width:100%;height:100%;position:relative;overflow:hidden}
</style></head><body><div class="phone"><div class="screen">${BODY(brand, deco)}</div></div></body></html>`;
  fs.writeFileSync(path.join(OUT, fn), html);
}
console.log('L4 L5 L6 generated');
