
const fs = require('fs');
const path = require('path');
const { execSync } = require('child_process');
const GEN = __dirname;
const EDGE = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const OUT = 'D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\wechatapps\\RuoYi-Msds-App\\static\\images\\tabbar\\';

const BLUE = '#1B4F8C';   // 学术蓝 · 选中
const GREY = '#8C8677';   // 弱文字 · 未选中

const HOME = (w, h, c) => `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 128 128">
<g fill="none" stroke="${c}" stroke-width="9.5" stroke-linecap="round" stroke-linejoin="round">
  <path d="M18 55 L64 19 L110 55"/>
  <path d="M31 50 V103 Q31 116 44 116 H84 Q97 116 97 103 V50"/>
  <path d="M56 116 V99 A8 8 0 0 1 72 99 V116"/>
</g></svg>`;

const WORK = (w, h, c) => `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 200 200">
<g fill="none" stroke="${c}" stroke-width="13" stroke-linecap="round" stroke-linejoin="round">
  <path d="M22 40 Q22 22 40 22 H72 Q90 22 90 40 V74 L74 90 H40 Q22 90 22 72 Z"/>
  <path d="M22 128 Q22 110 40 110 H72 L90 126 V160 Q90 178 72 178 H40 Q22 178 22 160 Z"/>
  <rect x="110" y="22" width="68" height="68" rx="16"/>
  <rect x="110" y="110" width="68" height="68" rx="16"/>
</g></svg>`;

const MINE = (w, h, c) => `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 128 128">
<g fill="none" stroke="${c}" stroke-width="10" stroke-linecap="round" stroke-linejoin="round">
  <ellipse cx="64" cy="45" rx="20" ry="29"/>
  <path d="M25 122 C25 100 41 84 64 84 C87 84 103 100 103 122"/>
</g></svg>`;

const jobs = [
  ['home.html',  HOME, 128, 'home'],
  ['work.html',  WORK, 200, 'work'],
  ['mine.html',  MINE, 128, 'mine'],
];

for (const [file, fn, size, base] of jobs) {
  for (const [suffix, color] of [['', BLUE], ['_', BLUE]]) {
    // selected 用学术蓝，未选中用弱灰
  }
  const html = `<!DOCTYPE html><html><head><meta charset="utf-8"><style>
html,body{margin:0;padding:0;width:${size}px;height:${size}px;background:transparent;overflow:hidden}
svg{display:block}
</style></head><body>${fn(size,size,BLUE)}</body></html>`;
  fs.writeFileSync(path.join(GEN, file), html);
  execSync(`"${EDGE}" --headless=new --disable-gpu --hide-scrollbars --default-background-color=00000000 --force-device-scale-factor=1 --window-size=${size},${size} --screenshot="${GEN}\\tmp-${base}.png" "file:///${GEN.replace(/\\/g,'/')}/${file}"`, { stdio: 'ignore' });
  fs.copyFileSync(path.join(GEN, 'tmp-' + base + '.png'), OUT + base + '_.png');

  const html2 = html.replace(BLUE, GREY);
  fs.writeFileSync(path.join(GEN, file), html2);
  execSync(`"${EDGE}" --headless=new --disable-gpu --hide-scrollbars --default-background-color=00000000 --force-device-scale-factor=1 --window-size=${size},${size} --screenshot="${GEN}\\tmp-${base}.png" "file:///${GEN.replace(/\\/g,'/')}/${file}"`, { stdio: 'ignore' });
  fs.copyFileSync(path.join(GEN, 'tmp-' + base + '.png'), OUT + base + '.png');
}
console.log('tabbar icons regenerated');
