
const fs = require('fs');
const path = require('path');
const base = "D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\wechatapps\\RuoYi-Msds-App\\";

const authPath = path.join(base, 'static/scss/auth.scss');
let c = fs.readFileSync(authPath, 'utf8');

// 1) 调色板：深墨工业风 → 纸白档案风（保留 GHS 象形图语义：白底朱红边黑图形）
const pal = [
  ['$ink-950: #070A0E;', '$ink-950: #FBF9F4;'],
  ['$ink-900: #0B0F15;', '$ink-900: #F5F2EA;'],
  ['$ink-850: #0F141C;', '$ink-850: #FFFDF8;'],
  ['$ink-800: #141A23;', '$ink-800: #FFFDF8;'],
  ['$ink-750: #191F29;', '$ink-750: #F2EEE4;'],
  ['$ink-700: #1E2530;', '$ink-700: #EFEBE1;'],
  ['$ink-650: #263040;', '$ink-650: #E4DFD2;'],
  ['$line:     rgba(255, 255, 255, 0.08);', '$line:     rgba(28, 27, 24, 0.10);'],
  ['$line-mid: rgba(255, 255, 255, 0.14);', '$line-mid: rgba(28, 27, 24, 0.16);'],
  ['$line-hi:  rgba(255, 255, 255, 0.26);', '$line-hi:  rgba(28, 27, 24, 0.30);'],
  ['$amber:    #FFB020;', '$amber:    #B23A32;'],
  ['$amber-hi: #FFC44D;', '$amber-hi: #C4483F;'],
  ['$amber-08: rgba(255, 176, 32, 0.08);', '$amber-08: rgba(178, 58, 50, 0.08);'],
  ['$amber-12: rgba(255, 176, 32, 0.12);', '$amber-12: rgba(178, 58, 50, 0.12);'],
  ['$amber-20: rgba(255, 176, 32, 0.20);', '$amber-20: rgba(178, 58, 50, 0.20);'],
  ['$amber-55: rgba(255, 176, 32, 0.55);', '$amber-55: rgba(178, 58, 50, 0.55);'],
  ['$red:      #E5484D;', '$red:      #B23A32;'],
  ['$red-18:   rgba(229, 72, 77, 0.18);', '$red-18:   rgba(178, 58, 50, 0.18);'],
  ['$green:    #3FB950;', '$green:    #4A7C59;'],
  ['$orange:   #FF9500;', '$orange:   #A8752B;'],
  ['$text:     #EEF2F7;', '$text:     #1C1B18;'],
  ['$text-2:   #98A3B2;', '$text-2:   #4A463D;'],
  ['$text-3:   #5F6B7A;', '$text-3:   #8C8677;'],
  ['$text-dim: #414C5B;', '$text-dim: #B3AC9C;']
];
for (const [a,b] of pal) c = c.split(a).join(b);

// 2) 白色叠加层 → 墨色叠加层
c = c.replace(/rgba\(255, 255, 255, /g, 'rgba(28, 27, 24, ');
c = c.replace(/rgba\(255,176,32,/g, 'rgba(178,58,50,');
c = c.replace(/rgba\(229, 72, 77,/g, 'rgba(178, 58, 50,');

// 3) 主按钮去掉渐变，改朱红实心（编辑排版风）
c = c.replace(/linear-gradient\(135deg, \$amber 0%, \$orange 100%\)/g, '$amber');
c = c.replace(/linear-gradient\(135deg, #FFB020 0%, #FF9500 100%\)/g, '$amber');

// 4) 标题字体改为宋体体系
c = c.replace(/\$sans: -apple-system, BlinkMacSystemFont, "PingFang SC", "HarmonyOS Sans SC",\s*\n\s*"Source Han Sans CN", "Noto Sans CJK SC", "Microsoft YaHei", sans-serif;/,
  '$sans: -apple-system, BlinkMacSystemFont, "PingFang SC", "HarmonyOS Sans SC",\n       "Source Han Sans CN", "Noto Sans CJK SC", "Microsoft YaHei", sans-serif;\n$serif: "Songti SC", "STSong", "Noto Serif CJK SC", "Source Han Serif SC", "SimSun", serif;');

fs.writeFileSync(authPath, c, 'utf8');

// 5) 登录/注册页的 page 级背景
for (const f of ['pages/login.vue','pages/register.vue']) {
  const p = path.join(base, f);
  let s = fs.readFileSync(p, 'utf8');
  s = s.replace(/background-color: #0B0F15;\s*\n\s*background-image: linear-gradient\(180deg, #0B0F15 0%, #111823 48%, #0B0F15 100%\);/,
    'background-color: #F5F2EA;\n    background-image: linear-gradient(180deg, #FBF9F4 0%, #F5F2EA 46%, #EFEBE1 100%);');
  fs.writeFileSync(p, s, 'utf8');
}
console.log('done');
