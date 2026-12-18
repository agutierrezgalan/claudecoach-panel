# claudecoach-panel

Repo PÚBLICO. Nunca subas datos reales ni secretos. Los datos viven en el backend privado (Cloudflare) y solo se
leen tras entrar con passkey (Face ID).
Los fixtures de `contract/fixtures/` son SINTÉTICOS (generados en ClaudeCoach) y su contraseña es pública a propósito.

## Arquitectura (detalle y convenciones en `ARCHITECTURE.md`)
Dos módulos. `:webApp` depende de `:shared`; `shared` no conoce el navegador (lo comprueba `gradle check`).
- `shared/src/commonMain/kotlin/coach/`
  - `core/`: `Outcome<T, E>` (los errores no cruzan capas como excepciones), `format/` (números y tiempos) y `ui/`
    (`Tone`, `Messages` = texto de cada error, `DateLabels`, `chart/` = `ChartModel` y su geometría).
  - `data/`: `LoadError`, `ApiErrors` (HTTP/WebAuthn → errores tipados), `SessionStore`, `DeviceClock`,
    `DataLocation` (URL del backend).
    - `panel/`: contrato por dominio (`PanelPayload`, `*Contract.kt`; `PayloadCodec` con `SUPPORTED_SCHEMA`),
      puertos `PanelApi` y `Passkeys`, y `PanelRepository`.
    - `notebook/`: contrato `cuaderno-v1` (`Cuaderno`, `CuadernoCodec`), `CuadernoOps` (gana la última edición por
      id, `editado_en`), `CuadernoEdits`, `CuadernoRules` y `CuadernoLookup` (buscar por id), puertos
      `CuadernoApi`/`CuadernoStore` y `CuadernoRepository` (cola offline + copia local).
  - `feature/`: una pantalla = `XxxUiState` + `XxxAction` (sellada) + `XxxViewModel` (un `uiState` con
    `combine` + `stateIn`, un `onAction`) + presentadores (funciones puras → modelos).
    - `panel/`: `PanelViewModel`, `DashboardPresenter` y un subpaquete por pestaña (`today`, `running`, `strength`,
      `body`, `energy`, `opinion`).
    - `notebook/`: `NotebookViewModel` (apartado, edición, ficha `Editor`) sobre `SyncedNotebook` (copia local +
      sincronización), `NotebookPresenter` y `RecoveryCalendar`.
- `webApp/src/wasmJsMain/kotlin/coach/`
  - `platform/`: ÚNICO sitio con interop JS (opt-in `ExperimentalWasmJsInterop` solo aquí).
    - `storage/`: `IndexedDb` (BD `claudecoach` v3: almacén `s` = sesión; `nb` = copia, cola y casillas del
      Cuaderno), `IndexedDbSessionStore` e `IndexedDbCuadernoStore`.
    - `network/`: fetch, `HttpPanelApi` y `HttpCuadernoApi`.
    - `auth/`: `WebAuthnPasskeys`.
    - `device/`: reloj, conectividad, fechas con `Intl`, ids y service worker.
  - `ui/`: vistas DOM que pintan `uiState` y mandan `onAction`. Todo `internal`.
    - `dom/`: crear y cambiar elementos; `components/`: piezas comunes; `chart/`: motor SVG.
    - `panel/`: `PanelScreen`, `LockScreen`, `TabNavigator` y una vista por pestaña.
    - `notebook/`: `NotebookScreen`, `EditorSheet`…
  - `Main.kt`: raíz de composición (único sitio que elige implementaciones).
  - `resources/sw.js`: service worker. Red primero y caché de la app solo para GET del propio origen y su ámbito;
    nunca toca el backend. Sin red, el Cuaderno abre con la copia local si ya hubo sesión (Face ID necesita red).

## Reglas
- TDD: test primero (`shared/src/commonTest/`), luego código. `gradle check` = tests en Node + ktlint + detekt (cero
  avisos nuevos) + guarda de `commonMain`. Lo visible se compara con `e2e/characterize.mjs` (DOM, foco y peticiones).
- Avisos = errores (`allWarningsAsErrors`). Nada de `!!`; conversiones sin comprobar solo en `platform`.
- Seguridad: no relajes la CSP (connect-src: solo 'self' y el backend); datos solo con `textContent`/atributos;
  el token de sesión en IndexedDB, nunca en localStorage ni en la URL. La CSP lleva `worker-src 'self'` para el
  service worker: sin ella, WebKit antiguo cae a `default-src 'none'` y lo bloquea; no abre ningún origen nuevo.
- Contrato: si ClaudeCoach cambia el formato, copia su carpeta `contract/` aquí, ajusta los `*Contract.kt` de
  `data/panel` y `PayloadCodec.SUPPORTED_SCHEMA`; los tests de contrato deben pasar. Los nombres del contrato son
  claves JSON: no se renombran sin `@SerialName`.
- Dependencias en `gradle/libs.versions.toml` (≥ 2 semanas de antigüedad). Al cambiarlas:
  `gradle --write-verification-metadata sha256 kotlinWasmUpgradePackageLock check wasmJsBrowserDistribution`.
