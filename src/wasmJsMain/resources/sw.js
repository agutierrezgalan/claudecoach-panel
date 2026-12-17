"use strict";
// Service worker de ClaudeCoach: guarda la app (HTML, CSS, JS y Wasm) para abrirla sin red.
// - Solo peticiones GET del propio origen y dentro de su ámbito: NUNCA toca el backend (otro origen) ni los datos,
//   que viven en D1 y, sin red, en IndexedDB (copia del cuaderno, gestionada por la app).
// - Red primero: con conexión siempre se sirve lo último publicado; la caché solo se usa sin red.
const CACHE = "claudecoach-app";
const SCOPE = new URL("./", self.location).href;
const SHELL = ["./", "index.html", "style.css", "boot.js", "coach.js"];

// El nombre del .wasm lleva un hash de compilación: se lee de coach.js para guardarlo también.
async function precache() {
  const cache = await caches.open(CACHE);
  await cache.addAll(SHELL);
  const js = await (await cache.match("coach.js")).text();
  const wasm = [...new Set(js.match(/[0-9a-f]{16,}\.wasm/g) || [])];
  if (wasm.length) await cache.addAll(wasm);
  for (const k of await cache.keys()) { // los .wasm de versiones anteriores sobran
    if (k.url.endsWith(".wasm") && !wasm.some((w) => k.url.endsWith("/" + w))) await cache.delete(k);
  }
}

self.addEventListener("install", (e) => {
  e.waitUntil(precache().then(() => self.skipWaiting()));
});

self.addEventListener("activate", (e) => {
  e.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim()),
  );
});

self.addEventListener("fetch", (e) => {
  const req = e.request;
  if (req.method !== "GET" || !req.url.startsWith(SCOPE)) return; // backend y resto del dominio: sin tocar
  e.respondWith((async () => {
    try {
      const res = await fetch(req, { cache: "no-cache" });
      if (res.ok && res.type === "basic") {
        const copy = res.clone();
        caches.open(CACHE).then((c) => c.put(req, copy));
      }
      return res;
    } catch (err) {
      const hit = await caches.match(req, { ignoreSearch: true })
        || (req.mode === "navigate" ? await caches.match("index.html") : undefined);
      if (hit) return hit;
      throw err;
    }
  })());
});
