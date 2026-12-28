#!/usr/bin/env node
/*
 * Renders every branding image from the HTML sources in ./src.
 *
 *   node render.js           render everything
 *   node render.js header     render only outputs whose path contains "header"
 *
 * Needs Playwright with Chromium: npm install && npx playwright install chromium
 */
const path = require('path');
const fs = require('fs');
const { chromium } = require('playwright');

const ROOT = __dirname;
const REPO = path.resolve(ROOT, '..');

const headers = [
  ['about', 'About', 'wand'],
  ['how-it-works', 'How it works', 'star'],
  ['recipe', 'Recipe', 'table'],
  ['versions', 'Versions', 'shield'],
  ['installation', 'Installation', 'arrow'],
  ['configuration', 'Configuration', 'gear'],
  ['compatibility', 'Compatibility', 'puzzle'],
  ['faq', 'FAQ', 'question'],
  ['building', 'Building from source', 'hammer'],
  ['support', 'Support', 'bubble'],
];

const badges = [
  ['curseforge', 'platform', { platform: 'curseforge' }],
  ['modrinth', 'platform', { platform: 'modrinth' }],
  ['github', 'platform', { platform: 'github' }],
  ['fabric', 'loader', { loader: 'fabric' }],
  ['forge', 'loader', { loader: 'forge' }],
  ['neoforge', 'loader', { loader: 'neoforge' }],
  ['requires-balm', 'requires', { name: 'Balm' }],
  ['requires-fabric-api', 'requires', { name: 'Fabric API' }],
  ['lts-versions', 'lts', { versions: '1.20.1 · 1.21.1 · 26.x' }],
  ['license', 'license', { name: 'MIT' }],
];

const jobs = [
  { page: 'icon.html', query: { scale: 16 }, out: 'icon.png' },
  { page: 'icon.html', query: { scale: 8 }, out: '../common/src/main/resources/wandofvariance.png' },
  { page: 'logo.html', out: 'logo.png' },
  { page: 'banner.html', out: 'banner.png' },
  { page: 'how-it-works.html', out: 'how-it-works.png' },
  { page: 'recipe.html', out: 'recipe.png' },
  { page: 'footer.html', out: 'footer.png' },
  ...headers.map(([file, title, icon]) => ({ page: 'header.html', query: { title, icon }, out: `headers/${file}.png` })),
  ...badges.map(([file, kind, q]) => ({ page: 'badge.html', query: { kind, ...q }, out: `badges/${file}.png` })),
];

(async () => {
  const filter = process.argv[2];
  const todo = jobs.filter((j) => !filter || j.out.includes(filter));
  // File access lets the pages read the mod's own textures from common/.
  const browser = await chromium.launch({ args: ['--allow-file-access-from-files'] });
  const page = await browser.newPage({ viewport: { width: 2000, height: 1200 }, deviceScaleFactor: 1 });
  let failed = false;
  page.on('pageerror', (e) => { failed = true; console.error('page error:', e.message); });
  page.on('console', (m) => { if (m.type() === 'error') { failed = true; console.error('console:', m.text()); } });
  for (const job of todo) {
    const url = new URL('file://' + path.join(ROOT, 'src', job.page));
    for (const [k, v] of Object.entries(job.query || {})) url.searchParams.set(k, v);
    await page.goto(url.href);
    await page.waitForSelector('body[data-ready="1"]', { timeout: 15000 });
    const out = path.resolve(ROOT, job.out);
    fs.mkdirSync(path.dirname(out), { recursive: true });
    await page.locator('#art').screenshot({ path: out, omitBackground: true });
    console.log('rendered', path.relative(REPO, out));
  }
  await browser.close();
  if (failed) process.exit(1);
})().catch((e) => {
  console.error(e);
  process.exit(1);
});
