/* ============================================================
 * 场景 4（25.68–30.02s）：结尾转化卡
 * Logo → 标题 → 副标题 → 小程序码 → CTA → 公司名 依次入场。
 * 二维码：先同步显示占位码；若 assets/img/miniprogram-qr.png 存在则替换。
 * ============================================================ */
(function () {
  "use strict";
  const D = window.DATA;
  const U = window.UI;

  window.SceneCta = {
    build(root) {
      const scene = U.el("div", "cta-scene");
      scene.innerHTML =
        '<div class="cta-glow g1"></div><div class="cta-glow g2"></div>' +
        '<div class="cta-logo" id="ctaLogo">' + D.logoSVG(120) + "</div>" +
        '<div class="cta-title" id="ctaTitle">试剂簿</div>' +
        '<div class="cta-sub" id="ctaSub">' + D.BRAND.fullSub + "</div>" +
        '<div class="cta-qr-card" id="ctaQrCard">' +
          '<div class="cta-qr" id="ctaQr"></div>' +
          '<div class="cta-qr-tip"><span class="wx">微信扫码</span> · 免费查询</div>' +
        "</div>" +
        '<div class="cta-cta" id="ctaCta">免费先查 2 条</div>' +
        '<div class="cta-company" id="ctaCompany">' + D.BRAND.company + "</div>";
      root.appendChild(scene);

      /* 二维码：先占位，再尝试真实图片 */
      const qrBox = scene.querySelector("#ctaQr");
      qrBox.innerHTML = U.qrSVG(380, 99, true);
      const img = new Image();
      img.src = "assets/img/miniprogram-qr.png";
      img.onload = function () {
        qrBox.innerHTML = "";
        img.style.width = "100%";
        img.style.height = "100%";
        img.style.objectFit = "contain";
        qrBox.appendChild(img);
      };

      const logo = scene.querySelector("#ctaLogo");
      const title = scene.querySelector("#ctaTitle");
      const sub = scene.querySelector("#ctaSub");
      const qrCard = scene.querySelector("#ctaQrCard");
      const cta = scene.querySelector("#ctaCta");
      const company = scene.querySelector("#ctaCompany");

      function enter(node, t, a, b, dy) {
        const p = U.seg(t, a, b, U.easeOutBack);
        node.style.opacity = U.seg(t, a, a + 0.28).toFixed(3);
        node.style.transform =
          "translateY(" + U.lerp(dy || 46, 0, p).toFixed(1) + "px) scale(" +
          U.lerp(0.9, 1, p).toFixed(3) + ")";
      }

      return {
        render(t) {
          enter(logo, t, 0.05, 0.55, 30);
          enter(title, t, 0.22, 0.72, 40);
          enter(sub, t, 0.40, 0.85, 34);
          enter(qrCard, t, 0.62, 1.12, 54);
          enter(cta, t, 1.05, 1.55, 48);
          enter(company, t, 1.35, 1.85, 30);

          /* 二维码卡片轻微呼吸光晕 */
          const breathe = 1 + 0.012 * Math.sin(Math.max(0, t - 1.1) * 2.4);
          qrCard.style.boxShadow =
            "0 44px 90px rgba(0,0,0,.38), 0 0 0 " + (6 + 4 * Math.sin(Math.max(0, t - 1.1) * 2.4)).toFixed(1) + "px rgba(64,169,255,.18)";
          qrCard.style.transform =
            "translateY(" + U.lerp(54, 0, U.seg(t, 0.62, 1.12, U.easeOutBack)).toFixed(1) +
            "px) scale(" + (U.lerp(0.9, 1, U.seg(t, 0.62, 1.12, U.easeOutBack)) * breathe).toFixed(4) + ")";
        },
      };
    },
  };
})();
