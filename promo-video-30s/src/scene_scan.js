/* 场景 3（17.75–25.68s）：手机扫码 → MSDS 详情（扫码线 → 成功 → 详情滚动） */
window.SceneScan = (function () {
  "use strict";
  const U = window.UI, D = window.DATA;

  const OK_SVG =
    '<svg viewBox="0 0 48 48" fill="none"><path d="M12 25l8 8 16-18" stroke="#fff" stroke-width="6" stroke-linecap="round" stroke-linejoin="round"/></svg>';

  function build(root) {
    root.innerHTML = "";
    const stage = U.el("div", "scan-stage");
    root.appendChild(stage);

    const phoneStage = U.el("div", "scan-phone-stage");
    const phoneScale = U.el("div", "phone-scale");
    phoneScale.style.transform = "scale(.78)";

    /* ---- 扫码屏 ---- */
    const scanScreen = U.el("div", "scan-screen");
    scanScreen.innerHTML =
      '<div class="scan-top"><div class="st-title">扫一扫</div>' +
      '<div class="st-tip">将瓶身二维码放入框内，即可识别</div></div>' +
      '<div class="scan-frame">' +
        '<span class="scan-corner tl"></span><span class="scan-corner tr"></span>' +
        '<span class="scan-corner bl"></span><span class="scan-corner br"></span>' +
        '<div class="scan-qr">' + U.qrSVG(280, 21, false) + "</div>" +
        '<div class="scan-line"></div>' +
        '<div class="scan-success"><div class="ok-circle">' + OK_SVG + '</div>' +
        '<div class="ok-text">识别成功</div></div>' +
      "</div>";

    /* ---- MSDS 详情屏 ---- */
    const eth = D.ETHANOL;
    let cardsHTML = "";
    eth.sections.forEach((sec) => {
      let rows = "";
      sec.rows.forEach((r) => {
        rows += '<div class="msds-row"><span class="msds-k">' + r[0] + '</span><span class="msds-v">' + r[1] + "</span></div>";
      });
      let extra = "";
      if (sec.hazard) {
        extra =
          '<div class="msds-hazard"><span class="ghs">' + D.ghsSVG("flame", 64) + "</span>" +
          "<div><div class=\"ht\">" + eth.hazardClass + " · " + eth.signal + "</div>" +
          '<div class="hs">' + eth.hCode + "</div></div></div>";
      }
      cardsHTML +=
        '<div class="msds-card"><div class="msds-card-title">' + sec.t + "</div>" + extra + rows + "</div>";
    });
    const msdsScreen = U.el("div", "msds-screen");
    msdsScreen.innerHTML =
      '<div class="msds-header"><span class="mh-tag">MSDS 安全说明书</span>' +
      '<div class="mh-name">' + eth.name + "</div>" +
      '<div class="mh-cas">CAS ' + eth.cas + " · " + eth.en.split(" · ")[0] + "</div></div>" +
      '<div class="msds-scroll"><div class="msds-list">' + cardsHTML + "</div></div>";

    const phone = U.phone("", "scan-phone");
    phone.querySelector(".phone-screen").appendChild(scanScreen);
    phone.querySelector(".phone-screen").appendChild(msdsScreen);
    phoneScale.appendChild(phone);
    phoneStage.appendChild(phoneScale);
    stage.appendChild(phoneStage);

    /* 缓存 */
    const scanLine = scanScreen.querySelector(".scan-line");
    const scanSuccess = scanScreen.querySelector(".scan-success");
    const scanQr = scanScreen.querySelector(".scan-qr");
    const msdsList = msdsScreen.querySelector(".msds-list");

    return {
      render(t) {
        /* 手机入场 */
        const phIn = U.seg(t, 0.0, 0.55, U.easeOutCubic);
        phoneStage.style.opacity = phIn.toFixed(3);
        phoneStage.style.transform =
          "translateX(-50%) translateY(" + U.lerp(70, 0, phIn).toFixed(1) + "px) scale(" +
          U.lerp(0.95, 1, phIn).toFixed(3) + ")";

        /* 扫码线往复（0.5s 起，到 2.9s） */
        const scanActive = U.seg(t, 0.5, 0.8) * (1 - U.seg(t, 2.85, 3.1));
        const cycle = (t * 0.9) % 1;
        const lineTop = 20 + cycle * 420;
        scanLine.style.opacity = scanActive.toFixed(3);
        scanLine.style.top = lineTop.toFixed(1) + "px";

        /* 二维码轻微呼吸 */
        const qrScale = 1 + 0.02 * Math.sin(t * 3);
        scanQr.style.transform = "translate(-50%,-50%) scale(" + qrScale.toFixed(3) + ")";

        /* 成功遮罩 2.95s 弹出 */
        const okIn = U.seg(t, 2.95, 3.3, U.easeOutBack);
        scanSuccess.style.opacity = U.seg(t, 2.95, 3.15).toFixed(3);
        const okCircle = scanSuccess.querySelector(".ok-circle");
        okCircle.style.transform = "scale(" + U.lerp(0.3, 1, okIn).toFixed(3) + ")";

        /* 扫码屏 → MSDS 屏 3.35s 切换 */
        const toMsds = U.seg(t, 3.35, 3.85, U.easeInOutCubic);
        scanScreen.style.opacity = (1 - toMsds).toFixed(3);
        scanScreen.style.transform = "translateY(" + (-40 * toMsds).toFixed(1) + "px)";
        msdsScreen.style.opacity = toMsds.toFixed(3);
        msdsScreen.style.transform = "translateY(" + U.lerp(46, 0, toMsds).toFixed(1) + "px)";

        /* MSDS 列表滚动（3.85s 起，缓慢上移展示更多卡片） */
        const scroll = U.seg(t, 3.85, 7.6, U.easeInOutCubic);
        msdsList.style.transform = "translateY(" + (-220 * scroll).toFixed(1) + "px)";

        /* 手机轻微浮动 */
        const floatY = Math.sin((t * 2 * Math.PI) / 3.6) * 4;
        phone.style.transform = "translateY(" + floatY.toFixed(1) + "px)";
      },
    };
  }

  return { build };
})();
