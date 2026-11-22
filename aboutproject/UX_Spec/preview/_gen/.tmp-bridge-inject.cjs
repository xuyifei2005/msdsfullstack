
const fs = require('fs');
const path = require('path');
const base = "D:\\XUYIFEI\\XUPROJECTS\\msdsfullstack\\wechatapps\\RuoYi-Msds-App\\";
const pages = ["pages/search/index.vue","pages/search/results.vue","pages/detail/index.vue","pages/document/detail.vue","pages/favorites/index.vue","pages/mine/history/index.vue","pages/mine/setting/index.vue","pages/mine/info/index.vue","pages/mine/info/edit.vue","pages/mine/pwd/index.vue","pages/mine/feedback/index.vue","pages/mine/about/index.vue","pages/mine/about/detail.vue","pages/mine/help/index.vue","pages/mine/help/detail.vue","pages/mine/avatar/index.vue","pages/common/notice/detail.vue","pages/scan/index.vue","pages/common/webview/index.vue","pages/common/textview/index.vue"];
const out = [];
for (const p of pages) {
  const f = path.join(base, p);
  if (!fs.existsSync(f)) { out.push(p + ' :: MISSING'); continue; }
  let c = fs.readFileSync(f, 'utf8');
  if (c.includes('scss/bridge.scss')) { out.push(p + ' :: ALREADY'); continue; }
  let done = false;
  for (const tag of ['<style lang="scss" scoped>', '<style lang="scss" scoped lang="postcss">', '<style lang="scss">']) {
    if (c.includes(tag)) {
      c = c.replace(tag, tag + '\n@import "@/static/scss/bridge.scss";');
      done = true; break;
    }
  }
  if (!done) { out.push(p + ' :: NO_STYLE_TAG'); continue; }
  fs.writeFileSync(f, c, 'utf8');
  out.push(p + ' :: OK');
}
console.log(out.join('\n'));
