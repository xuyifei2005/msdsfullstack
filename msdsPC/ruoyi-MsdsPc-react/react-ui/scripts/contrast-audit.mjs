#!/usr/bin/env node
/**
 * 无头浏览器版「文本对比度巡检」（防回归工具）
 *
 * 背景：本项目多次出现「模块内容看得见但看不清」——深色主题残留样式压到明亮风格页面上，
 *      造成白底白字 / 深底深字（典型：MSDS 详情页 `.actionCard` 的白字白框）。
 *      这类问题只能靠肉眼发现，改完样式也无法确认是否复发。
 *      本脚本把巡检变成一条可重复执行的命令：改完样式跑一遍，不合格即退出码非 0。
 *
 * 用法：
 *   node scripts/contrast-audit.mjs --base http://localhost:8000 --token <access_token>
 *   node scripts/contrast-audit.mjs --base http://localhost:8000 --token <token> \
 *        --routes /msds/detail/5431,/msds/main --shot .contrast-report
 *
 * 参数：
 *   --base    前端地址，默认 http://localhost:8000
 *   --token   登录后的 access_token（localStorage 键名 access_token）
 *   --routes  逗号分隔的路由列表，覆盖默认清单
 *   --shot    截图输出目录（可选）
 *   --wait    每页渲染等待毫秒，默认 3500
 *
 * 退出码：0 = 全部通过；1 = 存在低对比度文本；2 = 运行错误
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { createRequire } from 'node:module';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const require = createRequire(import.meta.url);

/* ------------------------------------------------------------------ 参数 */
function parseArgs(argv) {
  const args = { base: 'http://localhost:8000', token: '', routes: '', shot: '', wait: 3500, debug: '' };
  for (let i = 2; i < argv.length; i++) {
    const k = argv[i];
    const v = argv[i + 1];
    if (k === '--base') { args.base = v; i++; }
    else if (k === '--token') { args.token = v; i++; }
    else if (k === '--routes') { args.routes = v; i++; }
    else if (k === '--shot') { args.shot = v; i++; }
    else if (k === '--wait') { args.wait = Number(v) || args.wait; i++; }
    else if (k === '--debug') { args.debug = v; i++; }
  }
  return args;
}

const DEFAULT_ROUTES = [
  '/user/login',              // 登录页（深色底，单独一套配色）
  '/msds/detail/5431',        // MSDS 详情页（本次问题现场）
  '/msds/main',               // MSDS 列表
  '/msds/search',             // MSDS 检索
  '/msds/analytics',          // MSDS 数据分析
  '/msds/favorite',           // 我的收藏
  '/msds/suggestion',         // 搜索词条
  '/msds/preview',            // MSDS 预览
  '/msds/ai-import',          // AI 导入
  '/dashboard',               // 工作台
  '/label/workbench',         // 危化品标签工作台
  '/label/template',          // 标签模板
  '/label/element',           // 标签要素
  '/label/pdf',               // 标签 PDF
  '/label/log',               // 标签日志
  '/compatibility/workbench', // 相容性工作台
  '/compatibility/history',   // 相容性历史
  '/compatibility/rule',      // 相容性规则
  '/member/subscription',     // 会员订阅
  '/member/plan',             // 套餐
  '/member/payment',          // 支付订单
  '/system/menu',             // 菜单管理
  '/system/user',             // 用户管理
  '/system/role',             // 角色管理
  '/system/dict',             // 字典管理
  '/monitor/online',          // 在线用户
  '/workflow/board',          // 工作流看板
  '/tool/gen',                // 代码生成
];

/* ------------------------------------------------- 定位 playwright-core */
function loadPlaywright() {
  const candidates = [
    'playwright-core',
    'playwright',
    'D:/DevTools/npm-global/node_modules/@playwright/cli/node_modules/playwright-core',
    'C:/Users/xuyif/AppData/Roaming/npm/node_modules/playwright-core',
  ];
  for (const c of candidates) {
    try {
      return require(c);
    } catch (e) {
      /* 继续尝试下一个 */
    }
  }
  throw new Error(
    '找不到 playwright-core。请先安装：npm i -D playwright-core（已有全局包可用 PLAYWRIGHT_CORE_PATH 指定）。',
  );
}

/* -------------------------------------------------------------- 主流程 */
async function main() {
  const args = parseArgs(process.argv);
  if (!args.token) {
    console.error('缺少 --token。先登录一次拿到 access_token（响应体顶层 token 字段）。');
    process.exit(2);
  }
  const routes = args.routes
    ? args.routes.split(',').map((s) => s.trim()).filter(Boolean)
    : DEFAULT_ROUTES;

  const { chromium } = loadPlaywright();
  const checkScript = fs.readFileSync(path.join(__dirname, 'check-contrast.js'), 'utf8');

  let browser;
  try {
    browser = await chromium.launch({ channel: 'chrome', headless: true });
  } catch (e) {
    console.warn('[提示] 未找到系统 Chrome，改用 Playwright 自带 Chromium：' + e.message);
    browser = await chromium.launch({ headless: true });
  }

  const results = [];
  let totalIssues = 0;

  for (const route of routes) {
    const context = await browser.newContext({ viewport: { width: 1600, height: 1000 } });
    // 页面脚本执行前写入登录态，避免被守卫踢到登录页
    await context.addInitScript(
      ({ token }) => {
        localStorage.setItem('access_token', token);
        localStorage.setItem('refresh_token', token);
        localStorage.setItem('expireTime', String(Date.now() + 6 * 60 * 60 * 1000));
      },
      { token: args.token },
    );
    const page = await context.newPage();
    let issues = [];
    let note = '';
    try {
      await page.goto(args.base + route, { waitUntil: 'domcontentloaded', timeout: 30000 });
      await page.waitForTimeout(args.wait);
      if (/\/user\/login/.test(page.url())) {
        note = '被重定向到登录页（token 失效或该页需登录）';
      }
      await page.addScriptTag({ content: checkScript });
      issues = await page.evaluate(() => window.__checkContrast());
      if (args.debug) {
        const info = await page.evaluate((needle) => {
          const out = [];
          const all = Array.from(document.querySelectorAll('body *'));
          for (const el of all) {
            const own = Array.from(el.childNodes)
              .filter((n) => n.nodeType === 3)
              .map((n) => n.nodeValue)
              .join('')
              .trim();
            if (!own || !own.includes(needle)) continue;
            const cs = getComputedStyle(el);
            const matched = [];
            for (const ss of Array.from(document.styleSheets)) {
              let rules;
              try { rules = Array.from(ss.cssRules || []); } catch (e) { continue; }
              for (const rule of rules) {
                if (!rule.selectorText || !rule.style) continue;
                let hit = false;
                try { hit = el.matches(rule.selectorText); } catch (e) { hit = false; }
                if (!hit) continue;
                const bg = rule.style.background || rule.style.backgroundColor || rule.style.backgroundImage;
                const fg = rule.style.color;
                if (bg || fg) matched.push(rule.selectorText + ' => bg:' + (bg || '-') + ' color:' + (fg || '-'));
              }
            }
            out.push({
              tag: el.tagName.toLowerCase(),
              cls: el.className,
              own: own.slice(0, 30),
              computedBg: cs.backgroundColor,
              computedBgImage: cs.backgroundImage,
              computedColor: cs.color,
              matched: matched.slice(0, 12),
            });
            if (out.length >= 3) break;
          }
          return out;
        }, args.debug);
        console.log('  [debug] ' + args.debug + ' => ' + JSON.stringify(info, null, 2));
      }
      if (args.shot) {
        const dir = path.resolve(process.cwd(), args.shot);
        fs.mkdirSync(dir, { recursive: true });
        const name = (route.replace(/[^a-z0-9]+/gi, '_').replace(/^_+|_+$/g, '') || 'root');
        await page.screenshot({ path: path.join(dir, `${name}.png`), fullPage: false });
      }
    } catch (e) {
      note = '运行失败：' + e.message;
    }
    await context.close();

    totalIssues += issues.length;
    results.push({ route, note, issues });
    const tag = issues.length ? '✗' : '✓';
    console.log(`${tag} ${route}  ${issues.length} 处低对比度${note ? '  | ' + note : ''}`);
    for (const it of issues) {
      console.log(`    - [${it.ratio}/${it.limit}] "${it.text}"  前景 ${it.color} / 背景 ${it.bg}`);
      console.log(`      ${it.selector}`);
    }
  }

  await browser.close();

  console.log('\n==================== 巡检汇总 ====================');
  console.log(`页面数：${routes.length}    低对比度文本：${totalIssues}`);
  if (totalIssues) {
    console.log('结论：不合格。请修正上述元素的文字/背景色后重跑本脚本。');
    process.exit(1);
  }
  console.log('结论：全部通过。');
  process.exit(0);
}

main().catch((e) => {
  console.error('[对比度巡检] 运行异常：', e);
  process.exit(2);
});