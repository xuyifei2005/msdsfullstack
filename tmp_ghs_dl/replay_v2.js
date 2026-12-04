// 真实接口数据回放（自包含）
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
  "function getLabelPublicPreview(id, tid) { return global.__fetch('/system/msds/label/public/preview/' + id); }",
  "function searchPublicMsds(q) { return global.__fetch('/system/msds/public/list?' + Object.keys(q).map(k => k + '=' + encodeURIComponent(q[k])).join('&')); }",
  "const uni = { getSystemInfoSync: () => ({ statusBarHeight: 44 }), showToast: (o) => console.log('  [toast]', o.title) };",
  "function getCurrentPages() { return [{}]; }"
].join('\n');
const def = new Function(stub + '\nlet __default;\n' + code.replace('export default', '__default =') + '\nreturn __default;')();
const vm = {};
Object.assign(vm, def.data.call(vm));
for (const k in def.computed) Object.defineProperty(vm, k, { get: () => def.computed[k].call(vm), configurable: true });
for (const k in def.methods) vm[k] = def.methods[k].bind(vm);

function waitFor(fn, ms) {
  ms = ms || 8000;
  return new Promise((res, rej) => {
    const t0 = Date.now();
    const iv = setInterval(() => {
      if (fn()) { clearInterval(iv); res(true); }
      else if (Date.now() - t0 > ms) { clearInterval(iv); rej(new Error('timeout')); }
    }, 50);
  });
}

(async () => {
  for (const id of [3057, 4777]) {
    vm.loadLabel(id);
    await waitFor(() => vm.label !== null && vm.loading === false);
    console.log('=== msdsId ' + id + ' ===');
    console.log('  name       :', vm.label.productName);
    console.log('  signal     :', vm.signalText, '| class', vm.signalClass);
    console.log('  pictograms :', JSON.stringify(vm.pictograms));
    console.log('  hazard     :', vm.hazardText);
    console.log('  precaution :', vm.precautionText.slice(0, 70) + '...');
    console.log('  fire       :', vm.fireText);
    console.log('  number     :', vm.numberText);
    console.log('  supplier   :', JSON.stringify(vm.supplier));
    console.log('  compliance : pass=' + vm.compliance.pass + ' missing=' + vm.compliance.missing.length + ' warn=' + vm.compliance.warnings.length);
    console.log('  src/conf   :', vm.sourceText, '|', vm.confidenceText, '|', vm.sizeText);
    console.log('  qrUrl      :', vm.qrUrl);
    console.log('  missing[]  :', JSON.stringify(vm.compliance.missing.map(x => [x.element, x.clause, x.blocking])));
  }
  const dir = path.join("D:/XUYIFEI/XUPROJECTS/msdsfullstack", 'wechatapps/RuoYi-Msds-App/static/images/ghs');
  const codes = new Set();
  for (const id of [3057, 4777, 3021]) { vm.loadLabel(id); await waitFor(() => vm.label !== null && vm.loading === false); vm.pictograms.forEach(p => codes.add(p.code)); }
  let allExist = true;
  for (const c of codes) {
    const f = path.join(dir, c + '.png');
    const ok = fs.existsSync(f);
    if (!ok) allExist = false;
    console.log('  asset', c, ok ? 'EXISTS ' + fs.statSync(f).size + 'B' : 'MISSING');
  }
  console.log(allExist ? 'ASSETS_OK' : 'ASSETS_MISSING');
  console.log('REPLAY_DONE');
})().catch(e => { console.error('FAIL', e.message); process.exit(1); });