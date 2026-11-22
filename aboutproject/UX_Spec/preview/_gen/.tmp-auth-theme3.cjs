
const fs = require('fs');
const path = require('path');
const base = "D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\wechatapps\\RuoYi-Msds-App\\";
for (const f of ['pages/login.vue','pages/register.vue']) {
  const p = path.join(base, f);
  let c = fs.readFileSync(p, 'utf8');
  c = c.replace(/#10151C/g, '#FFFDF8');
  c = c.replace(/#FFB020/g, '#B23A32');
  c = c.replace(/#7E8A9A/g, '#8C8677');
  c = c.replace(/#5F6B7A/g, '#8C8677');
  fs.writeFileSync(p, c, 'utf8');
}
console.log('colors patched');
