# claudecoach-panel

Repo PÚBLICO. Nunca subas datos reales ni secretos. Los datos viven en el backend privado (Cloudflare) y solo se
leen tras entrar con passkey (Face ID).
Los fixtures de `contract/fixtures/` son SINTÉTICOS (generados en ClaudeCoach) y su contraseña es pública a propósito.

## Arquitectura (`src/wasmJsMain/kotlin/coach/`)
- `core/` — `Outcome<T, E>` (Ok/Err): los errores no cruzan capas como excepciones.
- `data/` — contrato (`Model.kt`, `PayloadCodec` con `SUPPORTED_SCHEMA`), `LoadError` sellado,
  puertos (`PanelApi`, `Passkeys`, `SessionStore`, `SessionToken`), `ApiErrors` (HTTP/WebAuthn -> errores tipados),
  `DataLocation` (URL del backend) y `PanelRepository`. Sin tipos JS.
  Cuaderno: `Cuaderno`/`CuadernoCodec` (contrato `cuaderno-v1`), `CuadernoOps` (gana la última edición por id,
  `editado_en`), `CuadernoEdits` (reglas y reordenar) y `CuadernoRepository` (cola offline + copia local).
- `platform/` — ÚNICO sitio con interop JS: `WebApis.kt` (externals tipados de IndexedDB, fetch y WebAuthn),
  `HttpPanelApi` (+ `HttpCuadernoApi`), `WebAuthnPasskeys`, `IndexedDb` (BD `claudecoach` v3: almacén `s` = sesión,
  `nb` = copia, cola y casillas del Cuaderno), `IndexedDbSessionStore`, `IndexedDbCuadernoStore` y `Device`
  (reloj, conectividad, registro del service worker). El opt-in `ExperimentalWasmJsInterop` solo aquí.
- `presentation/` — `PanelState` sellado (incl. `Offline`), `PanelController` (StateFlow, flujo unidireccional),
  `CuadernoController` + `NotebookPresenters`,
  `Presenters` (funciones puras -> modelos de vista), `Messages` (texto de cada error), formato numérico.
- `ui/` — DOM: `PanelView` enlaza estado y gestos; `Sections`/`Charts` pintan modelos de vista; `CuadernoView`.
- `resources/sw.js` — service worker: red primero y caché de la app solo para GET del propio origen y su ámbito;
  nunca toca el backend. Sin red, el Cuaderno abre con la copia local si ya hubo sesión (Face ID necesita red).
- `Main.kt` — raíz de composición (único sitio que elige implementaciones).

## Reglas
- TDD: test primero (`src/wasmJsTest/`), luego código. Tests en Node: `gradle wasmJsNodeTest`.
- Avisos = errores (`allWarningsAsErrors`). Nada de `!!`; conversiones sin comprobar solo en `platform`.
- Seguridad: no relajes la CSP (connect-src: solo 'self' y el backend); datos solo con `textContent`/atributos;
  el token de sesión en IndexedDB, nunca en localStorage ni en la URL. La CSP lleva `worker-src 'self'` para el
  service worker: sin ella, WebKit antiguo cae a `default-src 'none'` y lo bloquea; no abre ningún origen nuevo.
- Contrato: si ClaudeCoach cambia el formato, copia su carpeta `contract/` aquí, ajusta `Model.kt`
  y `PayloadCodec.SUPPORTED_SCHEMA`; los tests de contrato deben pasar.
- Dependencias en `gradle/libs.versions.toml` (≥ 2 semanas de antigüedad). Al cambiarlas:
  `gradle --write-verification-metadata sha256 kotlinWasmUpgradePackageLock wasmJsNodeTest wasmJsBrowserDistribution`.
