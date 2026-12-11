// Checks the deployed landing page at a real 390px viewport via Chrome DevTools.
import { spawn } from 'node:child_process';
import { mkdtemp, readFile, writeFile } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

const chrome = process.env.EDDY_CHROME || 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';
const target = process.argv[2] || 'http://localhost:8080/eddy-demo/';
const shared = process.argv.length > 2;
const profile = await mkdtemp(join(tmpdir(), 'eddy-layout-'));
const browser = spawn(chrome, ['--headless=new', '--disable-gpu', '--no-first-run',
  '--disable-extensions', '--remote-debugging-port=0', `--user-data-dir=${profile}`,
  target], { windowsHide: true, stdio: 'ignore' });

async function waitForPort() {
  for (let i = 0; i < 80; i++) {
    try { return Number((await readFile(join(profile, 'DevToolsActivePort'), 'utf8')).split('\n')[0]); }
    catch { await new Promise(resolve => setTimeout(resolve, 100)); }
  }
  throw new Error('Chrome remote debugging did not start');
}

try {
  const port = await waitForPort();
  const pages = await (await fetch(`http://127.0.0.1:${port}/json`)).json();
  const page = pages.find(item => item.type === 'page');
  if (!page) throw new Error('No Chrome page');
  const ws = new WebSocket(page.webSocketDebuggerUrl);
  await new Promise((resolve, reject) => { ws.onopen = resolve; ws.onerror = reject; });
  let nextId = 1;
  const pending = new Map();
  ws.onmessage = event => {
    const data = JSON.parse(event.data);
    if (!data.id || !pending.has(data.id)) return;
    const { resolve, reject } = pending.get(data.id);
    pending.delete(data.id);
    data.error ? reject(new Error(data.error.message)) : resolve(data.result);
  };
  function send(method, params = {}) {
    const id = nextId++;
    return new Promise((resolve, reject) => {
      pending.set(id, { resolve, reject });
      ws.send(JSON.stringify({ id, method, params }));
    });
  }
  await send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 1, mobile: true });
  await send('Page.reload', { ignoreCache: true });
  for (let attempt = 0; attempt < 30; attempt++) {
    await new Promise(resolve => setTimeout(resolve, 300));
    const state = await send('Runtime.evaluate', { expression: `JSON.stringify({title:document.title,ready:document.readyState==='complete',styled:!!document.querySelector('link[rel=stylesheet]')})`, returnByValue: true });
    const ready = JSON.parse(state.result.value);
    if (ready.title.includes('Eddy Santé') && ready.ready && ready.styled) break;
    if (attempt === 29) throw new Error('Application page did not become ready in Chrome');
    await send('Page.navigate', { url: target });
  }
  const result = await send('Runtime.evaluate', {
    expression: `JSON.stringify({width: innerWidth, scrollWidth: document.documentElement.scrollWidth,
      title: document.title, card: document.querySelector('.login-card')?.getBoundingClientRect().toJSON()})`,
    returnByValue: true,
  });
  const metrics = JSON.parse(result.result.value);
  console.log(metrics);
  if (metrics.width !== 390 || metrics.scrollWidth > 390 || (!shared && (!metrics.card || metrics.card.right > 390))) {
    throw new Error('Mobile layout overflows');
  }
  const shot = await send('Page.captureScreenshot', { format: 'png', fromSurface: true });
  const path = join(tmpdir(), shared ? 'eddy-dossier-mobile-390.png' : 'eddy-mobile-390.png');
  await writeFile(path, Buffer.from(shot.data, 'base64'));
  console.log('Mobile layout OK:', path);
  if (!shared) {
  const filled = await send('Runtime.evaluate', {
    expression: `(() => { document.querySelector('.demo-fill').click(); const form = document.getElementById('login-form'); return JSON.stringify({email:form.elements.email.value,password:form.elements.password.value}); })()`,
    returnByValue: true,
  });
  const credentials = JSON.parse(filled.result.value);
  if (credentials.email !== 'demo.medecin@eddy.test' || credentials.password !== 'medecin123') {
    throw new Error('Demo button did not fill the login form');
  }
  console.log('Demo button fills the login form');
  }
  ws.close();
} finally {
  browser.kill();
}
