# INFORME · refactor de arquitectura

**Estado: detenido en el Paso 0.** No se ha tocado código. Rama `refactor/arquitectura`, solo con este
informe y `DECISIONES.md`.

## Paso 0: ¿Compose Multiplatform (canvas) o Compose HTML?

**Ninguno de los dos.** El frontend es Kotlin/Wasm sin Compose: crea el DOM y el SVG a mano con
`kotlinx-browser`. Por eso se aplica la regla de parada del Paso 0 («si es DOM, documéntalo y termina»).

Pruebas:

| Qué | Dónde |
|---|---|
| Plugins: solo `kotlin.multiplatform` y `kotlin.serialization`, sin ningún plugin de Compose | `build.gradle.kts:4-7` |
| Dependencias: `kotlinx-browser 0.5.0`, `coroutines 1.11.0`, `serialization-json 1.12.0` y nada de `org.jetbrains.compose*` | `gradle/libs.versions.toml` |
| Búsqueda de «compose» (sin distinguir mayúsculas) en los dos repos: 0 resultados | — |
| La UI se construye con `document.createElement` / `createElementNS(SVG_NS…)` y `textContent` | `src/wasmJsMain/kotlin/coach/ui/Dom.kt:15-37` |
| Página estática de 335 líneas, más 804 líneas de CSS, que carga `boot.js` y `coach.js` (sin `<canvas>` ni `ComposeViewport`) | `src/wasmJsMain/resources/index.html:334-335`, `style.css` |
| Arranque: `PanelView(...).bind()` sobre ese DOM | `src/wasmJsMain/kotlin/coach/Main.kt` |

### Por qué no se ha seguido adelante

- El plan (ViewModel de lifecycle, Route/Screen, `@Preview`, `composeResources`, reglas de Compose)
  presupone una UI en Compose. Pasar a Compose (canvas o HTML) es **reescribir la UI**, no refactorizarla.
- Una reescritura en canvas rompe la regla 1 («cero cambios visuales o funcionales»): el texto se pinta de
  otra manera, se pierde la selección nativa, la accesibilidad va por otro camino (en Beta en web) y las 804
  líneas de CSS dejan de valer. También rompe la regla 6, porque añade librerías nuevas (Compose,
  lifecycle-viewmodel).

## Lo que hay hoy (resumen para decidir)

- Un único módulo y un único target `wasmJs` (navegador + Node para los tests). Source sets `wasmJsMain` y
  `wasmJsTest`; no hay `commonMain`. Kotlin 2.4.21.
- Capas ya separadas por paquetes en `coach/`:

| Paquete | Archivos | Líneas | Archivos que usan APIs del navegador |
|---|---|---|---|
| `core` | 1 | 17 | 0 |
| `data` | 12 | 1162 | 0 |
| `presentation` | 13 | 1210 | 0 |
| `platform` | 7 | 402 | 6 |
| `ui` (DOM) | 13 | 1961 | 12 |

- **`core`, `data` y `presentation` (≈2400 líneas) no usan ninguna API del navegador**: podrían pasar a
  `commonMain` tal cual. Todo el interop se concentra en `platform/` y `ui/`.
- Tests: 19 archivos en `wasmJsTest`, que se ejecutan en Node (`gradle wasmJsNodeTest`). La capa `ui/` no
  tiene tests.
- Despliegue: **no hay staging ni preview**. Producción es GitHub Pages, que se publica con cada push a `main`
  (`.github/workflows/deploy.yml`). No se ha desplegado nada.

## Opciones para mañana (tú decides)

1. **(Recomendada) Refactor adaptado a esta pila, sin Compose.** Pasar a KMP con `commonMain` para `core`,
   `data` y `presentation`, dejando `platform` y `ui` (DOM) en `wasmJsMain`, detrás de las interfaces que ya
   existen (`PanelApi`, `Passkeys`, `SessionStore`…). Así se gana la portabilidad del objetivo 2 sin
   tocar la UI ni su aspecto, y el riesgo es bajo (ese código ya no usa APIs del navegador). Necesita un
   prompt sin las reglas específicas de Compose (o permiso explícito para `lifecycle-viewmodel`).
2. **Migrar la UI a Compose Multiplatform (canvas).** Es una reescritura con cambios visuales inevitables.
   Exige revisar la CSP (`wasm-unsafe-eval` ya está; habría que empaquetar fuentes y Skiko en `'self'`),
   acepta la accesibilidad en Beta y hace el bundle varios MB más pesado. Solo compensa si de verdad vas a
   hacer una app nativa.
3. **Dejarlo como está.** La separación por capas ya es razonable.

## Comando de despliegue a producción

No aplica: no hay cambios de código. Si en el futuro se fusiona algo, el despliegue es el push/merge a
`main` (que lanza `deploy.yml`), o `workflow_dispatch` desde la pestaña Actions.

## Qué revisar primero

Este informe y `DECISIONES.md`. Si eliges la opción 1, lánzala con un prompt adaptado y partiendo de esta
rama.
