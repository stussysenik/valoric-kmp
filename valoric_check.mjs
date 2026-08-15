import { chromium } from 'playwright';

const browser = await chromium.launch({
  executablePath: '/tmp/pw/chromium-1234/chrome-mac-arm64/Google Chrome for Testing.app/Contents/MacOS/Google Chrome for Testing',
  args: ['--no-sandbox'],
});
const page = await browser.newPage();

const errors = [];
const logs = [];
page.on('console', (m) => logs.push(`[${m.type()}] ${m.text()}`));
page.on('pageerror', (e) => errors.push(`PAGEERROR: ${e.message}\n${e.stack || ''}`));
page.on('requestfailed', (r) => errors.push(`REQFAIL: ${r.url()} ${r.failure()?.errorText || ''}`));
page.on('response', (r) => { if (r.status() >= 400) errors.push(`HTTP ${r.status()}: ${r.url()}`); });

await page.addInitScript(() => {
  window.__errs = [];
  window.onerror = (msg, src, line, col, err) => {
    window.__errs.push(`ONERROR: ${msg} @ ${src}:${line}:${col}\n${err?.stack || ''}`);
  };
  window.addEventListener('unhandledrejection', (e) => {
    window.__errs.push(`REJECTION: ${e.reason?.stack || e.reason}`);
  });
});

await page.goto('http://localhost:8082/', { waitUntil: 'networkidle' });
await page.waitForTimeout(3000);

const winErrs = await page.evaluate(() => window.__errs || []);
const canvasInfo = await page.evaluate(() => {
  const c = document.getElementById('ComposeTarget');
  if (!c) return { found: false };
  return {
    found: true,
    tag: c.tagName,
    children: c.children.length,
    html: c.outerHTML.slice(0, 1200),
    bodyText: (document.body.innerText || '').slice(0, 400),
  };
});

console.log('=== PAGE ERRORS (pageerror) ===');
console.log(errors.join('\n') || '(none)');
console.log('=== WINDOW ERRORS (onerror/rejection) ===');
console.log(winErrs.join('\n') || '(none)');
console.log('=== CONSOLE LOGS ===');
console.log(logs.slice(0, 40).join('\n') || '(none)');
console.log('=== COMPOSE TARGET ===');
console.log(JSON.stringify(canvasInfo, null, 2));

await page.screenshot({ path: '/tmp/valoric_screen.png' });
console.log('screenshot -> /tmp/valoric_screen.png');
await browser.close();
