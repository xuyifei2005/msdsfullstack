/* ============================================================
 * 调度器：根据全局时间 t 切换场景、调用逐帧 render、驱动全局字幕 cues。
 * 对外暴露 window.seek(t)，供 Playwright 逐帧截图。
 * ============================================================ */
(function () {
  "use strict";
  const TL = window.TIMELINE;
  const U = window.UI;
  const $ = (id) => document.getElementById(id);

  /* 顶部品牌 Logo */
  $("brandLogo").innerHTML = window.DATA.logoSVG(74);

  /* 构建四个场景 */
  const builders = {
    cas: window.SceneCas,
    labels: window.SceneLabels,
    scan: window.SceneScan,
    cta: window.SceneCta,
  };
  const instances = {};
  Object.keys(builders).forEach((id) => {
    instances[id] = builders[id].build($("scene-" + id));
  });

  /* 为每个全局字幕段 cue 预建字幕组 */
  const subtitle = $("subtitle");
  const cueEls = TL.cues.map((cue) => {
    const wrap = document.createElement("div");
    wrap.className = "sub-wrap";
    cue.lines.forEach((line) => {
      const d = document.createElement("div");
      d.className = "sub-line" + (cue.lg ? " sub-lg" : "");
      d.textContent = line;
      wrap.appendChild(d);
    });
    subtitle.appendChild(wrap);
    return { cue, wrap };
  });

  const topbar = $("topbar");
  const ctaStart = TL.scenes[3].start;

  function seek(t) {
    /* 定位当前场景 */
    let cur = TL.scenes[0];
    for (const sc of TL.scenes) {
      if (t >= sc.start && t < sc.end) { cur = sc; break; }
    }
    if (t >= TL.duration) cur = TL.scenes[TL.scenes.length - 1];

    /* 场景显隐 + 逐帧渲染 */
    TL.scenes.forEach((sc) => {
      const el = $("scene-" + sc.scene);
      const active = sc.id === cur.id;
      el.classList.toggle("active", active);
      if (active) instances[sc.scene].render(t - sc.start, sc.dur);
    });

    /* 字幕段：按各自 cue 时间淡入淡出 */
    cueEls.forEach(({ cue, wrap }) => {
      const fin = U.seg(t, cue.start, cue.start + 0.22);
      const fout = 1 - U.seg(t, cue.end - 0.22, cue.end);
      const op = U.clamp(Math.min(fin, fout));
      wrap.style.opacity = op.toFixed(3);
      wrap.style.display = op > 0.01 ? "flex" : "none";
      wrap.style.transform = "translateY(" + ((1 - op) * 16).toFixed(1) + "px)";
    });

    /* 顶部品牌栏在结尾深蓝场景前淡出 */
    const topOp = 1 - U.seg(t, ctaStart - 0.35, ctaStart);
    topbar.style.opacity = topOp.toFixed(3);
  }

  /* 初始帧 */
  seek(0);
  window.seek = seek;
  window.__ready = true;

  /* 开发辅助：?guide=1 显示安全区；?play=1 浏览器实时预览 */
  if (location.search.indexOf("guide=1") >= 0) document.body.classList.add("guide-on");
  if (location.search.indexOf("play=1") >= 0) {
    const t0 = performance.now();
    (function loop(now) {
      seek(((now - t0) / 1000) % TL.duration);
      requestAnimationFrame(loop);
    })(t0);
  }
})();
