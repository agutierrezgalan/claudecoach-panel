// Tests de caracterización del panel: fijan lo que se ve (DOM) y lo que se envía (peticiones) en cada estado.
//
// Uso:   node e2e/characterize.mjs <carpeta-dist> <carpeta-salida>
// Luego: diff -r <salida-de-la-versión-anterior> <salida-de-la-nueva>   (sin diferencias = sin cambios)
//
// Sirve la app compilada (build/dist/wasmJs/productionExecutable), simula el backend con los fixtures
// SINTÉTICOS de contract/fixtures, congela el reloj y recorre los estados y gestos principales.
// Por cada escenario guarda <nombre>.html (DOM serializado), <nombre>.requests.json y <nombre>.png.
import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { createRequire } from 'node:module';

// Playwright viene instalado de forma global (NODE_PATH): require lo encuentra, import no.
const { chromium } = createRequire(import.meta.url)('playwright');

const [distDir, outDir] = process.argv.slice(2);
if (!distDir || !outDir) {
  console.error('Uso: node e2e/characterize.mjs <carpeta-dist> <carpeta-salida>');
  process.exit(2);
}

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const FIXTURES = path.join(ROOT, 'contract', 'fixtures');
const API = 'https://claudecoach-api.claudecoach-alex.workers.dev';
const TOKEN = 'tok-ok';
// Mañana del día de los fixtures (hoy = 2026-11-26), en hora de Madrid.
const NOW = new Date('2026-11-26T08:00:00Z');

const fixture = (name) => fs.readFileSync(path.join(FIXTURES, name), 'utf8');
const PANEL = fixture('panel-v2.json');
const CUADERNO = fixture('cuaderno-v1.json');

// ---------- Servidor estático de la app ----------

const CONTENT_TYPES = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.mjs': 'text/javascript',
  '.wasm': 'application/wasm', '.css': 'text/css', '.json': 'application/json', '.txt': 'text/plain',
  '.map': 'application/json', '.webmanifest': 'application/manifest+json', '.svg': 'image/svg+xml',
  '.png': 'image/png',
};

function serve(dir) {
  const server = http.createServer((req, res) => {
    const pathname = decodeURIComponent(new URL(req.url, 'http://x').pathname);
    const file = path.join(dir, pathname === '/' ? 'index.html' : pathname);
    if (!file.startsWith(path.resolve(dir)) || !fs.existsSync(file) || fs.statSync(file).isDirectory()) {
      res.writeHead(404).end();
      return;
    }
    res.writeHead(200, { 'content-type': CONTENT_TYPES[path.extname(file)] ?? 'application/octet-stream' });
    fs.createReadStream(file).pipe(res);
  });
  return new Promise((resolve) => server.listen(0, '127.0.0.1', () => resolve(server)));
}

// ---------- Backend simulado ----------

/** Respuestas por defecto del backend; cada escenario puede cambiar alguna. */
function defaultBackend() {
  return {
    'POST /auth/login/options': { status: 200, body: '{"challenge":"Y2hhbGxlbmdl","rpId":"localhost","allowCredentials":[]}' },
    'POST /auth/login/verify': { status: 200, body: `{"token":"${TOKEN}"}` },
    'POST /auth/register/options': { status: 401, body: '{"error":"bad password"}' },
    'POST /auth/logout': { status: 204, body: '' },
    'GET /v1/panel': { status: 200, body: PANEL },
    'GET /v1/cuaderno': { status: 200, body: CUADERNO },
    'PUT /v1/cuaderno': { status: 200, body: CUADERNO },
    'POST /v1/recuperacion': { status: 200, body: CUADERNO },
  };
}

const CORS = {
  'access-control-allow-origin': '*',
  'access-control-allow-headers': 'authorization, content-type',
  'access-control-allow-methods': 'GET, POST, PUT, OPTIONS',
};

async function mockBackend(context, backend, requests) {
  await context.route(`${API}/**`, async (route) => {
    const req = route.request();
    const pathname = new URL(req.url()).pathname;
    if (req.method() === 'OPTIONS') return route.fulfill({ status: 204, headers: CORS });
    const key = `${req.method()} ${pathname}`;
    requests.push({ key, auth: req.headers()['authorization'] ?? null, body: req.postData() ?? null });
    const answer = backend[key];
    if (!answer) return route.fulfill({ status: 404, headers: CORS, body: '' });
    if (answer === 'network-error') return route.abort('internetdisconnected');
    return route.fulfill({ status: answer.status, headers: { ...CORS, 'content-type': 'application/json' }, body: answer.body });
  });
}

// ---------- Navegador ----------

/** Passkey de mentira: navigator.credentials devuelve credenciales con la forma que espera la app. */
const FAKE_PASSKEY = `(() => {
  const bytes = (s) => new TextEncoder().encode(s).buffer;
  const credential = (response) => ({
    id: 'cred', rawId: bytes('cred'), type: 'public-key', authenticatorAttachment: 'platform',
    getClientExtensionResults: () => ({}), response,
  });
  const mode = () => globalThis.__passkeyMode ?? 'ok';
  if (!globalThis.navigator?.credentials) return;
  Object.defineProperty(navigator.credentials, 'get', { value: async () => {
    if (mode() === 'cancel') throw new DOMException('cancelado', 'NotAllowedError');
    return credential({ clientDataJSON: bytes('{}'), authenticatorData: bytes('a'), signature: bytes('s'), userHandle: bytes('u') });
  } });
  Object.defineProperty(navigator.credentials, 'create', { value: async () => {
    if (mode() === 'cancel') throw new DOMException('cancelado', 'NotAllowedError');
    return credential({ clientDataJSON: bytes('{}'), attestationObject: bytes('o'), getTransports: () => ['internal'] });
  } });
})();`;

async function newContext(browser) {
  const context = await browser.newContext({
    viewport: { width: 390, height: 844 }, deviceScaleFactor: 1, locale: 'es-ES', timezoneId: 'Europe/Madrid',
    serviceWorkers: 'allow',
  });
  await context.addInitScript(FAKE_PASSKEY);
  return context;
}

/** Espera a que la app termine de cargar y pintar (red en calma y la pantalla de arranque resuelta). */
async function settle(page) {
  await page.waitForLoadState('networkidle');
  await page.waitForFunction(() => {
    const visible = (id) => document.getElementById(id) && !document.getElementById(id).hidden;
    const boot = document.getElementById('boot');
    return !visible('boot') || visible('lock') || visible('app') || boot.textContent !== 'Cargando…';
  }, null, { timeout: 15000 });
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(400);
  // La entrada escalonada del Cuaderno (.stagger) se quita con un temporizador real de 1,4 s: se espera a que acabe
  // para que la foto no dependa de lo rápida que sea la máquina.
  await page.waitForFunction(() => !document.querySelector('.stagger'), null, { timeout: 5000 });
}

async function open(page, url) {
  await page.clock.setFixedTime(NOW);
  await page.goto(url);
  await settle(page);
}

/** Guarda un token de sesión en IndexedDB igual que la app (base «claudecoach» v3, almacén «s», clave «session»). */
async function seedSession(page) {
  await page.evaluate((token) => new Promise((resolve, reject) => {
    const req = indexedDB.open('claudecoach', 3);
    req.onupgradeneeded = () => {
      for (const s of ['s', 'nb']) if (!req.result.objectStoreNames.contains(s)) req.result.createObjectStore(s);
    };
    req.onsuccess = () => {
      const tx = req.result.transaction('s', 'readwrite');
      tx.objectStore('s').put(token, 'session');
      tx.oncomplete = () => { req.result.close(); resolve(); };
      tx.onerror = () => reject(tx.error);
    };
    req.onerror = () => reject(req.error);
  }), TOKEN);
}

async function snapshot(page, name, requests) {
  const html = await page.evaluate(() => {
    // El DOM tal cual, más lo que no está en el HTML: valores de formularios y foco.
    const fields = [...document.querySelectorAll('input, select, textarea')]
      .map((f) => `${f.id || f.name}=${f.type === 'checkbox' ? f.checked : f.value}`).join('\n');
    const focus = document.activeElement?.id || document.activeElement?.tagName || '';
    return `<!-- url: ${location.pathname}${location.search}${location.hash} · history: ${history.length} · foco: ${focus} -->\n`
      + `<!-- campos:\n${fields}\n-->\n${document.documentElement.outerHTML}`;
  });
  fs.writeFileSync(path.join(outDir, `${name}.html`), html.replace(/http:\/\/127\.0\.0\.1:\d+/g, 'http://app'));
  fs.writeFileSync(path.join(outDir, `${name}.requests.json`), JSON.stringify(requests, null, 2));
  await page.screenshot({ path: path.join(outDir, `${name}.png`), fullPage: true, animations: 'disabled' });
}

// ---------- Escenarios ----------

async function scenario(browser, url, name, { backend: overrides = {}, session = false, steps }) {
  const context = await newContext(browser);
  const requests = [];
  await mockBackend(context, { ...defaultBackend(), ...overrides }, requests);
  const page = await context.newPage();
  const errors = [];
  page.on('pageerror', (e) => errors.push(String(e)));
  await open(page, url);
  if (session) {
    await seedSession(page);
    requests.length = 0;
    await page.reload();
    await settle(page);
  }
  await steps(page, (suffix) => snapshot(page, suffix ? `${name}.${suffix}` : name, requests));
  if (errors.length) fs.writeFileSync(path.join(outDir, `${name}.errors.txt`), errors.join('\n'));
  await context.close();
}

const tab = (page, id) => page.click(`#t-${id}`).then(() => page.waitForTimeout(150));

const SCENARIOS = {
  'bloqueo': { steps: async (page, snap) => { await snap(); } },
  'bloqueo-registro-mal': {
    steps: async (page, snap) => {
      await page.click('#register-box summary');
      await page.fill('#pw', 'mala');
      await page.click('#register');
      await settle(page);
      await snap();
    },
  },
  'bloqueo-passkey-cancelada': {
    steps: async (page, snap) => {
      await page.evaluate(() => { globalThis.__passkeyMode = 'cancel'; });
      await page.click('#passkey-login');
      await settle(page);
      await snap();
    },
  },
  'login-correcto': {
    steps: async (page, snap) => {
      await page.click('#passkey-login');
      await settle(page);
      await snap();
    },
  },
  'panel': {
    session: true,
    steps: async (page, snap) => {
      await snap('hoy');
      for (const id of ['carrera', 'fuerza', 'cuerpo', 'cuaderno', 'hoy']) {
        await tab(page, id);
        await snap(`tras-${id}`);
      }
      await page.goBack().catch(() => {});
      await settle(page);
      await snap('atras');
    },
  },
  'panel-gestos': {
    session: true,
    steps: async (page, snap) => {
      await page.click('#go-run');
      await settle(page);
      await snap('ir-a-carrera');
      await tab(page, 'fuerza');
      const options = await page.$$eval('#week option', (os) => os.map((o) => o.value));
      if (options.length > 1) {
        await page.selectOption('#week', options[options.length - 1]);
        await settle(page);
      }
      await snap('otra-semana');
      await page.setViewportSize({ width: 1280, height: 900 });
      await page.waitForTimeout(300);
      await snap('escritorio');
    },
  },
  'cuaderno': {
    session: true,
    steps: async (page, snap) => {
      await tab(page, 'cuaderno');
      await settle(page);
      await snap('inicio');
      const subtabs = await page.$$('#nb-tabs [role="tab"]');
      for (let i = 0; i < subtabs.length; i++) {
        await subtabs[i].click();
        await page.waitForTimeout(150);
        await snap(`apartado-${i}`);
      }
      const first = await page.$('#nb-tabs [role="tab"]');
      if (first) await first.click();
      await page.click('#nb-edit');
      await page.waitForTimeout(150);
      await snap('editando');
      const item = await page.$('#nb-page button.nb-item, #nb-page [data-id] button, #nb-page li button');
      if (item) {
        await item.click();
        await page.waitForTimeout(200);
        await snap('ficha');
        await page.fill('#f-nombre', 'Nombre cambiado');
        await page.click('#f-save');
        await settle(page);
        await snap('guardado');
      }
      // Recuperación: marcar un ejercicio de hoy (POST /v1/recuperacion) y cambiar de día en el calendario.
      await page.click('#nb-edit');
      const tabs = await page.$$('#nb-tabs [role="tab"]');
      await tabs[tabs.length - 1].click();
      await page.waitForTimeout(200);
      const mark = await page.$('#nb-page [data-rec]');
      if (mark) {
        await mark.click();
        await settle(page);
        await snap('marcado');
      }
      const day = await page.$('#nb-page .nb-day:not(.sel)');
      if (day) {
        await day.click();
        await page.waitForTimeout(200);
        await snap('otro-dia');
      }
    },
  },
  'cuaderno-gestos': {
    session: true,
    steps: async (page, snap) => {
      // Espera corta y a que acabe la entrada escalonada (temporizador real de 1,4 s).
      const calm = async () => {
        await page.waitForTimeout(200);
        await page.waitForFunction(() => !document.querySelector('.stagger'), null, { timeout: 5000 });
      };
      await tab(page, 'cuaderno');
      await settle(page);
      // Casilla «hecho» (solo en este dispositivo) y descripción desplegable.
      const check = await page.$('#nb-page .nb-check');
      if (check) {
        await check.click();
        await calm();
        await snap('hecho');
      }
      const expandable = await page.$('#nb-page button.nb-ex-main[aria-expanded]');
      if (expandable) {
        await expandable.click();
        await calm();
        await snap('desplegado');
      }
      // Apartados con el teclado.
      await page.focus('#nb-tabs [role="tab"][aria-selected="true"]');
      await page.keyboard.press('ArrowRight');
      await calm();
      await snap('teclado');
      await page.keyboard.press('ArrowLeft');
      await calm();
      // Edición: ficha de bloque, error del formulario, borrar en dos toques y cancelar.
      await page.click('#nb-edit');
      await calm();
      const editBlock = await page.$('#nb-page .nb-card-head .nb-tools button:last-child');
      if (editBlock) {
        await editBlock.click();
        await calm();
        await snap('ficha-bloque');
        await page.fill('#f-nombre', '');
        await page.click('#f-save');
        await calm();
        await snap('error-formulario');
        await page.click('#f-delete');
        await calm();
        await snap('borrar-armado');
        await page.click('#f-cancel');
        await calm();
        await snap('cancelado');
      }
      // Bajar un bloque (se guarda en el backend).
      const down = await page.$('#nb-page .nb-card-head .nb-tools button:nth-child(2):not([disabled])');
      if (down) {
        await down.click();
        await settle(page);
        await snap('bloque-movido');
      }
      // Borrar un ejercicio: dos toques en su ficha.
      const exercise = await page.$('#nb-page .nb-ex .nb-ex-main');
      if (exercise) {
        await exercise.click();
        await calm();
        await page.click('#f-delete');
        await page.click('#f-delete');
        await settle(page);
        await snap('ejercicio-borrado');
      }
    },
  },
  'graficos': {
    session: true,
    steps: async (page, snap) => {
      // Lectura de cada gráfico con el teclado: resumen, último punto y uno intermedio.
      const readouts = {};
      for (const id of ['hoy', 'carrera', 'fuerza', 'cuerpo']) {
        await tab(page, id);
        await page.waitForTimeout(200);
        if (id === 'fuerza') {
          // Ficha de cada ejercicio: se abre (su gráfico se monta al abrir).
          const rows = await page.$$('#e1rm .erow');
          for (const row of rows) await row.click();
          await page.waitForTimeout(200);
        }
        const charts = await page.$$(`#tab-${id} .chart svg[tabindex]`);
        for (let i = 0; i < charts.length; i++) {
          const host = await charts[i].evaluateHandle((svg) => svg.parentElement);
          const key = `${id}#${i}:` + await host.evaluate((h) => h.id || h.parentElement?.id || h.className);
          const text = () => host.evaluate((h) => h.querySelector('.readout')?.textContent ?? '');
          const steps = [await text()];
          await charts[i].focus();
          for (const k of ['End', 'ArrowLeft', 'ArrowLeft', 'Home', 'ArrowRight', 'Escape']) {
            await page.keyboard.press(k);
            steps.push(await text());
          }
          readouts[key] = steps;
        }
        await snap(`tras-${id}`);
      }
      fs.writeFileSync(path.join(outDir, 'graficos.lecturas.json'), JSON.stringify(readouts, null, 2));
      // Rango de las gráficas de recuperación (14, 28, 56 días).
      for (const days of ['14', '56']) {
        const button = await page.$(`#range button[data-days="${days}"]`);
        if (button) {
          await button.click();
          await page.waitForTimeout(200);
          await snap(`rango-${days}`);
        }
      }
    },
  },
  'panel-401': { session: true, backend: { 'GET /v1/panel': { status: 401, body: '' } }, steps: async (page, snap) => { await snap(); } },
  'panel-500': { session: true, backend: { 'GET /v1/panel': { status: 500, body: '' } }, steps: async (page, snap) => { await snap(); } },
  'panel-corrupto': { session: true, backend: { 'GET /v1/panel': { status: 200, body: '{"schema_version":99}' } }, steps: async (page, snap) => { await snap(); } },
  'sin-red': {
    session: true,
    steps: async (page, snap) => {
      // Primero con red (queda la copia del cuaderno); luego el backend deja de responder y se recarga.
      await tab(page, 'cuaderno');
      await settle(page);
      await page.context().unroute(`${API}/**`);
      await page.context().route(`${API}/**`, (route) => route.abort('internetdisconnected'));
      await page.reload();
      await settle(page);
      await snap('recarga');
      const goNb = await page.$('#go-nb');
      if (goNb && await goNb.isVisible()) {
        await goNb.click();
        await settle(page);
        await snap('cuaderno');
      }
    },
  },
  'olvidar-dispositivo': {
    session: true,
    steps: async (page, snap) => {
      page.on('dialog', (d) => d.accept());
      await page.click('#logout');
      await settle(page);
      await snap();
    },
  },
};

fs.mkdirSync(outDir, { recursive: true });
const server = await serve(path.resolve(distDir));
const url = `http://127.0.0.1:${server.address().port}/`;
const browser = await chromium.launch();
const only = process.env.ONLY;
try {
  for (const [name, def] of Object.entries(SCENARIOS)) {
    if (only && !name.startsWith(only)) continue;
    await scenario(browser, url, name, def);
    console.log(`ok  ${name}`);
  }
} finally {
  await browser.close();
  server.close();
}
