/* ============================================================
 * 试剂簿 30s 宣传动画 —— 数据层（品牌 / 化学品 / MSDS / 图标）
 * 所有文案与 CAS 号均为真实标准数据，保证 To B 专业可信。
 * ============================================================ */
(function () {
  "use strict";

  const BRAND = {
    name: "试剂簿",
    sub: "化学品安全管理",
    fullSub: "化学品安全管理 · MSDS 与标签",
    company: "西安安备思软件有限公司",
    cta: "免费先查 2 条",
  };

  /* 品牌 Logo：蓝色渐变圆角方块 + 白色烧瓶 */
  function logoSVG(size) {
    const s = size || 74;
    return (
      '<svg width="' + s + '" height="' + s + '" viewBox="0 0 96 96" fill="none" xmlns="http://www.w3.org/2000/svg">' +
      '<defs><linearGradient id="lg" x1="0" y1="0" x2="96" y2="96">' +
      '<stop offset="0" stop-color="#36a3ff"/><stop offset="1" stop-color="#0958d9"/></linearGradient></defs>' +
      '<rect x="4" y="4" width="88" height="88" rx="24" fill="url(#lg)"/>' +
      '<path d="M40 22h16M44 22v20L28 66a8 8 0 0 0 7 12h26a8 8 0 0 0 7-12L52 42V22" stroke="#fff" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>' +
      '<path d="M35 60h26" stroke="#fff" stroke-width="5" stroke-linecap="round"/>' +
      '<circle cx="44" cy="68" r="3.4" fill="#fff"/><circle cx="54" cy="71" r="2.6" fill="#fff"/>' +
      "</svg>"
    );
  }

  /* GHS 危险象形图（红菱形 + 黑色符号），kind: flame/exclaim/corrosion/skull/oxidizer/environment */
  function ghsSVG(kind, size) {
    const s = size || 48;
    const diamond =
      '<rect x="10" y="10" width="76" height="76" rx="6" transform="rotate(45 48 48)" fill="#fff" stroke="#e2231a" stroke-width="5"/>';
    let sym = "";
    switch (kind) {
      case "flame":
        sym =
          '<path d="M48 24c3 9-6 12-6 21a12 12 0 0 0 24 0c0-6-4-9-7-13-1 4-4 5-4 5 2-6-2-10-7-13z" fill="#111"/>' +
          '<path d="M48 66c-3 0-6-2.6-6-6 0-4 3-6 4-9 1 3 4 4 4 8 0 3-1 7-2 7z" fill="#fff"/>';
        break;
      case "exclaim":
        sym =
          '<rect x="44" y="26" width="8" height="28" rx="4" fill="#111"/><circle cx="48" cy="64" r="5" fill="#111"/>';
        break;
      case "corrosion":
        sym =
          '<path d="M30 30l14 6-3 8-14-6z" fill="#111"/><path d="M52 44l14 6-3 8-14-6z" fill="#111"/>' +
          '<path d="M28 60c6 2 12 2 18 0M50 70c6 2 12 2 18 0" stroke="#111" stroke-width="4" stroke-linecap="round" fill="none"/>';
        break;
      case "skull":
        sym =
          '<path d="M48 24c-12 0-20 8-20 20 0 7 3 11 7 14v8h26v-8c4-3 7-7 7-14 0-12-8-20-20-20z" fill="#111"/>' +
          '<circle cx="40" cy="44" r="5" fill="#fff"/><circle cx="56" cy="44" r="5" fill="#fff"/>' +
          '<path d="M44 58h8M48 58v8" stroke="#fff" stroke-width="3"/>';
        break;
      case "oxidizer":
        sym =
          '<circle cx="48" cy="52" r="14" fill="none" stroke="#111" stroke-width="5"/>' +
          '<path d="M48 22v14M42 28l6-6 6 6" stroke="#111" stroke-width="5" stroke-linecap="round" stroke-linejoin="round" fill="none"/>';
        break;
      case "environment":
        sym =
          '<path d="M48 30c-10 0-18 8-18 18 0 12 18 24 18 24s18-12 18-24c0-10-8-18-18-18z" fill="#111"/>' +
          '<path d="M40 50c4-6 12-6 16 0" stroke="#fff" stroke-width="4" fill="none" stroke-linecap="round"/>';
        break;
      default:
        sym = '<circle cx="48" cy="48" r="16" fill="#111"/>';
    }
    return (
      '<svg width="' + s + '" height="' + s + '" viewBox="0 0 96 96" xmlns="http://www.w3.org/2000/svg">' +
      diamond + sym + "</svg>"
    );
  }

  /* 10 条常用化学品（标准 CAS 号） */
  const CHEMICALS = [
    { name: "乙醇（无水）", cas: "64-17-5", spec: "AR 500mL", ghs: "flame" },
    { name: "丙酮", cas: "67-64-1", spec: "AR 500mL", ghs: "flame" },
    { name: "甲醇", cas: "67-56-1", spec: "AR 500mL", ghs: "flame" },
    { name: "乙酸乙酯", cas: "141-78-6", spec: "AR 500mL", ghs: "flame" },
    { name: "盐酸", cas: "7647-01-0", spec: "37% 500mL", ghs: "corrosion" },
    { name: "氢氧化钠", cas: "1310-73-2", spec: "AR 500g", ghs: "corrosion" },
    { name: "氯化钠", cas: "7647-14-5", spec: "AR 500g", ghs: null },
    { name: "五水硫酸铜", cas: "7758-99-8", spec: "AR 500g", ghs: "environment" },
    { name: "高锰酸钾", cas: "7722-64-7", spec: "AR 500g", ghs: "oxidizer" },
    { name: "过氧化氢", cas: "7722-84-1", spec: "30% 500mL", ghs: "oxidizer" },
  ];

  /* 乙醇 MSDS（镜头 1 结果卡 + 镜头 3 详情共用） */
  const ETHANOL = {
    name: "乙醇（无水乙醇）",
    en: "Ethanol · Ethyl alcohol",
    cas: "64-17-5",
    formula: "C₂H₆O",
    molwt: "46.07",
    un: "UN1170",
    hazardClass: "第3类 易燃液体",
    signal: "警告",
    hCode: "H225 高度易燃液体和蒸气",
    sections: [
      {
        t: "化学品标识",
        rows: [
          ["中文名", "乙醇（无水乙醇）"],
          ["CAS 号", "64-17-5"],
          ["分子式", "C₂H₆O"],
          ["分子量", "46.07"],
        ],
      },
      {
        t: "危险性概述",
        hazard: true,
        rows: [
          ["危险性类别", "第3类 易燃液体"],
          ["信号词", "警告"],
          ["危险说明", "H225 高度易燃液体和蒸气"],
        ],
      },
      {
        t: "急救措施",
        rows: [
          ["吸入", "移至空气新鲜处，保持呼吸通畅"],
          ["皮肤接触", "脱去污染衣物，用清水冲洗"],
          ["眼睛接触", "立即用大量清水冲洗至少15分钟"],
          ["食入", "漱口，勿催吐，及时就医"],
        ],
      },
      {
        t: "消防措施",
        rows: [
          ["灭火剂", "抗溶性泡沫、二氧化碳、干粉、砂土"],
          ["危险特性", "蒸气与空气可形成爆炸性混合物"],
        ],
      },
    ],
  };

  window.DATA = {
    BRAND: BRAND,
    logoSVG: logoSVG,
    ghsSVG: ghsSVG,
    CHEMICALS: CHEMICALS,
    ETHANOL: ETHANOL,
  };
})();
