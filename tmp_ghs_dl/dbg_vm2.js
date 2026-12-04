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
  "function getLabelPublicPreview(id, tid) { return global.__fetch('/system/msds/label/public/preview/' + id).then(r => { console.log('  [stub] resolved, typeof r', typeof r, 'keys', Object.keys(r)); return r; }); }",
  "function searchPublicMsds(q) { return global.__fetch('/system/msds/public/list'); }",
  "const uni = { getSystemInfoSync: () => ({ statusBarHeight: 44 }), showToast: (o) => console.log('  [toast]', o.title) };",
  "function getCurrentPages() { return [{}]; }"
].join('\n');
const def = new Function(stub + '\nlet __default;\n' + code.replace('export default', '__default =') + '\nreturn __default;')();
const vm = {};
Object.assign(vm, def.data.call(vm));
for (const k in def.computed) Object.defineProperty(vm, k, { get: () => def.computed[k].call(vm), configurable: true });
for (const k in def.methods) vm[k] = def.methods[k].bind(vm);

// 打印 loadLabel 源码，确认 .finally / return 结构
console.log('--- loadLabel source ---');
console.log(def.methods.loadLabel.toString());