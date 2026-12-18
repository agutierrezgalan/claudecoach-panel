# INFORME · refactor de arquitectura del panel

Rama `refactor/arquitectura` (también en `claude/wizardly-einstein-trer9p`), 27 commits sobre `26a580b`.
Opción 1, la que elegiste: refactor de legibilidad y portabilidad **sin Compose**. La UI sigue siendo el DOM de
`index.html` y no cambia nada visible.
Documentos: `AUDITORIA.md` (fase 1), `DECISIONES.md` (20 decisiones con alternativas), `ARCHITECTURE.md`
(convenciones y el Cuaderno como ejemplo completo) y este informe.

## Resultado en cifras

| | Antes (`26a580b`) | Después |
|---|---|---|
| Módulos | 1 (`wasmJsMain`) | 2: `:shared` (commonMain) y `:webApp` |
| Ficheros Kotlin de la app | 47 | 122 |
| Fichero más largo | `CuadernoView.kt`, 513 líneas | `RunningPresenter.kt`, 182 (vistas: `EditorSheet.kt`, 159) |
| Ficheros de más de 300 líneas | 4 | 0 |
| Tests (Node) | 129 | 172, todos en verde |
| Lint | ninguno | ktlint 1.8 + detekt 1.23 + guarda de `commonMain`, en `gradle check` |
| Avisos de detekt en línea base | — | 9, todos de código anterior y a propósito (ver «Qué no se tocó») |
| APIs del navegador en `commonMain` | (no existía) | 0 |
| E2E: DOM, foco y peticiones de 43 estados | referencia | **idénticos** |

## 1. Módulos y paquetes: antes → después

**Antes**: un solo módulo con todo en `wasmJsMain`.
```
coach/core (1) · coach/data (12) · coach/presentation (13) · coach/platform (7) · coach/ui (13) · Main.kt
```
- `presentation/Presenters.kt` era un objeto de 7 dominios.
- `ui/` lo formaban `CuadernoView` (513 líneas), `Charts` (354), `Sections` (329, cuatro pestañas mezcladas) y
  `PanelView` (252: acceso, navegación, tema y orquestación).

**Después**:
```
:shared  (commonMain, sin navegador)
  core            Outcome · format (números, duraciones) · ui (Tone, Messages, DateLabels, chart: ChartModel y geometría)
  data            LoadError, ApiErrors, SessionStore, DeviceClock, DataLocation
  data.panel      contrato del panel, PanelApi, Passkeys, PanelRepository
  data.notebook   contrato del Cuaderno, CuadernoApi, CuadernoStore, CuadernoRepository, reglas y ediciones
  feature.panel   PanelViewModel · PanelUiState · PanelAction · DashboardPresenter
                  today · running · strength · body · energy · opinion (modelos + presentador por pestaña)
  feature.notebook NotebookViewModel · NotebookUiState · NotebookAction · Editor · SyncedNotebook · NotebookPresenter · RecoveryCalendar
:webApp  (wasmJs)
  Main.kt         raíz de composición
  platform        storage (IndexedDB) · network (fetch) · auth (WebAuthn) · device (reloj, red, Intl, service worker)
  ui              dom · components · chart (motor SVG por capas) · panel (pantalla, acceso, pestañas, una vista por pestaña) · notebook
```

**Grafo de dependencias**:
```
:webApp ──► :shared
Main ──► ui ──► feature ──► data ──► core
Main ──► platform ──► data (implementa sus puertos)
```
`ui` solo usa de `platform` la función `later` (un `setTimeout`). `feature` y `data` no conocen el navegador.

**Grep de APIs del navegador en `commonMain`** (el mismo patrón que la tarea `checkCommonMainIsPlatformFree`):
```
$ grep -rnE '\b(kotlinx\.browser|org\.w3c|kotlin\.js\.|js\(|external\s|Js(Any|String|Number|Boolean|Array|Export|Fun|Name)\b|unsafeCast|ExperimentalWasmJsInterop|window\.|document\.|localStorage|sessionStorage|navigator\.)' shared/src/commonMain
coincidencias: 0
```

## 2. Commits por fase

| Fase | Commits |
|---|---|
| Paso 0 · ¿es Compose? | `f4448a2` |
| Red de seguridad E2E | `a237031` (28 estados), `3143d41` (lecturas de los 25 gráficos con teclado), `625c70c` (esperar a la entrada escalonada), `5c2d7ea` (gestos del Cuaderno) |
| Fase 1 · auditoría | `a28c062` |
| Módulos y lint | `ae36d1d` (`:shared` + `:webApp`), `fa088bb` (ktlint, detekt y guarda), `4f9f72d` (formato), `9c9f67c` (informe) |
| Fase 2 · datos y presentación | `9d93e1d` (código muerto), `f81ac51` (data por dominio), `a2145f4` (presentation por feature), `f891822` (fuera el objeto `Presenters`), `bea4ad5` (platform por responsabilidad), `a7b2386` (la UI solo pinta modelos) |
| Fase 2 · pantallas | `58b536d` (`PanelViewModel`), `9ecb113` (gráficos), `9464fc3` (`*View` → `*Model`), `06d1ee8` (UI por pantallas y pestañas), `bcd87bc` (`NotebookViewModel` y vista del Cuaderno partida) |
| Fase 3 · cierre | `173b567` (líneas base de detekt 103 → 42), `89fe97b` (documentación) |
| Legibilidad, segunda pasada (tu «que el código no legible dé asco») | `bfed995` (datos del Cuaderno: nombres y `CuadernoLookup`), `21f20ea` (presentadores: nombres, `InBodyComparison`, `WeekSummary`), `334bb08` (números con nombre; detekt 42 → 9) y el commit de este informe |

Cada commit pasó `gradle check wasmJsBrowserDistribution` (tests, ktlint, detekt y guarda) y la caracterización E2E
frente a la build original. Al final, además, un clon limpio de la rama compila y pasa `check` con el comando
del CI (`gradle --no-daemon wasmJsNodeTest wasmJsBrowserDistribution check`).

## 3. Qué falló o no se tocó

**Nada se revirtió.** Dos pasos fallaron a la primera y se corrigieron antes del commit:
- detekt en el ViewModel del Cuaderno (demasiadas funciones): se separó `SyncedNotebook` (DECISIONES §17).
- La foto E2E durante la entrada escalonada no era determinista: se espera a que acabe (§18).

**No se tocó, a propósito**:
- **Bugs que ya estaban** (AUDITORIA §8), porque arreglarlos es un cambio funcional:
  1. Si se reedita un cambio del Cuaderno mientras se envía, la versión nueva se pierde
     (`CuadernoRepository.kt:71`, `drop(cambios.size)`).
  2. `deploy.yml`: el `exit 0` del bucle hace que `rm -f *.map` y `touch .nojekyll` no se ejecuten nunca, así que
     se publican los `.map`. No se edita el workflow sin tu permiso.
  3. IndexedDB da por hechas las escrituras en el `onsuccess` de la petición, no en el `oncomplete` de la
     transacción (`IndexedDb.kt`).
  4. La fuga de listeners `chart-clear` sí desapareció, como efecto del refactor de gráficos (DECISIONES §7).
- **Nombres del contrato en español** (`Dia.d`, `fcr`, `h7`, `Cuaderno`, `Bloque`…): son claves JSON. **Propuesta**:
  renombrarlos con `@SerialName` campo a campo, en una rama aparte y con los tests de contrato como red.
- **9 avisos de detekt en línea base** (eran 103 al montar detekt), todos de código anterior:
  - `CyclomaticComplexMethod` en `CuadernoRepository.sync` y `ReturnCount` en `PanelRepository.openWithSession`:
    tocan la cola offline y la sesión, donde está el bug 1; mejor partirlos al arreglarlo, con tests nuevos.
  - `LongParameterList` en `CuadernoEdits.saveBlock`: sus 6 parámetros son los campos de un bloque; agruparlos
    sería un tipo de una sola llamada.
  - `SwallowedException`/`TooGenericExceptionCaught` ×5: decodificar JSON y abrir IndexedDB se traducen a
    `LoadError` a propósito (el mensaje se guarda en `Corrupt.reason`).
  - `MatchingDeclarationName` en `Icons.kt` (el fichero agrupa el enum `Icon` y su dibujo).
- **ClaudeCoach** (otro repo, fuera de este encargo): `docs/sistema.md:141` dice «actualiza `Model.kt` en
  claudecoach-panel». Ahora son los `*Contract.kt` de `shared/.../data/panel/`; conviene cambiar esa línea al
  fusionar.
- **La ficha del Cuaderno no atrapa el foco** aunque es `aria-modal`. **Propuesta**: atrapar el foco (cambio
  funcional y de accesibilidad, a probar con VoiceOver).

**Diferencias invisibles aceptadas** (DOM idéntico en E2E):
- Volver a pulsar el rango ya elegido no redibuja los gráficos (DECISIONES §12).
- Si se sale de la ficha con el tabulador y se vuelve a pedir la misma, ya no se borra lo escrito (§16).

## 4. Riesgos en la web

Compose para Web (Beta) no aplica: no se ha añadido Compose. Los riesgos reales son estos:

| Riesgo | Detalle | Qué hacer |
|---|---|---|
| **Tamaño del Wasm** | 828 KB → 940 KB (+13,5 %); con gzip, 264 KB → 304 KB. Vienen de los `StateFlow`/`combine`/`stateIn` y de muchas clases pequeñas (`data class`, `sealed`) | Medir la carga en el iPhone con red móvil. Si molesta, la primera candidata es quitar `toString` y `copy` que no se usan |
| **Gradle 10** | detekt 1.23 usa APIs que Gradle 10 elimina (`ReportingExtension.file`, `Configuration.setVisible`); hoy son solo avisos | Pasar a detekt 2.x cuando sea estable (va en `refactor/migraciones`) |
| **El CI no pasa el lint** | `deploy.yml` ejecuta `wasmJsNodeTest wasmJsBrowserDistribution`, no `check`. No se edita sin permiso | Cambiar a `check wasmJsBrowserDistribution` en el workflow |
| **Foco y temporización** | Abrir y cerrar la ficha, cambiar de apartado o editar ahora pasa por el `StateFlow` (asíncrono) y no al momento | Cubierto por el E2E (también el foco). Revisarlo a mano en Safari (checklist) |
| Navegadores | Sin cambios: hace falta WebAssembly GC (Safari 18.2+, Chrome 119+) | — |

## 5. Migraciones

**No se ha hecho ninguna y `refactor/migraciones` no existe**: en esta rama no se cambió ninguna librería, y
migrar sin supervisión no era la opción conservadora. Lo único nuevo son herramientas de build (ktlint 14.2.0/1.8.0
y detekt 1.23.8, con sus hashes en `verification-metadata.xml`).

Las migraciones propuestas, en orden de valor:
1. `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel` (KMP, admite wasmJs): los ViewModels pasan a usar
   `viewModelScope`. Es una línea por ViewModel (DECISIONES §8).
2. detekt 2.x: compatible con Gradle 10.
3. `kotlinx-datetime`: sustituiría el calendario hecho a mano de `RecoveryCalendar.weekday`.
4. Compose Multiplatform para la UI. Es una reescritura de `ui/` con cambios visuales; solo tendría sentido si
   llega Android o iOS.

## 6. Interfaces de plataforma

Todo lo de la web está detrás de estos puertos de `shared`. Detalle en `ARCHITECTURE.md` → «Otras plataformas».

| Puerto | Web hoy | Android / iOS / escritorio necesitaría |
|---|---|---|
| `PanelApi`, `CuadernoApi` | fetch | Cliente HTTP (Ktor) |
| `Passkeys` | WebAuthn | Credential Manager / AuthenticationServices, con el dominio de la passkey (RP ID) asociado a la app (`assetlinks.json` / `apple-app-site-association`) |
| `SessionStore`, `CuadernoStore` | IndexedDB | Keystore/Keychain y una base local |
| `DeviceClock`, `DateLabels` | `Date`, `Intl` | Reloj y formato de fechas del sistema |
| ids nuevos (`() -> String`) | `crypto.randomUUID` | `UUID` |
| Conectividad | eventos `online`/`offline` | Monitor de red → `onAction(Reconnected)` |

A cada plataforma le faltaría un módulo de entrada (`main`, `Activity`, `App`), su UI pintando los mismos
`uiState` y el target en `shared/build.gradle.kts`. No hay que tocar nada de `shared`.

## 7. Staging

**No hay**: el único entorno es GitHub Pages de producción, que se publica desde `main`. No se ha creado
infraestructura ni se ha desplegado nada (DECISIONES §3).

Para probar la rama en local, sirve `build/dist/wasmJs/productionExecutable` tras `gradle wasmJsBrowserDistribution`
(por ejemplo, `npx --yes http-server build/dist/wasmJs/productionExecutable -p 8080`). Sin backend solo verás la
pantalla de acceso; para tener datos, `wrangler dev` como explica el README.

## 8. Checklist manual en el navegador

El E2E ya compara DOM, foco y peticiones con la build original. A mano queda lo que no ve:

1. **iPhone (Safari 18.2+), con sesión**: entra con Face ID; recarga y comprueba que entra sola con la sesión
   guardada; cierra sesión y vuelve a entrar.
2. **Pestañas**: Hoy, Carrera, Fuerza, Cuerpo y Cuaderno. Mira la animación de entrada, el scroll arriba al cambiar y
   los botones «ver carrera» y «ver cuaderno» de Hoy.
3. **Gráficos con el dedo**: arrastra en uno de cada pestaña (lectura y línea), suelta y toca fuera: la lectura se
   borra. Cambia el rango de Recuperación (14/28/56).
4. **Fuerza**: cambia de semana; abre y cierra la ficha de un ejercicio del e1RM.
5. **Cuaderno, uso**: marca casillas, despliega una descripción y cambia de apartado deslizando. En Recuperación,
   marca una opción y toca otro día del mes.
6. **Cuaderno, edición**: «Editar» → crea un bloque y un ejercicio; prueba a guardar con el nombre vacío (debe salir
   el error), mueve un bloque y borra un ejercicio con doble toque. Comprueba que el teclado de iOS no tapa la ficha
   y que, al cerrarla, el foco vuelve al botón que la abrió.
7. **Sin red** (modo avión): abre la app (Cuaderno con su copia), edita algo («Sin conexión · 1 cambio pendiente»),
   vuelve a activar la red y comprueba que se envía solo.
8. **Escritorio (Chrome)**: lo mismo con ratón y teclado: flechas en las pestañas del Cuaderno, Escape en la ficha
   y flechas, Inicio y Fin en un gráfico enfocado.
9. **Consola**: sin errores de CSP ni excepciones.

## 9. Despliegue a producción (lo haces tú)

`main` está en `26a580b`, que es ancestro de la rama, así que el merge es *fast-forward*. Un push a `main` dispara
«Desplegar panel» (`deploy.yml`): tests, build y publicación en GitHub Pages.
```bash
cd claudecoach-panel
git fetch origin
git checkout main && git pull --ff-only origin main
git merge --ff-only origin/refactor/arquitectura
gradle check wasmJsBrowserDistribution            # opcional: lo mismo que verificó cada commit
git push origin main                              # despliega
gh run watch "$(gh run list --workflow deploy.yml --limit 1 --json databaseId -q '.[0].databaseId')"
```
Si prefieres revisarlo antes, abre un PR de `refactor/arquitectura` a `main` y haz el merge desde GitHub.
Si algo va mal, en `main`: `git revert --no-edit 26a580b..HEAD && git push origin main` (vuelve a desplegar la
versión anterior con commits nuevos, sin reescribir historial).

## 10. Qué revisar primero

1. **`shared/.../feature/notebook/NotebookViewModel.kt` + `SyncedNotebook.kt`**: es donde más ha cambiado la forma
   del código (la ficha y su error ahora son estado). Con `NotebookViewModelTest` al lado.
2. **`webApp/.../ui/notebook/EditorSheet.kt` y `NotebookScreen.render`**: el orden «primero la ficha, luego la
   página» mantiene el foco como antes. Lee también DECISIONES §16.
3. **`PanelViewModel.kt` + `ui/panel/PanelScreen.renderReady`**: `revision` decide entre repintar todo o solo lo
   elegido (§11).
4. **`ui/chart/`**: motor SVG por capas; los ids de gradiente (`g<dibujo>-<color>`) y `stopReading` (§7).
5. **`Main.kt`**: la raíz de composición entera, en menos de 50 líneas.
6. **`ARCHITECTURE.md`**: si las convenciones te convencen, son las que seguirá el código nuevo.
