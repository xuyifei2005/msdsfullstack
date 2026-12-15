/* 场景 1（0–7.74s）：瓶子 CAS 特写 → 手机输入 → MSDS 结果 */
window.SceneCas = (function () {
  "use strict";
  const U = window.UI, D = window.DATA;
  const CAS = "64-17-5";

  const SEARCH_ICON =
    '<svg viewBox="0 0 24 24" fill="none" stroke="#1890ff" stroke-width="2.6" stroke-linecap="round"><circle cx="10.5" cy="10.5" r="6.5"/><path d="M15.5 15.5 21 21"/></svg>';
  const ZOOM_ICON =
    '<svg viewBox="0 0 24 24" fill="none" stroke="#0958d9" stroke-width="2.4" stroke-linecap="round"><circle cx="10.5" cy="10.5" r="6.5"/><path d="M15.5 15.5 21 21"/></svg>';

  function build(root) {
    root.innerHTML = "";
    const stage = U.el("div", "cas-stage");
    root.appendChild(stage);

    /* ---- 瓶子舞台 ---- */
    const bottleStage = U.el("div", "cas-bottle-stage");
    const bottleWrap = U.el("div", "cas-bottle-wrap");
    const bottle = U.bottle({ name: "乙醇（无水）", cas: CAS, ghs: ["flame"], width: 360, seed: 3 });
    bottleWrap.appendChild(bottle);
    bottleStage.appendChild(bottleWrap);

    const badge = U.el("div", "cas-badge");
    badge.innerHTML =
      '<span class="cb-icon">' + ZOOM_ICON + '</span>' +
      '<span class="cb-label">CAS</span><span class="cb-text">' + CAS + "</span>";
    bottleStage.appendChild(badge);
    stage.appendChild(bottleStage);

    /* ---- 手机舞台 ---- */
    const phoneStage = U.el("div", "cas-phone-stage");
    const phoneScale = U.el("div", "phone-scale");
    phoneScale.style.transform = "scale(.78)";
    const eth = D.ETHANOL;
    const screenHTML =
      '<div class="cas-screen-inner">' +
        '<div class="search-box">' +
          '<span class="search-icon">' + SEARCH_ICON + "</span>" +
          '<span class="search-input"><span class="search-text"></span><span class="search-caret"></span></span>' +
          '<span class="search-btn">查询</span>' +
        "</div>" +
        '<div class="search-loading"><span class="loader"></span><span class="loading-text">正在查询…</span></div>' +
        '<div class="result-card">' +
          '<div class="rc-head"><span class="ghs">' + D.ghsSVG("flame", 78) + "</span>" +
            "<div><div class=\"rc-name\">" + eth.name + "</div>" +
            '<div class="rc-en">' + eth.en + "</div></div></div>" +
          '<div class="rc-cas-line"><span class="k">CAS 登记号</span><span class="v">' + eth.cas + "</span></div>" +
          '<div class="rc-grid">' +
            '<div class="rc-field"><div class="k">分子式</div><div class="v">' + eth.formula + "</div></div>" +
            '<div class="rc-field"><div class="k">分子量</div><div class="v">' + eth.molwt + "</div></div>" +
            '<div class="rc-field"><div class="k">UN 编号</div><div class="v">' + eth.un + "</div></div>" +
            '<div class="rc-field"><div class="k">危险性类别</div><div class="v">' + eth.hazardClass + "</div></div>" +
          "</div>" +
          '<div class="rc-hazard"><span class="ghs">' + D.ghsSVG("flame", 54) + "</span>" +
            "<div><div class=\"ht\">警告 · 高度易燃</div>" +
            '<div class="hs">' + eth.hCode + "</div></div></div>" +
          '<div class="rc-msds"><span class="dot"></span>MSDS 安全说明书已收录，可扫码查看</div>' +
        "</div>" +
      "</div>";
    const phone = U.phone(screenHTML, "cas-phone");
    phoneScale.appendChild(phone);
    phoneStage.appendChild(phoneScale);
    stage.appendChild(phoneStage);

    /* ---- 缓存 ---- */
    const casEl = bottle.querySelector(".bl-cas");
    const searchText = phone.querySelector(".search-text");
    const caret = phone.querySelector(".search-caret");
    const searchBtn = phone.querySelector(".search-btn");
    const loading = phone.querySelector(".search-loading");
    const loader = phone.querySelector(".loader");
    const rc = phone.querySelector(".result-card");
    const rcKids = Array.prototype.slice.call(rc.children);

    return {
      render(t) {
        /* 瓶子入场 + 推近 + 浮动 */
        const pIn = U.seg(t, 0.0, 0.6, U.easeOutBack);
        const push = U.seg(t, 0.6, 2.9, U.easeInOutCubic);
        const floatY = Math.sin((t * 2 * Math.PI) / 2.6) * 6;
        bottleWrap.style.opacity = String(U.clamp(pIn * 1.4));
        bottleWrap.style.transform =
          "translateY(" + U.lerp(0, -16, push).toFixed(1) + "px) scale(" +
          U.lerp(0.82, 1.0, pIn).toFixed(3) + " " + U.lerp(1.0, 1.1, push).toFixed(3) + ")";
        bottle.style.transform = "translateY(" + floatY.toFixed(1) + "px)";

        /* CAS 高亮 + 徽章 */
        const hot = U.seg(t, 1.5, 1.9);
        casEl.classList.toggle("hot", hot > 0.4);
        const bIn = U.seg(t, 1.9, 2.5, U.easeOutBack);
        badge.style.display = bIn > 0.01 ? "flex" : "none";
        badge.style.opacity = bIn.toFixed(3);
        badge.style.transform = "scale(" + U.lerp(0.6, 1, bIn).toFixed(3) + ") translateY(" + U.lerp(22, 0, bIn).toFixed(1) + "px)";

        /* 瓶子舞台出场 */
        const out = U.seg(t, 2.9, 3.5, U.easeInCubic);
        bottleStage.style.opacity = (1 - out).toFixed(3);
        bottleStage.style.transform = "translateY(" + (-64 * out).toFixed(1) + "px)";

        /* 手机舞台入场 */
        const phIn = U.seg(t, 3.0, 3.75, U.easeOutCubic);
        phoneStage.style.opacity = phIn.toFixed(3);
        phoneStage.style.transform =
          "translateX(-50%) translateY(" + U.lerp(96, 0, phIn).toFixed(1) + "px) scale(" +
          U.lerp(0.94, 1, phIn).toFixed(3) + ")";

        /* 逐字输入 CAS */
        const n = Math.floor(U.seg(t, 3.5, 4.62) * CAS.length);
        searchText.textContent = CAS.slice(0, n);
        caret.style.opacity = Math.floor(t * 2.2) % 2 === 0 ? "1" : "0.15";

        /* 查询按钮按压 */
        const press = U.seg(t, 4.62, 4.9);
        searchBtn.style.transform = "scale(" + (1 - 0.07 * Math.sin(press * Math.PI)).toFixed(3) + ")";

        /* 加载 */
        const loadIn = U.seg(t, 4.72, 5.0);
        const loadOut = U.seg(t, 5.28, 5.48);
        loading.style.display = loadIn > 0.01 && loadOut < 1 ? "flex" : "none";
        loading.style.opacity = (loadIn * (1 - loadOut)).toFixed(3);
        loader.style.transform = "rotate(" + ((t * 360) / 0.8).toFixed(1) + "deg)";

        /* 结果卡入场 + 子项 stagger */
        const rcIn = U.seg(t, 5.35, 6.0, U.easeOutCubic);
        rc.style.opacity = rcIn.toFixed(3);
        rc.style.transform = "translateY(" + U.lerp(46, 0, rcIn).toFixed(1) + "px)";
        rcKids.forEach((kid, i) => {
          const p = U.seg(t, 5.5 + i * 0.13, 5.85 + i * 0.13, U.easeOutCubic);
          kid.style.opacity = p.toFixed(3);
          kid.style.transform = "translateY(" + U.lerp(18, 0, p).toFixed(1) + "px)";
        });

        /* 手机轻微浮动 */
        const phFloat = Math.sin((t * 2 * Math.PI) / 3.4) * 4 * U.seg(t, 6.1, 6.6);
        phone.style.transform = "translateY(" + phFloat.toFixed(1) + "px)";
      },
    };
  }

  return { build };
})();
