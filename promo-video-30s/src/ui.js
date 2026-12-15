/* ============================================================
 * 试剂簿 30s 宣传动画 —— UI 工具库
 * 纯函数 + 组件工厂；所有动态状态由场景 render(t) 显式写入，
 * 不使用 CSS animation/transition，保证逐帧 seek 确定可复现。
 * ============================================================ */
(function () {
  "use strict";

  /* ---------- 数学 / 时间 ---------- */
  const clamp = (v, a, b) => Math.max(a == null ? 0 : a, Math.min(b == null ? 1 : b, v));
  const lerp = (a, b, p) => a + (b - a) * p;
  const seg = (t, a, b, ease) => {
    if (b <= a) return t >= b ? 1 : 0;
    let p = clamp((t - a) / (b - a));
    return ease ? ease(p) : p;
  };
  const inRange = (t, a, b) => t >= a && t < b;

  const easeOutCubic = (p) => 1 - Math.pow(1 - p, 3);
  const easeInCubic = (p) => p * p * p;
  const easeInOutCubic = (p) => (p < 0.5 ? 4 * p * p * p : 1 - Math.pow(-2 * p + 2, 3) / 2);
  const easeOutBack = (p) => {
    const c1 = 1.70158, c3 = c1 + 1;
    return 1 + c3 * Math.pow(p - 1, 3) + c1 * Math.pow(p - 1, 2);
  };

  /* ---------- DOM ---------- */
  function el(tag, cls, html) {
    const n = document.createElement(tag);
    if (cls) n.className = cls;
    if (html != null) n.innerHTML = html;
    return n;
  }

  /* 确定性伪随机（mulberry32），保证二维码/装饰每帧一致 */
  function rng(seed) {
    let a = seed >>> 0;
    return function () {
      a |= 0; a = (a + 0x6d2b79f5) | 0;
      let t = Math.imul(a ^ (a >>> 15), 1 | a);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  /* ---------- 伪二维码（29×29，三定位角 + 可选中心 logo） ---------- */
  function qrSVG(size, seed, withLogo) {
    const N = 29, cell = 100 / N;
    const rand = rng(seed || 7);
    let rects = "";
    const inFinder = (r, c) =>
      (r < 7 && c < 7) || (r < 7 && c >= N - 7) || (r >= N - 7 && c < 7);
    for (let r = 0; r < N; r++) {
      for (let c = 0; c < N; c++) {
        if (inFinder(r, c)) continue;
        if (rand() > 0.52) {
          rects += '<rect x="' + (c * cell).toFixed(2) + '" y="' + (r * cell).toFixed(2) +
            '" width="' + cell.toFixed(2) + '" height="' + cell.toFixed(2) + '" fill="#10233f"/>';
        }
      }
    }
    const finder = (x, y) =>
      '<rect x="' + x + '" y="' + y + '" width="' + (7 * cell) + '" height="' + (7 * cell) + '" rx="1.4" fill="#10233f"/>' +
      '<rect x="' + (x + cell) + '" y="' + (y + cell) + '" width="' + (5 * cell) + '" height="' + (5 * cell) + '" rx="1" fill="#fff"/>' +
      '<rect x="' + (x + 2 * cell) + '" y="' + (y + 2 * cell) + '" width="' + (3 * cell) + '" height="' + (3 * cell) + '" rx="0.6" fill="#10233f"/>';
    let logo = "";
    if (withLogo) {
      const cx = 50, cy = 50, w = 22;
      logo =
        '<rect x="' + (cx - w / 2) + '" y="' + (cy - w / 2) + '" width="' + w + '" height="' + w + '" rx="5" fill="#fff" stroke="#d5e4f4" stroke-width="1.5"/>' +
        '<g transform="translate(' + (cx - 7) + ',' + (cy - 8) + ') scale(0.15)">' +
        '<path d="M40 22h16M44 22v20L28 66a8 8 0 0 0 7 12h26a8 8 0 0 0 7-12L52 42V22" stroke="#0958d9" stroke-width="6" fill="none" stroke-linecap="round" stroke-linejoin="round"/>' +
        '<path d="M35 60h26" stroke="#0958d9" stroke-width="6" stroke-linecap="round"/></g>';
    }
    return (
      '<svg width="' + size + '" height="' + size + '" viewBox="0 0 100 100" xmlns="http://www.w3.org/2000/svg" shape-rendering="crispEdges">' +
      '<rect width="100" height="100" fill="#fff"/>' + rects +
      finder(0, 0) + finder((N - 7) * cell, 0) + finder(0, (N - 7) * cell) + logo +
      "</svg>"
    );
  }

  /* ---------- 试剂瓶 ---------- */
  function bottle(opts) {
    opts = opts || {};
    const w = opts.width || 220;
    const chem = opts.chem || { name: opts.name || "乙醇（无水）", cas: opts.cas || "64-17-5", ghs: opts.ghs || ["flame"] };
    const ghsKind = chem.ghs && chem.ghs[0] ? chem.ghs[0] : "flame";
    const root = el("div", "bottle");
    root.style.setProperty("--bw", w + "px");
    root.innerHTML =
      '<div class="bottle-cap"></div>' +
      '<div class="bottle-neck"></div>' +
      '<div class="bottle-body"><div class="bottle-liquid"></div><div class="bottle-shine"></div>' +
        '<div class="bottle-label">' +
          '<div class="bl-name">' + chem.name + "</div>" +
          '<div class="bl-cas">' + chem.cas + "</div>" +
          '<div class="bl-row"><span class="bl-ghs">' + window.DATA.ghsSVG(ghsKind, 46) +
          '</span><span class="bl-qr">' + qrSVG(46, opts.seed || 3, false) + "</span></div>" +
        "</div>" +
      "</div>";
    return root;
  }

  /* ---------- 手机外框 ---------- */
  function phone(screenHTML, cls) {
    const root = el("div", "phone" + (cls ? " " + cls : ""));
    root.innerHTML =
      '<div class="phone-frame"><div class="phone-notch"></div>' +
      '<div class="phone-screen">' + (screenHTML || "") + "</div></div>";
    return root;
  }

  /* ---------- 电脑窗口 ---------- */
  function win(title, bodyHTML, cls) {
    const root = el("div", "win" + (cls ? " " + cls : ""));
    root.innerHTML =
      '<div class="win-titlebar">' +
      '<span class="win-dot rd"></span><span class="win-dot yl"></span><span class="win-dot gn"></span>' +
      '<span class="win-title">' + title + "</span></div>" +
      '<div class="win-body">' + (bodyHTML || "") + "</div>";
    return root;
  }

  /* ---------- 标签卡（A4 / 打印纸 / 飞行标签通用） ---------- */
  function labelCard(chem, idx) {
    const c = chem || window.DATA.CHEMICALS[idx || 0];
    const ghs = c.ghs
      ? '<span class="lc-ghs">' + window.DATA.ghsSVG(c.ghs, 36) + "</span>"
      : '<span class="lc-noghs">—</span>';
    const card = el("div", "label-card");
    card.innerHTML =
      '<div class="lc-head">' + ghs + '<span class="lc-name">' + c.name + "</span></div>" +
      '<div class="lc-cas">CAS ' + c.cas + "</div>" +
      '<div class="lc-foot"><span class="lc-qr">' + qrSVG(48, (idx || 0) + 11, false) +
      '</span><span class="lc-spec">' + c.spec + "</span></div>";
    return card;
  }

  window.UI = {
    clamp, lerp, seg, inRange, el, rng, qrSVG,
    easeOutCubic, easeInCubic, easeInOutCubic, easeOutBack,
    bottle, phone, win, labelCard,
  };
})();
