/* ============================================================
 * 场景 2（7.74–17.75s）：勾选 10 条 → 生成标签 → A4 拼版
 * → 打印 → 标签飞到瓶身贴上。
 * 所有状态由 render(localT) 显式写入，保证逐帧 seek 确定。
 * ============================================================ */
(function () {
  "use strict";
  const D = window.DATA;
  const U = window.UI;

  window.SceneLabels = {
    build(root) {
      const stage = U.el("div", "lab-stage");
      root.appendChild(stage);

      /* ---------- 阶段 A：勾选窗口 ---------- */
      const winStage = U.el("div", "lab-win-stage");
      const win = U.el("div", "win");
      win.innerHTML =
        '<div class="win-titlebar">' +
        '<span class="win-dot rd"></span><span class="win-dot yl"></span><span class="win-dot gn"></span>' +
        '<span class="win-title">试剂簿 · 标签打印</span></div>';
      const body = U.el("div", "win-body");
      const table = U.el("div", "chem-table");
      const head = U.el("div", "ct-head");
      head.innerHTML =
        '<span class="ct-check-placeholder"></span>' +
        '<span class="ct-name">化学品名称</span>' +
        '<span class="ct-cas">CAS 号</span>' +
        '<span class="ct-spec">规格</span>';
      table.appendChild(head);

      const rows = [];
      D.CHEMICALS.forEach((c, i) => {
        const row = U.el("div", "ct-row");
        row.innerHTML =
          '<span class="ct-check"></span>' +
          '<span class="ct-name">' + c.name + "</span>" +
          '<span class="ct-cas">' + c.cas + "</span>" +
          '<span class="ct-spec">' + c.spec + "</span>";
        table.appendChild(row);
        rows.push(row);
      });
      body.appendChild(table);

      const footer = U.el("div", "lab-footer");
      const count = U.el("div", "ct-count");
      count.innerHTML = '已选 <b id="labCount">0</b> 条';
      const genBtn = U.el("button", "gen-btn", "生成标签");
      footer.appendChild(count);
      footer.appendChild(genBtn);
      body.appendChild(footer);
      win.appendChild(body);
      winStage.appendChild(win);
      stage.appendChild(winStage);

      /* ---------- 阶段 B：A4 拼版 ---------- */
      const a4Stage = U.el("div", "a4-stage");
      const a4 = U.el("div", "a4-paper");
      a4.innerHTML =
        '<div class="a4-head"><span class="t">A4 标签拼版预览</span>' +
        '<span class="badge">10 枚 / 版</span></div>';
      const a4Grid = U.el("div", "a4-grid");
      const a4Tags = [];
      D.CHEMICALS.forEach((c, i) => {
        const card = U.labelCard(c, i);
        card.style.opacity = "0";
        card.style.transform = "translateY(26px) scale(.92)";
        a4Grid.appendChild(card);
        a4Tags.push(card);
      });
      a4.appendChild(a4Grid);
      a4Stage.appendChild(a4);
      stage.appendChild(a4Stage);

      /* ---------- 阶段 C：打印机 ---------- */
      const printStage = U.el("div", "print-stage");
      const printer = U.el("div", "printer");
      printer.innerHTML =
        '<svg viewBox="0 0 560 380" xmlns="http://www.w3.org/2000/svg">' +
        '<rect x="150" y="18" width="260" height="150" rx="10" fill="#ffffff" stroke="#c9dcee" stroke-width="3"/>' +
        '<rect x="178" y="46" width="150" height="14" rx="7" fill="#d7e6f5"/>' +
        '<rect x="178" y="74" width="200" height="12" rx="6" fill="#e3eef9"/>' +
        '<rect x="178" y="98" width="180" height="12" rx="6" fill="#e3eef9"/>' +
        '<rect x="178" y="122" width="120" height="12" rx="6" fill="#e3eef9"/>' +
        '<rect x="40" y="150" width="480" height="210" rx="34" fill="url(#printerBody)" stroke="#c2d6ea" stroke-width="3"/>' +
        '<defs><linearGradient id="printerBody" x1="0" y1="0" x2="0" y2="1">' +
        '<stop offset="0" stop-color="#f2f8fe"/><stop offset="1" stop-color="#d8e7f6"/></linearGradient></defs>' +
        '<rect x="86" y="196" width="150" height="20" rx="10" fill="#c3d8ee"/>' +
        '<circle cx="452" cy="206" r="16" fill="#43cd80"/>' +
        '<rect x="150" y="250" width="260" height="46" rx="23" fill="#16324f"/>' +
        "</svg>";
      const printPaper = U.el("div", "print-paper");
      const ppGrid = U.el("div", "pp-grid");
      D.CHEMICALS.slice(0, 6).forEach((c, i) => {
        ppGrid.appendChild(U.labelCard(c, i));
      });
      printPaper.appendChild(ppGrid);
      printStage.appendChild(printer);
      printStage.appendChild(printPaper);
      stage.appendChild(printStage);

      /* ---------- 阶段 D：贴瓶（空瓶 + 飞行标签） ---------- */
      const pasteStage = U.el("div", "paste-stage");
      const pasteBottle = U.bottle(D.CHEMICALS[0], 282);
      const pasteLabel = pasteBottle.querySelector(".bottle-label");
      if (pasteLabel) pasteLabel.style.display = "none"; // 瓶身自带标签隐藏，由飞行标签贴上
      pasteStage.appendChild(pasteBottle);
      const pasteDone = U.el("div", "paste-done");
      pasteDone.innerHTML =
        '<span class="check"><svg viewBox="0 0 48 48"><circle cx="24" cy="24" r="22" fill="#43cd80"/><path d="M14 25l7 7 13-15" fill="none" stroke="#fff" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/></svg></span>' +
        "已贴 10 张标签";
      pasteStage.appendChild(pasteDone);
      stage.appendChild(pasteStage);

      /* 飞行标签：复用瓶身标签外观，独立定位，到达后停留在瓶身 */
      const flyLabel = U.el("div", "bottle-label fly-label");
      flyLabel.style.setProperty("--bw", "282px");
      flyLabel.innerHTML =
        '<div class="bl-name">乙醇（无水）</div>' +
        '<div class="bl-cas">CAS 64-17-5</div>' +
        '<div class="bl-row"><span class="bl-ghs">' + D.ghsSVG("flame", 46) +
        '</span><span class="bl-qr">' + U.qrSVG(46, 3, false) + "</span></div>";
      stage.appendChild(flyLabel);

      const countEl = count.querySelector("#labCount");

      /* 飞行轨迹坐标（全局 1080×1920） */
      const FLY_FROM = { x: 540, y: 648 };   // 打印机出纸口附近
      const FLY_TO = { x: 540, y: 879 };     // 瓶身标签中心（pasteStage top620 + 瓶内标签中心约259）
      const FLY_W = 226, FLY_H = 150;

      return {
        render(t) {
          /* A. 勾选：0.7s 起每行 0.16s */
          const winIn = U.seg(t, 0, 0.5);
          const winOut = 1 - U.seg(t, 3.25, 3.65);
          winStage.style.opacity = (winIn * winOut).toFixed(3);
          winStage.style.transform = "translateX(-50%) translateY(" + ((1 - winIn) * 30).toFixed(1) + "px)";
          let checked = 0;
          rows.forEach((row, i) => {
            const on = U.seg(t, 0.7 + i * 0.16, 0.92 + i * 0.16);
            row.classList.toggle("checked", on > 0.5);
            if (on > 0.5) checked++;
          });
          countEl.textContent = String(checked);
          /* 生成按钮脉冲 */
          const pulse = U.seg(t, 2.45, 2.7) * (1 - U.seg(t, 3.05, 3.3));
          const pulseScale = 1 + 0.06 * Math.sin(Math.min(1, pulse) * Math.PI);
          genBtn.style.transform = "scale(" + pulseScale.toFixed(3) + ")";
          genBtn.style.opacity = "1";

          /* B. A4 拼版：3.5s 入场，标签 3.75s 起 stagger；
                5.85s 起上移缩小退出，6.15s 完全消失（避免与打印机同框重叠） */
          const a4In = U.seg(t, 3.5, 4.1);
          const a4ExitP = U.seg(t, 5.85, 6.15);
          const a4Out = 1 - a4ExitP;
          a4Stage.style.opacity = (a4In * a4Out).toFixed(3);
          const a4TY = (1 - a4In) * 46 - 42 * a4ExitP;
          const a4SC = 0.94 + 0.06 * a4In - 0.05 * a4ExitP;
          a4Stage.style.transform = "translateX(-50%) translateY(" + a4TY.toFixed(1) + "px) scale(" + a4SC.toFixed(3) + ")";
          a4Tags.forEach((card, i) => {
            const p = U.seg(t, 3.75 + i * 0.07, 4.05 + i * 0.07);
            card.style.opacity = p.toFixed(3);
            card.style.transform = "translateY(" + ((1 - p) * 26).toFixed(1) + "px) scale(" + (0.92 + 0.08 * p).toFixed(3) + ")";
          });

          /* C. 打印机：6.12s 入场（A4 已近透明），纸张 6.62s 起吐出 */
          const prIn = U.seg(t, 6.12, 6.6);
          const prOut = 1 - U.seg(t, 7.6, 8.0);
          printStage.style.opacity = (prIn * prOut).toFixed(3);
          printStage.style.transform = "translateY(" + ((1 - prIn) * 44).toFixed(1) + "px)";
          const feed = U.seg(t, 6.7, 7.7);
          printPaper.style.transform = "translateY(" + (-26 + feed * 150).toFixed(1) + "px)";
          printPaper.style.opacity = U.seg(t, 6.6, 6.9).toFixed(3);

          /* D. 贴瓶：7.85s 瓶子入场；8.25s 标签飞行；9.15s 完成徽章 */
          const pasteIn = U.seg(t, 7.85, 8.4);
          const pasteOut = 1 - U.seg(t, 9.85, 10.01);
          pasteStage.style.opacity = (pasteIn * pasteOut).toFixed(3);
          pasteStage.style.transform = "translateY(" + ((1 - pasteIn) * 44).toFixed(1) + "px)";

          /* 飞行标签 */
          const fly = U.seg(t, 8.25, 9.0, U.easeInOutCubic);
          const flyVisible = U.seg(t, 8.18, 8.32);
          if (flyVisible > 0.01) {
            const x = U.lerp(FLY_FROM.x, FLY_TO.x, fly);
            const y = U.lerp(FLY_FROM.y, FLY_TO.y, fly);
            const rot = U.lerp(-9, 0, fly);
            let scale = U.lerp(1.08, 1, fly);
            const land = U.seg(t, 9.0, 9.22);
            if (land > 0 && land < 1) scale *= 1 + 0.07 * Math.sin(land * Math.PI);
            flyLabel.style.display = "block";
            flyLabel.style.opacity = flyVisible.toFixed(3);
            flyLabel.style.left = (x - FLY_W / 2).toFixed(1) + "px";
            flyLabel.style.top = (y - FLY_H / 2).toFixed(1) + "px";
            flyLabel.style.transform = "rotate(" + rot.toFixed(2) + "deg) scale(" + scale.toFixed(3) + ")";
          } else {
            flyLabel.style.display = "none";
          }

          /* 完成徽章 */
          const done = U.seg(t, 9.15, 9.55, U.easeOutBack);
          pasteDone.style.opacity = U.seg(t, 9.15, 9.4).toFixed(3);
          pasteDone.style.transform = "scale(" + (0.6 + 0.4 * done).toFixed(3) + ")";
        },
      };
    },
  };
})();
