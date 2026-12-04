const fs = require('fs');
const http = require('http');
const path = require('path');
function fetchJson(p) {
  return new Promise((resolve, reject) => {
    http.get({ host: 'localhost', port: 18081, path: p }, (res) => {
      let d = '';
      res.on('data', c => d += c);
      res.on('end', () => { try { resolve(JSON.parse(d)); } catch (e) { reject(e); } });
    }).on('error', reject);
  });
}
global.__fetch = fetchJson;
const VUE = path.join("D:/XUYIFEI/XUPROJECTS/msdsfullstack", 'wechatapps/RuoYi-Msds-App/pages/label/preview.vue');
let code = fs.readFileSync(VUE, 'utf8').match(/<script>([\s\S]*?)<\/script>/)[1];
code = code.replace(/import\s+\{[^}]*\}\s+from\s+'[^']*';?/g, '');
code = code.replace(/import\s+[A-Za-z_$][\w$]*\s+from\s+'[^']*';?/g, '');
const stub = [
  "const config = { baseUrl: 'http://localhost:18081' };",
  "function getLabelPublicPreview(id, tid) { console.log('  [stub] preview called', id); return global.__fetch('/system/msds/label/public/preview/' + id); }",
  "function searchPublicMsds(q) { return global.__fetch('/system/msds/public/list'); }",
  "const uni = { getSystemInfoSync: () => ({ statusBarHeight: 44 }), showToast: (o) => console.log('  [toast]', o.title) };",
  "function getCurrentPages() { return [{}]; }"
].join('\n');
const def = new Function(stub + '\nlet __default;\n' + code.replace('export default', '__default =') + '\nreturn __default;')();
const vm = {};
Object.assign(vm, def.data.call(vm));
for (const k in def.computed) Object.defineProperty(vm, k, { get: () => def.computed[k].call(vm), configurable: true });
for (const k in def.methods) vm[k] = def.methods[k].bind(vm);
(async () => {
  console.log('before: chemicalId=', JSON.stringify(vm.chemicalId), 'loading=', vm.loading);
  await vm.loadLabel(3057);
  console.log('after : label=', vm.label === null ? 'NULL' : 'OK', 'loading=', vm.loading);
  console.log('label keys:', vm.label ? Object.keys(vm.label).slice(0,6).join(',') : '-');
})().catch(e => { console.error('FAIL', e); process.exit(1); });