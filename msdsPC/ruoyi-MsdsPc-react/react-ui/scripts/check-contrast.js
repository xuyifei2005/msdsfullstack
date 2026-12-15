/**
 * 页面文本对比度巡检脚本（防回归工具）
 *
 * 用途：找出「看得见但看不清」的文本 —— 前景色与实际背景色对比度过低的元素。
 * 本项目历史上多次出现「深色主题残留样式压到明亮风格页面上」导致的白底白字 / 深底深字问题，
 * 每次都要靠人工肉眼发现。改动样式后请在浏览器控制台执行本脚本（或用 CDP 注入）跑一遍。
 *
 * 用法：
 *   1. 打开目标页面（已登录），F12 控制台粘贴本文件内容执行；
 *   2. 或用 DevTools MCP 的 evaluate_script 注入执行；
 *   3. 控制台会打印问题清单（选择器 / 文本 / 前景色 / 背景色 / 对比度）。
 *
 * 阈值：
 *   - 正文文本 < 4.5 : 1 视为不合格（WCAG AA）
 *   - 大号文本（>=18px 或 >=14px 粗体）< 3 : 1 视为不合格（WCAG AA Large）
 *   - 阈值可通过参数覆盖：__checkContrast(2.5)
 */
(function () {
  var MIN_NORMAL = 4.5;
  var MIN_LARGE = 3;

  function parseColor(str) {
    if (!str) return null;
    var m = str.match(/rgba?\(([^)]+)\)/);
    if (!m) return null;
    var p = m[1].split(',').map(function (x) { return parseFloat(x.trim()); });
    return { r: p[0], g: p[1], b: p[2], a: p.length > 3 ? p[3] : 1 };
  }

  function luminance(c) {
    function ch(v) {
      v = v / 255;
      return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
    return 0.2126 * ch(c.r) + 0.7152 * ch(c.g) + 0.0722 * ch(c.b);
  }

  function contrast(fg, bg) {
    var l1 = luminance(fg), l2 = luminance(bg);
    return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
  }

  function blend(fg, bg) {
    var a = fg.a;
    return { r: fg.r * a + bg.r * (1 - a), g: fg.g * a + bg.g * (1 - a), b: fg.b * a + bg.b * (1 - a), a: 1 };
  }

  /** 逐层向上合成祖先背景色，直到遇到不透明的一层 */
  function effectiveBackground(el) {
    var layers = [];
    var node = el;
    while (node && node.nodeType === 1) {
      var cs = getComputedStyle(node);
      var bg = parseColor(cs.backgroundColor);
      var hasImage = cs.backgroundImage && cs.backgroundImage !== 'none';
      if (bg && bg.a > 0) {
        layers.push({ c: bg, hasImage: hasImage });
        if (bg.a >= 0.999) break;
      } else if (hasImage) {
        // 渐变/图片背景：用其渐变起止色的中位近似，至少能识别「深色渐变上放深色字」
        var gm = cs.backgroundImage.match(/rgba?\([^)]+\)/g);
        if (gm && gm.length) {
          var c1 = parseColor(gm[0]);
          var c2 = parseColor(gm[gm.length - 1]);
          if (c1 && c2) {
            // 注意：渐变可能带 alpha（如 rgba(24,144,255,.1)），必须保留透明度，
            // 否则会把浅色半透明渐变误判成饱和深色，产生假阳性。
            layers.push({
              c: {
                r: (c1.r + c2.r) / 2,
                g: (c1.g + c2.g) / 2,
                b: (c1.b + c2.b) / 2,
                a: Math.max(c1.a, c2.a)
              },
              hasImage: true
            });
            break;
          }
        }
      }
      node = node.parentElement;
    }
    var base = { r: 255, g: 255, b: 255, a: 1 };
    for (var i = layers.length - 1; i >= 0; i--) {
      base = blend(layers[i].c, base);
    }
    return base;
  }

  function path(el) {
    var parts = [];
    var node = el;
    for (var d = 0; node && node.nodeType === 1 && d < 4; d++) {
      var tag = node.tagName.toLowerCase();
      var cls = (node.className && typeof node.className === 'string')
        ? node.className.trim().split(/\s+/).slice(0, 2).join('.') : '';
      parts.unshift(tag + (cls ? '.' + cls : ''));
      node = node.parentElement;
    }
    return parts.join(' > ');
  }

  window.__checkContrast = function (customMin) {
    var minNormal = customMin || MIN_NORMAL;
    var minLarge = customMin ? customMin : MIN_LARGE;
    var issues = [];
    var all = document.querySelectorAll('body *');
    for (var i = 0; i < all.length; i++) {
      var el = all[i];
      if (el.closest('script,style,noscript')) continue;
      var cs = getComputedStyle(el);
      if (cs.display === 'none' || cs.visibility === 'hidden' || parseFloat(cs.opacity) < 0.15) continue;
      // WCAG 1.4.3 明确豁免「失效（inactive）用户界面组件」，禁用态不计入对比度不合格
      if (el.closest('[disabled],[aria-disabled="true"],.ant-select-disabled,.ant-input-disabled,.ant-btn-disabled,.ant-picker-disabled')) continue;
      // 徽标滚动数字的过渡帧（.current 之外）不是稳定展示内容
      if (el.closest('.ant-scroll-number-only') && !el.classList.contains('current')) continue;
      var r = el.getBoundingClientRect();
      if (r.width < 2 || r.height < 2) continue;
      // 只处理自身直接包含文本的元素
      var own = '';
      for (var k = 0; k < el.childNodes.length; k++) {
        var n = el.childNodes[k];
        if (n.nodeType === 3) own += n.nodeValue;
      }
      own = own.replace(/\s+/g, ' ').trim();
      if (!own) continue;
      var fg = parseColor(cs.color);
      if (!fg) continue;
      // 徽标数字是滚动动画切分出的数字帧，它自己的底色只用于遮罩过渡，
      // 用户真正看到的是徽标底色，所以背景要从 .ant-badge-count 起算。
      var bgAnchor = el.closest('.ant-badge-count') || el;
      var bg = effectiveBackground(bgAnchor);
      var shown = fg.a < 1 ? blend(fg, bg) : fg;
      var ratio = contrast(shown, bg);
      var size = parseFloat(cs.fontSize);
      var bold = parseInt(cs.fontWeight, 10) >= 600;
      var isLarge = size >= 18 || (size >= 14 && bold);
      var limit = isLarge ? minLarge : minNormal;
      if (ratio < limit) {
        issues.push({
          selector: path(el),
          text: own.slice(0, 40),
          color: cs.color,
          bg: 'rgb(' + Math.round(bg.r) + ', ' + Math.round(bg.g) + ', ' + Math.round(bg.b) + ')',
          ratio: Math.round(ratio * 100) / 100,
          limit: limit
        });
      }
    }
    if (!issues.length) {
      console.log('%c[对比度巡检] 通过，未发现低对比度文本', 'color:#16a34a;font-weight:bold');
      return issues;
    }
    console.warn('[对比度巡检] 发现 ' + issues.length + ' 处低对比度文本：');
    console.table(issues);
    return issues;
  };

  console.log('[对比度巡检] 已注入，执行 __checkContrast() 开始检查');
})();
