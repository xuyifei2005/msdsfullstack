const fs = require('fs');
const http = require('http');
function fetchJson(p) {
  return new Promise((resolve, reject) => {
    http.get({ host: 'localhost', port: 18081, path: p }, (res) => {
      let d = '';
      res.on('data', c => d += c);
      res.on('end', () => { try { resolve(JSON.parse(d)); } catch (e) { reject(new Error('parse: ' + d.slice(0,200))); } });
    }).on('error', reject);
  });
}
(async () => {
  const raw = await fetchJson('/system/msds/label/public/preview/3057');
  console.log('status keys:', Object.keys(raw));
  console.log('code:', raw.code, 'msg:', raw.msg);
  console.log('data type:', typeof raw.data, 'isNull:', raw.data === null);
  if (raw.data) console.log('data keys:', Object.keys(raw.data).slice(0, 8).join(','));
  else console.log('FULL BODY:', JSON.stringify(raw).slice(0, 400));
})().catch(e => { console.error('FAIL', e.message); process.exit(1); });