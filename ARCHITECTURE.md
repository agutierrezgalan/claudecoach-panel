# Arquitectura del panel

Kotlin/Wasm **sin Compose**: la interfaz es el DOM de `index.html`, pintado desde Kotlin. La forma del código es la
de Now in Android y la app de KotlinConf: estado inmutable, acciones selladas, un ViewModel por pantalla y flujo
unidireccional. Lo único que es de la web está en `:webApp`; todo lo demás, en `:shared`, sin navegador.

## Módulos y dependencias

```
            ┌──────────────────────────── :webApp (wasmJs) ───────────────────────────┐
            │  Main.kt ── raíz de composición: elige implementaciones y conecta todo   │
            │  ui/       vistas DOM: pintan uiState y mandan onAction(...)              │
            │  platform/ implementaciones web de los puertos (IndexedDB, fetch, WebAuthn)│
            └───────────────┬─────────────────────────────────────┬──────────────────┘
                            │ usa                                  │ implementa
            ┌───────────────▼──────────── :shared (commonMain) ────▼──────────────────┐
            │  feature/  pantallas: UiState, Action, ViewModel y presentadores         │
            │  data/     contrato JSON, puertos (interfaces), repositorios y errores   │
            │  core/     Outcome, formato de números y tiempos, Tone, ChartModel       │
            └──────────────────────────────────────────────────────────────────────────┘
```

Dentro de cada módulo las dependencias solo van hacia abajo:

```
Main ─► ui ─► feature ─► data ─► core
Main ─► platform ─► data (implementa sus puertos)
```

- `ui` no conoce `platform`. Lo único que usa de él es `later` (un `setTimeout`) para las animaciones.
- `feature` no conoce `ui` ni `platform`; `data` no conoce `feature`.
- `commonMain` no puede usar APIs del navegador: lo comprueba `checkCommonMainIsPlatformFree`, que corre en
  `gradle check`.

## Paquetes

| Paquete | Qué hay |
|---|---|
| `shared · core` | `Outcome<T, E>`; `core.format` (números y duraciones en español); `core.ui` (`Tone`, `Messages`, `DateLabels`; `chart`: `ChartModel` y su geometría) |
| `shared · data` | `LoadError`, `ApiErrors`, `SessionStore`, `DeviceClock`, `DataLocation`; `data.panel` (contrato del panel, `PanelApi`, `Passkeys`, `PanelRepository`); `data.notebook` (contrato del Cuaderno, `CuadernoApi`, `CuadernoStore`, `CuadernoRepository`, reglas y ediciones) |
| `shared · feature.panel` | `PanelViewModel`, `PanelUiState`, `PanelAction`, `DashboardPresenter` y un subpaquete por pestaña (`today`, `running`, `strength`, `body`, `energy`, `opinion`) con sus modelos y su presentador; si un trozo de una pestaña tiene lógica propia, va aparte (`today/WeekSummary`, `body/InBodyComparison`) |
| `shared · feature.notebook` | `NotebookViewModel`, `NotebookUiState`, `NotebookAction`, `Editor`, `SyncedNotebook`, `NotebookPresenter`, `RecoveryCalendar` |
| `webApp · platform` | `storage` (IndexedDB), `network` (fetch y clientes HTTP), `auth` (WebAuthn), `device` (reloj, conectividad, fechas con `Intl`, service worker) |
| `webApp · ui` | `dom` (crear y cambiar elementos), `components` (piezas reutilizadas), `chart` (motor SVG), `panel` (pantalla, acceso, pestañas y una vista por pestaña), `notebook` |

## Convenciones

### Por pantalla: estado, acciones y ViewModel
- `XxxUiState`: inmutable (`data class` o `sealed interface`). Es todo lo que la vista necesita para pintar.
- `XxxAction`: `sealed interface` con un caso por gesto del usuario o aviso del dispositivo («vuelve la red»).
- `XxxViewModel`: un solo `val uiState: StateFlow<XxxUiState>`, hecho con `combine(...)` +
  `stateIn(scope, WhileSubscribed(5_000), inicial)`, y un solo `fun onAction(action)`. Su estado mutable son
  `MutableStateFlow` privados que se cambian con `update { it.copy(...) }`. No usa tipos de plataforma y recibe el
  `CoroutineScope` por el constructor.
- Los eventos son estado. Ejemplo: el error de un formulario es `editor.error`, y la ficha se cierra cuando `editor`
  vuelve a `null`. No hay `Channel` ni `SharedFlow`.

### Datos
- Flujo: vista → `onAction` → ViewModel → (caso de uso solo si tiene lógica propia, como `SyncedNotebook`) →
  repositorio → puerto (`PanelApi`, `CuadernoStore`…) → implementación de `platform`.
- Mapeo explícito: DTO `@Serializable` (`data`) → modelo de presentación (`feature`, lo hacen los presentadores) →
  DOM (`ui`).
- Los errores no cruzan capas como excepciones: `Outcome<T, LoadError>`. No hay `catch` vacíos y
  `CancellationException` siempre se relanza.
- Inyección por constructor. El único sitio que crea implementaciones es `Main.kt`: no hay service locators ni
  singletons con estado.

### Vistas (los «composables» de esta app)
- Una vista pinta un modelo y manda acciones. No decide reglas: lo que es una regla (un texto según un número, un
  umbral, un formato) está en un presentador de `shared` y tiene test.
- Funciones cortas, con nombre, de unas 80 líneas como mucho; ficheros de menos de 300.
- Datos siempre con `textContent` o atributos, nunca como HTML. Los elementos de `index.html` se piden con
  `required<T>(id)`; los nuevos, con `el`, `button`, `input`, `option` y `svg` (`ui/dom`).
- Textos de la interfaz: `private const val` al principio del fichero.
- Solo es de la vista lo que no cambia datos ni sobrevive a la pantalla: foco, animaciones, desplegados.
- Todo lo de `:webApp` es `internal`; la única declaración pública es `main()`.

### Estilo Kotlin
- Nombres que dicen lo que son. Booleanos con `is`, `has`, `can` o `should`. Nada de nombres de una letra salvo
  `it` y los índices.
- Un concepto por fichero, `val` antes que `var`, nunca `!!`. Las conversiones sin comprobar solo están en
  `platform`.
- Comentarios que dicen *por qué*, no *qué*. KDoc en lo que `shared` expone.
- El contrato JSON conserva sus nombres en español (son las claves). El código nuevo va en inglés y los textos de
  usuario en español (DECISIONES §10).

### Calidad
- TDD: primero el test (`shared/src/commonTest`), luego el código. Los tests corren en Node.
- `gradle check` pasa los tests, ktlint (estilo oficial, líneas de 140), detekt (cero avisos nuevos; hay una línea
  base de deudas anteriores) y la guarda de `commonMain`. Avisos = errores.
- Lo visible se fija con la caracterización E2E (`e2e/characterize.mjs`): DOM, foco y peticiones de 43 estados (14 escenarios)
  frente a la build anterior.

## Ejemplo completo: la feature Cuaderno

### 1. Contrato y datos (`shared · data.notebook`)
- `Cuaderno`, `Bloque`, `Ejercicio`: el JSON `cuaderno-v1`, tal cual lo manda el backend.
- Puertos: `CuadernoApi` (GET y PUT del backend) y `CuadernoStore` (copia local, cola y casillas).
- `CuadernoRepository` junta los dos: aplica cada cambio en local al momento, lo encola y lo envía al sincronizar.
  Devuelve `CuadernoSnapshot` (cuaderno, pendientes, sin conexión, casillas de hoy…).

### 2. Estado (`NotebookUiState.kt`, `Editor.kt`)
```kotlin
data class NotebookUiState(
    val content: NotebookContent = NotebookContent.Idle,   // Idle · Loading · Ready(snapshot, warning) · Failed(error)
    val section: Apartado = Apartado.CALENTAMIENTO,
    val isEditing: Boolean = false,
    val editor: Editor? = null,                           // ficha abierta (bloque o ejercicio) y su problema
)
```
`NotebookContent.Ready` también da lo que se pinta: `status`, `cards(section)`, `recoveryOptions` y
`recoveryMonth`, calculados por `NotebookPresenter` y `RecoveryCalendar`.

### 3. Acciones (`NotebookAction.kt`)
`Preload`, `Shown`, `Retry`, `Reconnected`, `SelectSection`, `ToggleEditing`, `ToggleDone`, `ToggleRecovery`,
`MoveBlock`, `MoveExercise` y, agrupadas en `EditorAction`, las de la ficha: `EditBlock`, `EditExercise`,
`SaveBlock`, `SaveExercise`, `DeleteEdited` y `CloseEditor`.

### 4. ViewModel (`NotebookViewModel.kt`)
```kotlin
class NotebookViewModel(repository: CuadernoRepository, scope: CoroutineScope, private val clock: DeviceClock, private val newId: () -> String) {
    private val notebook = SyncedNotebook(repository, scope)        // contenido: copia local + sincronización
    private val choices = MutableStateFlow(NotebookUiState())       // lo que eligió el usuario

    val uiState: StateFlow<NotebookUiState> = combine(notebook.content, choices) { content, choices -> choices.copy(content = content) }
        .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NotebookUiState())

    fun onAction(action: NotebookAction) {
        when (action) {
            NotebookAction.Shown -> notebook.refresh()
            is NotebookAction.SelectSection -> choices.update { it.copy(section = action.section) }
            is NotebookAction.ToggleDone -> notebook.toggleDone(action.exerciseId)
            // …
            is EditorAction -> onEditorAction(action)
        }
    }
}
```
Al guardar, el ViewModel valida con `CuadernoRules`. Con un problema, deja la ficha abierta con `editor.error`;
si no, cierra la ficha y manda la edición a `SyncedNotebook`, que la enseña al momento y luego sincroniza.

### 5. Vista (`webApp · ui/notebook`)
| Fichero | Qué pinta |
|---|---|
| `NotebookScreen` | Escucha `uiState`; decide si reconstruir o parchear; estado vacío, error y línea de estado |
| `SectionTabs` | Pestañas de apartado (clic y flechas) |
| `BlockList` + `ExerciseItems` | Progreso, tarjetas de bloque y filas de ejercicio (casilla, desplegable, herramientas) |
| `RecoveryPage` | Opciones de hoy y el mes |
| `EditorSheet` | La ficha: se abre, enseña el problema y se cierra según `editor` |
| `PageEntrance` | La entrada escalonada al construir la página |

```kotlin
private fun render(state: NotebookUiState) {
    val previous = shown
    shown = state
    if (state.section != previous.section) enterSection(previous.section, state.section)
    if (state.isEditing != previous.isEditing) showEditing(state.isEditing)
    sheet.render(state.editor)
    renderContent(state)
}
```

### 6. Raíz de composición (`Main.kt`)
```kotlin
val notebook = NotebookViewModel(
    CuadernoRepository(HttpCuadernoApi(), IndexedDbCuadernoStore(), sessions, BrowserClock), scope, BrowserClock, ::randomId,
)
PanelScreen(panel, NotebookScreen(notebook, scope), scope).bind()
Connectivity.onChange { isOnline -> if (isOnline) notebook.onAction(NotebookAction.Reconnected) }
```

### 7. Tests (`NotebookViewModelTest`)
El ViewModel corre en `backgroundScope` con falsos de los puertos (`FakeCuadernoApi`, `FakeCuadernoStore`,
`FakeClock`). Un colector mantiene vivo el `WhileSubscribed`, y cada gesto se procesa con `runCurrent()`
(`advanceUntilIdle` no espera al `backgroundScope`):
```kotlin
val viewModel = NotebookViewModel(repository, backgroundScope, clock) { "nuevo-${++ids}" }
backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
viewModel.onAction(NotebookAction.SaveExercise(ExerciseForm(" ", "", "", "", blockId)))
runCurrent()
assertEquals("Ponle un nombre.", viewModel.uiState.value.editor?.error)
```

### Para añadir una feature
1. Test del presentador y del ViewModel en `shared/src/commonTest/kotlin/coach/feature/<feature>/`.
2. Si hay datos nuevos: tipos del contrato y puerto en `data/<feature>`, y su implementación en `webApp/platform`.
3. `XxxUiState`, `XxxAction`, `XxxViewModel` y el presentador en `shared/.../feature/<feature>`.
4. Las vistas en `webApp/.../ui/<feature>`: una por pieza, todas `internal`.
5. Conectarlo en `Main.kt`.
6. `gradle check wasmJsBrowserDistribution` y la caracterización E2E.

## Otras plataformas

Para Android, iOS o escritorio hace falta un módulo de entrada (con su `main`, `Activity` o `App`), la interfaz
(Compose Multiplatform, por ejemplo, pintando los mismos `uiState`) y una implementación de cada puerto:

| Puerto (`shared`) | Web hoy (`webApp/platform`) | Qué haría falta en otra plataforma |
|---|---|---|
| `PanelApi`, `CuadernoApi` | `HttpPanelApi`, `HttpCuadernoApi` (fetch) | Cliente HTTP (Ktor) con las mismas cabeceras y rutas |
| `Passkeys` | `WebAuthnPasskeys` | Credential Manager (Android) o AuthenticationServices (iOS), con el dominio de la passkey asociado a la app |
| `SessionStore` | `IndexedDbSessionStore` | Keystore o Keychain |
| `CuadernoStore` | `IndexedDbCuadernoStore` | Base de datos o fichero local (SQLDelight, DataStore…) |
| `DeviceClock` | `BrowserClock` | `kotlinx-datetime` o el reloj del sistema |
| `DateLabels` | `IntlDateLabels` | Formato de fechas del sistema en español |
| `() -> String` (ids nuevos) | `randomId` (`crypto.randomUUID`) | `UUID` de la plataforma |
| Conectividad | `Connectivity` | Monitor de red del sistema; al volver, `onAction(Reconnected)` |

En `shared/build.gradle.kts` bastaría con añadir el target (`androidTarget()`, `iosArm64()`, `jvm()`): `commonMain`
no tiene nada del navegador. El service worker y la CSP son solo de la web.
