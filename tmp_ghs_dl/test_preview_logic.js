// 校验小程序标签预览页的脚本逻辑：真实接口数据回放
const fs = require('fs');
const path = require('path');

const VUE = path.join("D:/XUYIFEI/XUPROJECTS/msdsfullstack", 'wechatapps/RuoYi-Msds-App/pages/label/preview.vue');
const src = fs.readFileSync(VUE, 'utf8');

const m = src.match(/<script>([\s\S]*?)<\/script>/);
if (!m) { console.error('NO SCRIPT BLOCK'); process.exit(1); }
let code = m[1];

// 去掉 import 语句，改为桩注入
code = code.replace(/import\s+\{[^}]*\}\s+from\s+'[^']*';?/g, '');
code = code.replace(/import\s+[A-Za-z_$][\w$]*\s+from\s+'[^']*';?/g, '');

const stub = `
const config = { baseUrl: 'http://localhost:18081' };
const __calls = [];
function getLabelPublicPreview(id, tid) {
  __calls.push(['preview', id, tid]);
  return global.__fetch('/system/msds/label/public/preview/' + id + (tid ? '?templateId=' + tid : ''));
}
function searchPublicMsds(q) {
  __calls.push(['search', JSON.stringify(q)]);
  return global.__fetch('/system/msds/public/list?' + Object.keys(q).map(k => k + '=' + encodeURIComponent(q[k])).join('&'));
}
const uni = {
  getSystemInfoSync: () => ({ statusBarHeight: 44 }),
  showToast: (o) => { __calls.push(['toast', o.title]); },
  navigateTo: (o) => { __calls.push(['navigateTo', o.url]); },
  navigateBack: () => { __calls.push(['navigateBack']); },
  switchTab: (o) => { __calls.push(['switchTab', o.url]); }
};
function getCurrentPages() { return [{ route: 'pages/label/preview' }]; }
`;

const factory = new Function(stub + '\nlet __default;\n' + code.replace('export default', '__default =') + '\nreturn __default;');
const def = factory();

console.log('SIGNAL_TEXT =', JSON.stringify(def.__signal || null));
console.log('computed:', Object.keys(def.computed).join(','));
console.log('methods:', Object.keys(def.methods).join(','));

global.__def = def;
global.__calls = null;
