
const fs = require('fs');
const path = require('path');
const base = "D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\wechatapps\\RuoYi-Msds-App\\";
const p = path.join(base, 'static/scss/auth.scss');
let c = fs.readFileSync(p, 'utf8');
const reps = [
  [/rgba\(255, 176, 32,/g, 'rgba(178, 58, 50,'],
  [/\$amber 21%,\s*#0E131A 21%, #0E131A 42%/g, '$amber 21%,\n    #1C1B18 21%, #1C1B18 42%'],
  [/#0E131A 21%, #0E131A 42%/g, '#1C1B18 21%, #1C1B18 42%'],
  [/#F2F5F8/g, '#FFFDF8'],
  [/#F4F6F9/g, '#F7F4EC'],
  [/#10151C/g, '#FFFDF8'],
  [/text-shadow: 0 6rpx 34rpx rgba\(0, 0, 0, 0.55\);/g, 'text-shadow: none;'],
  [/box-shadow: 0 6rpx 18rpx rgba\(0, 0, 0, 0.4\);/g, 'box-shadow: 0 6rpx 18rpx rgba(28, 27, 24, 0.10);'],
  [/box-shadow: 0 10rpx 24rpx rgba\(0, 0, 0, 0.5\);/g, 'box-shadow: 0 10rpx 24rpx rgba(28, 27, 24, 0.14);']
];
for (const [re, to] of reps) c = c.replace(re, to);
// 标题改宋体（档案气质）
c = c.replace(/(\.brand-name\s*\{[^}]*?)font-size: 60rpx;/s, '$1font-family: $serif;\n  font-size: 58rpx;');
fs.writeFileSync(p, c, 'utf8');
console.log('patched');
