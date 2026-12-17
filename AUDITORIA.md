# AUDITORÍA · claudecoach-panel (antes del refactor)

Base: `26a580b`. Las rutas son relativas a `src/wasmJsMain/kotlin/coach/` salvo que se diga otra cosa.
La auditoría la hicieron tres subagentes (UI, núcleo y plataforma) y se verificó contra el código.

## 1. Resumen

- Kotlin/Wasm **sin Compose**: la UI escribe en un `index.html` estático (335 líneas, con ids fijos) mediante
  `document` y SVG a mano. Se ha elegido la **opción 1** del informe del paso 0: refactor de legibilidad y
  portabilidad sin cambiar de librería de UI.
- Las capas ya están separadas por paquetes: `core`, `data` y `presentation` (≈2.570 líneas) no tocan el
  navegador. Todo el interop está en `platform` (402) y `ui` (1.961).
- Lo que más cuesta leer: `Charts.render` (206 líneas, 8 responsabilidades), `CuadernoView` (una clase de 481
  líneas), `Sections.kt` (cajón de sastre de 4 pestañas), `PanelView` (auth, navegación, tema y orquestación) y
  el objeto `Presenters` (7 dominios). Además, nombres de una letra en toda la UI y en los gráficos.

## 2. Módulos y source sets

| Módulo | Targets | Source sets |
|---|---|---|
| raíz (`claudecoach-panel`), el único | `wasmJs { browser; nodejs }`, ejecutable `coach.js` | `wasmJsMain`, `wasmJsTest` (sin `commonMain`) |

- `build.gradle.kts` genera `ContractFixtures.kt` a partir de `contract/fixtures` para los tests.
- La tarea de test del navegador está desactivada (`build.gradle.kts:48`); los tests corren en Node.
- CI (`.github/workflows/deploy.yml`): Gradle 9.8.2 verificado por SHA-256, ejecuta
  `gradle wasmJsNodeTest wasmJsBrowserDistribution` en la raíz y publica `build/dist/wasmJs/productionExecutable`
  en GitHub Pages con cada push a `main`. No hay staging ni preview.

## 3. Stack

Kotlin 2.4.21 · kotlinx-coroutines 1.11.0 · kotlinx-serialization-json 1.12.0 · kotlinx-browser 0.5.0 ·
Gradle 9.8.2 (CI) · npm en lugar de Yarn (`kotlin.js.yarn=false`) con lock obligatorio
(`kotlin-js-store/wasm/package-lock.json`, sin reescritura automática) · dependencias verificadas con
`gradle/verification-metadata.xml`. `allWarningsAsErrors = true`. No hay linters (ni ktlint ni detekt).

## 4. Contratos externos (no se renombran)

- **Backend** `https://claudecoach-api.claudecoach-alex.workers.dev` (`data/DataLocation.kt:5`; el mismo host
  está en la CSP `connect-src` de `index.html:8`).

  | Ruta | Método | Cuerpo | Auth |
  |---|---|---|---|
  | `/auth/register/options` | POST | `{"password"}` | — |
  | `/auth/register/verify` | POST | `{"response": <credencial>}` | — |
  | `/auth/login/options` | POST | — | — |
  | `/auth/login/verify` | POST | `{"response": <aserción>}` → `{"token"}` | — |
  | `/v1/panel` | GET | — | Bearer |
  | `/auth/logout` | POST | — | Bearer |
  | `/v1/cuaderno` | GET / PUT | PUT: `{"cambios":[…]}` | Bearer |
  | `/v1/recuperacion` | POST | `{"marcas":[…]}` | Bearer |

  `fetch` siempre con `cache:'no-store'`, `credentials:'omit'`, `referrerPolicy:'no-referrer'`, cabeceras en
  minúsculas (`platform/WebApis.kt:66-73`).
- **WebAuthn**: formas JSON montadas a mano en JS (`platform/WebApis.kt:82-114`), base64url, errores
  `ERR:<DOMException>`.
- **JSON del panel** (`data/Model.kt`, 45 tipos `@Serializable`): `@SerialName` para snake_case; si no lo hay, el
  nombre de la propiedad es la clave (`Dia.d`, `fcr`, `h7`…). `schema_version` 3 (`data/PayloadCodec.kt:13`).
- **JSON del cuaderno** (`data/Cuaderno.kt`): apartados `calentamiento|tecnica|recuperacion`, discriminador
  `"tipo"` = `bloque|ejercicio`, `editado_en`, `bloque_id`, `ejercicio_id`, `encodeDefaults=true`,
  `schema_version` 1.
- **IndexedDB**: base `claudecoach` v3, almacenes `s` y `nb` sin keyPath (la migración borra `k`).
  `s/session` = token; `nb/COPIA|COLA|HECHOS` = **nombres del enum `LocalKey`** (`data/Ports.kt:47-56`):
  renombrar esas constantes rompe los datos ya guardados. `Pendientes` y `Hechos` se persisten en JSON: sus
  campos tampoco se renombran (si no, `decodeOr` vaciaría la cola en silencio).
- **Service worker**: `sw.js` con `scope './'`, caché `claudecoach-app`, shell
  `["./","index.html","style.css","boot.js","coach.js"]` + `.wasm` con hash. `coach.js` = `outputFileName`.
- **index.html**: los ids que Kotlin exige con `required()` (lista en el anexo A) y la CSP.
- **URLs y navegación**: no hay rutas. Las pestañas no cambian la URL, no usan `history` ni hash; recargar
  vuelve a «Hoy» y «atrás» sale de la app. Se mantiene así.
- No hay localStorage, sessionStorage, cookies, analytics ni API expuesta a JS externo (`boot.js` no llama al
  Wasm).

## 5. Cobertura de tests (129 tests en Node, todos en verde)

- **Con tests**: `ApiErrors`, `DataLocation`, `PayloadCodec`, `Messages`, `CuadernoCodec`, `CuadernoOps`,
  `CuadernoEdits`/`CuadernoRules`, `CuadernoRepository` (11), `ChartMath`, `PanelController` (16, con el
  `PanelRepository` real), `CuadernoController` + `NotebookPresenters`, y todos los presentadores.
- **Sin test directo**: `Outcome`, `PanelRepository` (solo indirecto), `shortDate`, `signedEs`, `muscleName`,
  `phaseName`, `CuadernoController.clear()`, y ninguna edición durante una sincronización.
- **Sin ningún test**: toda la UI (`ui/`, 13 archivos), toda la plataforma (`platform/`, 7), `Main.kt`, `boot.js`,
  `sw.js`.
- **Añadido en este refactor, antes de tocar nada**: `e2e/characterize.mjs`, una caracterización con
  Playwright. Sirve la app compilada, simula el backend con los fixtures sintéticos, congela el reloj y
  guarda el DOM y las peticiones de 28 estados y gestos. Es determinista (dos pasadas idénticas).
- Los nombres de algunos archivos de test no coinciden con su clase (`CuadernoTest.kt`, `CuadernoOpsTest.kt`,
  `NotebookTest.kt`) y los fakes están repartidos (`presentation/Fakes.kt` y `data/CuadernoRepositoryTest.kt:20-71`).

## 6. Inventario de APIs del navegador

| API | Dónde |
|---|---|
| `js("…")` | `platform/Device.kt:13` (fecha local), `:19` (`randomUUID`), `:30` (`onLine`), `:33` (online/offline), `:41-43` (service worker); `platform/WebApis.kt:52` (indexedDB), `:66-73` (fetch), `:80-114` (WebAuthn), `:117` (`Date.now`), `:119-121` (location, sin uso), `:123` (`toLocaleDateString`) |
| `external` | `platform/WebApis.kt:12-60` (IDB*, `ApiResponse`) |
| `unsafeCast` | solo `assumeType`, `platform/WebApis.kt:55` |
| `kotlinx.browser.document` | `ui/Dom.kt:3,13,16,32,43`; `ui/Charts.kt:58`; `ui/CuadernoView.kt:249,469,473,481`; `ui/PanelView.kt:129,141,161-163,199-200` |
| `kotlinx.browser.window` | `platform/Device.kt:49` (setTimeout); `ui/Charts.kt:56` (resize, rAF); `ui/PanelView.kt:94,112,132` (scrollTo), `:130,234` (rAF), `:131` (scrollY), `:143,163` (getComputedStyle); import sin uso en `ui/Sections.kt:19` |
| `org.w3c.*` | `ui/*` (HTMLElement, eventos de teclado, ratón y puntero, CustomEvent `chart-clear`) |
| localStorage, sessionStorage, cookies, history, hash, crypto.subtle | no se usan |

En `core`, `data` y `presentation`: **ninguna**.

## 7. Problemas

### God classes y funciones gigantes
- `ui/Charts.kt:87-292` `Charts.render`, 206 líneas: lectura, escalas, rejilla, banda, barras, referencia,
  líneas/áreas/puntos e interacción.
- `ui/CuadernoView.kt`, 513 líneas: estado de vista, construcción y parcheo, calendario de recuperación y el
  formulario (`Sheet`, 398-512).
- `ui/Sections.kt`, 329 líneas: renderizadores de Hoy, Fuerza, Cuerpo y Carrera (`renderRunning` en `:253`,
  aunque existe `RunningSections.kt`).
- `ui/PanelView.kt`, 252 líneas: auth, navegación, color de tema, selector de semana, rango y orquestación.
- `presentation/Presenters.kt:69-280`: objeto dios con 7 dominios; 5 archivos le añaden extensiones.
- `data/Model.kt`, 436 líneas, 45 tipos.

### Lógica en la UI (debería estar en presentadores)
- La vista recibe modelos crudos: `ui/Sections.kt:26` (`Map<String, Estado>` + parseo de semana ISO en `:29`),
  `:138` `renderE1rm(Metricas)` (series en `:145-162`), `:253` `renderRunning(Metricas)` (semana actual,
  media, máximo `:256,:268-271`, escala `:291,:297`), `:304` `renderRecovery(List<Dia>)` (`"sí"` en
  `:315-316`), `:320-323` `FRESH_NAMES`; `ui/RunningSections.kt:77,:107` (`Rendimiento`); `ui/ChartViews.kt:12`.
- Reglas en la vista: `ui/RunningSections.kt:34` (elegir pico), `ui/EnergySections.kt:35`
  (`rows.getOrNull(1)` como «media de 7 días»), `ui/CuadernoView.kt:207-215` (progreso), `:316-320`
  (plurales), `:376-378` (fórmula de calor), `ui/PanelView.kt:33` (`REGISTER_ERRORS`), `:240` («(en curso)»),
  `ui/Components.kt:40,50` (centinela `"—"`).

### Estado mutable y fuente de verdad
- `ui/Charts.kt:52-53`: objeto global con `mounted`, `seq` y `Mounted.width` (`:82`). Es un singleton a mano
  con estado.
- `ui/PanelView.kt:55-61`: `selectedWeek`, `payload`, `currentTab`, `offline`, `recoveryDays`.
- `ui/CuadernoView.kt:40-48`: 9 `var`, incluido `built: Any?` (vale `"loading"` o una `List`, con 6
  escrituras); `Sheet` `:411-415`.
- El DOM se usa como estado: `ui/CuadernoView.kt:337` (lee `aria-pressed`), `:255`, `ui/Sections.kt:167`
  (`detail.hidden`).
- `presentation/CuadernoController.kt:87-112`: cada gesto lanza dos corrutinas que escriben el estado; el
  resultado depende del orden en que se lanzan.
- `presentation/CuadernoController.kt`: `saveExercise`/`saveBlock` devuelven el error de validación como
  `String?`, un segundo canal de salida fuera del estado.
- `presentation/PanelController.kt:14-19,52-55`: constructor con `repo`/`scope` anulables para `unavailable`.

### Duplicación
- «Ocultar la tarjeta si el modelo es null»: `ui/Sections.kt:197,228`, `ui/EnergySections.kt:9`,
  `ui/ReviewSections.kt:9`, `ui/OpinionSections.kt:9`.
- Tabla a mano en `ui/Sections.kt:234-249` frente a `table()` en `ui/Charts.kt:341`.
- Color de tema: `ui/PanelView.kt:140-144` y `:161-164`.
- `MuscleStatus` en `ui/Sections.kt:122-131`.
- Lista de puntos de opinión: `ui/ReviewSections.kt:21,44` y `ui/OpinionSections.kt:18`.
- `button` + `type="button"` a mano unas 8 veces.
- Trazado de paths: `ui/Charts.kt:199,211,330`.
- Reinicio de animación con reflow: `ui/CuadernoView.kt:154,474`, `ui/PanelView.kt:106,134`.
- `signed()` (`presentation/Presenters.kt:275`) frente a `signedEs` (`presentation/NumberFormat.kt:34`).
- Tono bien/ojo/mal: `presentation/OpinionPresenters.kt:20` y `presentation/ReviewPresenters.kt:26`.
- Ritmo de peso: `presentation/DashboardPresenters.kt:88` y `presentation/Presenters.kt:226`.
- Decodificación con versión: `data/PayloadCodec.kt:17` y `data/CuadernoCodec.kt:23`.
- Envío duplicado en `data/CuadernoRepository.kt:73-90`.
- `dec`/`enc` base64url en `platform/WebApis.kt:84,101`.

### Nombres malos
- Gráficos (`ui/Charts.kt`): `r,t,b,l` (`:113`), `pw`, `ax`, `tv`, `gy`, `bl`, `bh`, `bw`, `se`, `rr`, `gid`, `ro`,
  `hots`, `hit`, `cx`, `val it` (`:104`, tapa al `it` implícito), `id` (es un número de secuencia, `:87`),
  `s` con dos sentidos (`:91`, `:131`), `ChartSpec.n`, `Series.cls`.
- Letras sueltas en `ui/Sections.kt`, `ui/CuadernoView.kt`, `ui/PanelView.kt:196-210`,
  `presentation/Presenters.kt:163-167` (`p`, `r`, `u`, `ib`, `fun d(key)`), `data/CuadernoEdits.kt:91`,
  `data/CuadernoOps.kt:30,42`.
- `private var copy` (`data/CuadernoRepository.kt:39`) se confunde con `copy()`.
- `clock()` (`presentation/RunningPresenters.kt:33`) choca con el puerto `Clock`.
- `ApiCall.PANEL` se usa para el logout y el cuaderno (`platform/HttpPanelApi.kt:67,82`).
- `offline()` (`data/CuadernoRepository.kt:105`) trata cualquier error.
- `run` privado tapa al de la stdlib (`platform/WebAuthnPasskeys.kt:18`).
- `open` en `ui/PanelView.kt:118` choca con el parámetro `open` de `ui/Sections.kt:78-85`.
- Inglés y español mezclados en tipos y campos.
- Campos del modelo crípticos (`Dia.d`, `fcr`, `h7`, `m28`…): son claves JSON; si se renombran, con `@SerialName`.

### Código muerto
- `Icon.OFFLINE` (`ui/Icons.kt:17`), `ChartSpec.zero` (`ui/Charts.kt:35`), `legend(line=…)`
  (`ui/Components.kt:90`), `Mounted.clear` (`ui/Charts.kt:51`), `CuadernoView.today`/`buildProgress`
  (`:200-204`).
- `locationHostname`/`locationPathname` (`platform/WebApis.kt:119-121`), `Connectivity.online()`/`navigatorOnLine`
  (`platform/Device.kt:23,30`), `IDBTransaction.oncomplete/onerror/onabort` (`platform/WebApis.kt:40-42`).
- `Outcome.map` (`core/Outcome.kt:9`), `Int?.es` (`presentation/NumberFormat.kt:18`),
  `Presenters.lastDays` (`presentation/DashboardPresenters.kt:116`), `CuadernoCodec.encode` (solo tests).
- `ContractFixtures.PASSWORD`/`ENCRYPTED` y `contract/fixtures/panel-v2.enc.json` (sin uso desde que se quitó
  el cifrado en el cliente).

### Valores hardcodeados
- Textos en español en todos los renderizadores y presentadores (lista completa en el anexo B).
- Clases CSS repetidas como literales: `c-run` ×6, `c-gym` ×7, `c-body` ×10, `empty` ×7; `t-warn`/`t-good` a mano
  (`ui/Sections.kt:123-125`) en lugar de `Tone`.
- Claves de pestaña como strings (`ui/PanelView.kt:51,84-85,98,111,120-123,191`) y claves de opinión que no
  coinciden con ellas (`hoy`, `run`, `gym`).
- Números mágicos: geometría de gráficos (`ui/Charts.kt` en más de 20 sitios), temporizadores
  (`ui/CuadernoView.kt:158,439,476,500`), `28` (`ui/PanelView.kt:61,78`), `take(160)`, `-5`, `0.3`, `±0.5`, `±2`.

### Errores tragados
- `CancellationException` convertida en error: `platform/HttpPanelApi.kt:27` y
  `platform/WebAuthnPasskeys.kt:21` (`catch (e: Throwable)` en código `suspend`).
- IndexedDB: `catch Throwable` y `onerror → null` (`platform/IndexedDb.kt:22-26,36,47-52`); las escrituras no
  avisan si fallan.
- `data/CuadernoCodec.kt:56-65` `decodeOr` cae al valor por defecto; `data/CuadernoRepository.kt:46` descarta en
  silencio una copia corrupta; el resultado del logout se ignora (`data/PanelRepository.kt:38`).
- Service worker: `.catch(() => {})` (`platform/Device.kt:43`).
- `?: return` silenciosos en la UI (`ui/PanelView.kt:129,141`, `ui/CuadernoView.kt:188,431,456`).

### Corrutinas
- Los colectores se lanzan en `MainScope()` (`Main.kt:23`) y nunca se cancelan. Es aceptable porque viven
  lo mismo que la app, pero no se dice en ningún sitio.
- No hay `GlobalScope`, `runBlocking` ni `Dispatchers`. `later()` (setTimeout) no se puede cancelar.

### Acoplamiento al navegador
- Las capas sin navegador viven en `wasmJsMain`: nada impide hoy que alguien importe `kotlinx.browser` en `data`.
- `data/ApiErrors.kt:20-24` traduce nombres de `DOMException`, y `presentation/Messages.kt:21` habla de Safari
  y Chrome. Es texto, no una API, así que puede quedarse en el código común.
- El comentario de `platform/WebApis.kt:9` dice que es el único archivo con interop, y `Device.kt` también lo tiene.

## 8. Bugs que ya estaban (no se cambian: son funcionales; se proponen en el INFORME)

1. **Pérdida de una edición del cuaderno** (`data/CuadernoRepository.kt:79,88,113-128`): si se reedita un
   cambio mientras se envía, `drop(cambios.size)` descarta la versión nueva, que nunca llega al backend.
2. **Fuga de listeners** (`ui/Charts.kt:275`): cada redibujado añade otro `chart-clear` al mismo host.
3. **deploy.yml**: `exit 0` dentro del bucle hace que `rm -f *.map` y `touch .nojekyll` no se ejecuten nunca
   (se publican los `.map`).
4. **IndexedDB** resuelve las escrituras en `onsuccess` de la petición, no en el `oncomplete` de la transacción
   (`platform/IndexedDb.kt:51`).

## 9. Estructura objetivo

```
claudecoach-panel/
├── settings.gradle.kts         include(":shared", ":webApp")
├── shared/                     librería KMP · target wasmJs (el único que hay)
│   └── src/commonMain/kotlin/coach/
│       ├── core/               Outcome, formato de números y fechas
│       ├── data/               contrato JSON (por dominio), codecs, puertos, repositorios
│       └── feature/            una carpeta por pantalla: UiState + Action + ViewModel (o presentadores)
│           ├── session/        bloqueo, Face ID, carga del panel (PanelViewModel)
│           ├── today/ running/ strength/ body/   presentadores puros → modelos de vista
│           └── notebook/       NotebookViewModel + presentadores
│   └── src/commonTest/         todos los tests actuales + los nuevos
└── webApp/                     aplicación wasmJs (coach.js)
    ├── src/wasmJsMain/kotlin/coach/
    │   ├── Main.kt             raíz de composición
    │   ├── platform/           implementaciones web de los puertos (fetch, WebAuthn, IndexedDB, reloj…)
    │   └── ui/                 vistas DOM por pantalla (+ dom/ y chart/ compartidos)
    └── src/wasmJsMain/resources/   index.html, style.css, boot.js, sw.js, robots.txt
```

Grafo: `webApp → shared`. `shared` no depende de nada del navegador; `webApp` es lo único que ve `document`,
`window`, `js()` y `external`. Las features no dependen entre sí. Con 2 módulos no hacen falta convention plugins:
basta el version catalog.

Una sola librería `shared` porque el proyecto es pequeño (≈6.500 líneas). La UI DOM no es portable: otra
plataforma solo necesitaría su módulo de entrada, implementar los puertos y su propia UI. Los ViewModels,
presentadores, repositorios y el contrato se reutilizan tal cual.

## 10. Plan por fases (de menos a más riesgo)

1. Red de seguridad: caracterización e2e (hecho) y lint (ktlint + detekt con baseline + una guarda que falla si
   `commonMain` usa APIs del navegador).
2. Módulos: mover sin cambiar código a `shared/commonMain` y `webApp`, con la misma salida
   `build/dist/wasmJs/productionExecutable` para que `deploy.yml` no cambie.
3. Núcleo: quitar el código muerto, partir `Model.kt` y `Presenters.kt` por dominio, quitar duplicados, poner
   nombres claros y tests de lo que no los tiene.
4. ViewModels: `PanelController` pasa a `PanelViewModel` y `CuadernoController` a `NotebookViewModel`, con
   `UiState`, `Action` y un único `onAction`; los errores de formulario pasan al estado.
5. Plataforma: partir `Device.kt`, relanzar `CancellationException` y renombrar.
6. UI: partir `Charts.render`, `CuadernoView`, `Sections` y `PanelView` en vistas pequeñas con nombre; sacar la
   lógica a presentadores; quitar las letras sueltas y los casts (`Element.add` genérico); usar constantes para
   clases CSS, pestañas y tiempos.
7. Verificación final y documentación.

Después de cada paso: compilar, pasar los tests de Node y el lint, y comparar la caracterización e2e con la base
(DOM y peticiones idénticos).

## Anexo A · ids que exige Kotlin (`required`)

`boot lock app passkey-login register-box register-form pw register lock-msg logout week tab-offline go-run go-nb`
· `t-{hoy,carrera,fuerza,cuerpo,cuaderno}` `tab-{…}` · `op-{hoy,run,gym}` `op-{…}-card` `op-{…}-title` ·
`subtitle readiness sync r-score r-title r-advice r-lights r-notices r-signals tiles alerts fresh` ·
`muscles e1rm rev-card rev-title rev` · `body-card body-title body-stats body-segments body-note body-rate
body-series-note ch-muscle ch-fat diet-card diet-note diet diet-week ch-hrv ch-sleep ch-rhr ch-weight daily-table`
· `kcal-card kcal-chart-card kcal-rows kcal-note kcal-legend kcal-plan-key ch-kcal kcal-sessions` ·
`track run-weeks runs ease-fig ease-notes ease-range spike-title spike-summary spikes pred pred-method vo2-fig
ch-vo2 intensity ef-fig ch-ef` · `nb-page nb-status nb-edit nb-tabs nb-sheet nb-form nb-form-title nb-scrim
f-nombre-label f-nombre f-ex f-dosis f-bloque f-notas f-desc f-error f-delete f-cancel`.
Opcionales: `theme-color`, `fig-{hrv,sueno,fc_reposo,peso}`, `#range button[data-days]`,
`#nb-tabs [role=tab][data-ap]`.

## Anexo B · textos de usuario en el código

`presentation/Messages.kt:9-26` · `data/CuadernoEdits.kt:21-31` · `presentation/CuadernoController.kt:116-122` ·
`presentation/Presenters.kt:71-272` · `presentation/DashboardPresenters.kt:32-107` ·
`presentation/EnergyPresenters.kt:40-91` · `presentation/OpinionPresenters.kt:21-27` ·
`presentation/ReviewPresenters.kt:27-56` · `presentation/RunningPresenters.kt:42-127` ·
`presentation/NotebookPresenters.kt:44-102` · `presentation/ChartMath.kt:65-76` ·
`presentation/NumberFormat.kt:9-28` · y en la UI: `ui/Sections.kt`, `ui/CuadernoView.kt`, `ui/PanelView.kt`,
`ui/RunningSections.kt`, `ui/EnergySections.kt`, `ui/ReviewSections.kt`, `ui/ChartViews.kt`, `ui/Charts.kt:46`.
