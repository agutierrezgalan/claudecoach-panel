# DECISIONES

## 1. Parar en el Paso 0 (el frontend no es Compose)
- **Qué**: no refactorizar. Solo se documenta en `INFORME.md`.
- **Por qué**: el panel es Kotlin/Wasm con DOM/SVG a mano (`kotlinx-browser`), sin Compose. La regla de
  parada del Paso 0 existe porque el plan presupone Compose canvas. Este caso (UI en el DOM) es equivalente a
  Compose HTML a efectos de esa regla, y cualquier migración a Compose sería una reescritura con cambios
  visuales (contra la regla 1) y con librerías nuevas (contra la regla 6).
- **Alternativas descartadas**: (a) migrar a Compose canvas sin supervisión: reescribe la UI, cambia el
  aspecto y abre la CSP; (b) hacer un refactor «a medida» sin Compose: se sale del encargo y de sus reglas,
  y sería un cambio grande sin aprobación en un repo público. Queda propuesto como opción 1 en `INFORME.md`.

## 2. Base y rama
- **Qué**: `refactor/arquitectura` sale de `claude/wizardly-einstein-trer9p` (26a580b, que va un commit por
  delante de `main` con la pestaña Cuaderno). Se sube a esa rama y también a la rama de la sesión.
- **Por qué**: es el código más reciente. Partir de `main` dejaría fuera la pestaña Cuaderno. Después `main` avanzó
  hasta `26a580b`, así que ahora la rama se puede fusionar con *fast-forward*.
- **Alternativa**: partir de `main` (12d7ac6).

## 3. Sin despliegue
- **Qué**: no se despliega nada. El despliegue a producción queda en INFORME.md para que lo haga el usuario.
- **Por qué**: no hay entorno de staging ni de preview, solo GitHub Pages de producción desde `main`. No se debe
  crear infraestructura (tampoco un segundo sitio de Pages) ni desplegar a producción.

## 4. Opción 1 elegida: refactor sin Compose
- **Qué**: el usuario eligió la opción 1 («que el código no legible te dé asco… incluidos los composables»).
  Como no hay Compose, «composables» se interpreta como **las funciones de vista DOM** (`ui/`). Tienen que leerse
  como composables: pequeñas, con nombre, sin estado propio y con una sola responsabilidad.
- **Alternativa**: migrar a Compose. Descartada: el usuario eligió la opción 1, que excluye Compose.

## 5. Caracterización con Playwright fuera de Gradle
- **Qué**: `e2e/characterize.mjs` usa el Playwright del entorno (no se añade a `package.json` ni a Gradle) y
  guarda el DOM y las peticiones de 28 estados (43 al final: DECISIONES §18). Las salidas «doradas» no se versionan: se generan desde la base y
  se comparan con `diff -r --exclude='*.png'`.
- **Por qué**: la UI no tenía ningún test y el refactor no puede cambiar nada visible. El DOM serializado es más
  estricto que una captura (también fija aria-*, ids y textos). Los PNG solo informan, porque una animación
  hace variar uno de ellos entre pasadas.
- **Alternativas**: tests de navegador en Gradle (`wasmJsBrowserTest`), descartados porque necesitan Karma y
  dependencias npm nuevas en un lock que es obligatorio; versionar las salidas doradas, descartado porque son
  ~1,8 MB de HTML que cambian con cualquier fixture.

## 6. Los bugs que ya estaban no se corrigen en esta rama
- **Qué**: la pérdida de una edición del cuaderno en vuelo, las líneas muertas de `deploy.yml` y las escrituras
  de IndexedDB en `onsuccess` quedan documentadas (AUDITORIA §8, INFORME), no arregladas. La fuga de listeners
  `chart-clear` desapareció como efecto del refactor de gráficos: ver §7.
- **Por qué**: regla 1, cero cambios funcionales. Arreglarlos cambia el comportamiento (aunque sea a mejor) y
  merece su propia revisión.

## 7. `chart-clear` (evento DOM) pasa a ser una función guardada
- **Qué**: cada gráfico montado guarda `stopReading`, la función que devuelve su último dibujo; `Charts.clearAll`
  la llama en los gráficos que se están leyendo. Antes, cada redibujado añadía otro listener `chart-clear` al mismo
  host y `clearAll` despachaba el evento a todos los `.chart.scrub` (`9ecb113`).
- **Por qué**: el evento propio era un canal de efectos escondido en el DOM. Con la función, quien limpia y quien
  dibuja se ven en el mismo fichero. Como efecto secundario desaparece la fuga de AUDITORIA §8.2: los listeners
  viejos solo tocaban SVG ya desmontado, así que no cambia nada visible (E2E idéntico, gráficos leídos con teclado).
- **Alternativa**: conservar el evento y quitar el listener anterior en cada dibujo. Era más código para el mismo
  resultado.

## 8. ViewModel sin la librería lifecycle
- **Qué**: `PanelViewModel` y `NotebookViewModel` son clases normales con un `CoroutineScope` inyectado
  (`MainScope()` en `Main.kt`, `backgroundScope` en los tests). Siguen la forma de Now in Android: un solo
  `uiState` con `combine` + `stateIn(WhileSubscribed(5_000))`, un `MutableStateFlow` privado actualizado con
  `update { copy }` y un único `onAction`.
- **Por qué**: la regla 6 prohíbe librerías nuevas en esta rama. En la web el ViewModel vive lo que vive la
  página, así que `viewModelScope` no aporta nada.
- **Alternativa**: `org.jetbrains.androidx.lifecycle:lifecycle-viewmodel` (KMP, admite wasmJs), propuesta para
  `refactor/migraciones`. Con ella, cambiar `scope` por `viewModelScope` es una línea por ViewModel.

## 9. Textos: constantes privadas, sin catálogo
- **Qué**: los textos de cada vista son `private const val` al principio de su fichero. Los textos que dependen de
  datos los producen los presentadores de `shared` (`Messages`, `NotebookPresenter.status`, …).
- **Por qué**: no hay Compose ni recursos de Compose, y la app solo está en español. Un objeto `Strings` global sería
  una indirección más sin traducciones que la justifiquen.
- **Alternativa**: Compose Resources (`strings.xml`), si algún día hay Compose o varios idiomas.

## 10. Contrato en español, código nuevo en inglés
- **Qué**: los tipos `@Serializable` (`Payload`, `Dia`, `Cuaderno`, `Bloque`, `Ejercicio`, `Edicion`…) conservan sus
  nombres. Lo escrito en este refactor (ViewModels, acciones, estados, modelos de presentación, vistas) va en inglés.
  Los textos de usuario y los comentarios siguen en español.
- **Por qué**: en kotlinx.serialization, sin `@SerialName` el nombre de la propiedad es la clave JSON (`Dia.d`, `fcr`,
  `h7`…). Renombrarlas obliga a poner `@SerialName` campo a campo en 45 tipos, con riesgo real de romper el contrato
  con ClaudeCoach a cambio de nada visible (regla 5).
- **Alternativa**: renombrado completo con `@SerialName`, propuesto en INFORME como trabajo aparte con los tests de
  contrato como red.

## 11. Repintado explícito en lugar de «salto por igualdad» genérico
- **Qué**: el plan decía «render por secciones con salto por igualdad (como la recomposición)». Se hizo más simple:
  `PanelUiState.Ready.revision` cambia solo con datos nuevos. Con la misma revisión, `DashboardView.renderChoice`
  repinta solo lo que eligió el usuario (semana de Fuerza, rango de Recuperación).
- **Por qué**: un diff genérico por secciones es un mini-framework de UI (regla 7). Hay exactamente dos elecciones
  del usuario, y se leen mejor con nombre.
- **Alternativa**: memoizar cada sección por igualdad de su modelo. Más general, pero más difícil de seguir.

## 12. Volver a pulsar el rango ya elegido no redibuja los gráficos
- **Qué**: antes, pulsar el rango de Recuperación que ya estaba elegido volvía a montar sus cuatro gráficos. Ahora
  el `StateFlow` no emite un estado igual y no se redibujan.
- **Por qué**: es consecuencia directa de §8. Los gráficos no se animan al montarse, así que el resultado es el
  mismo píxel a píxel: E2E idéntico, incluido el `aria-checked` del botón.
- **Alternativa**: forzar la emisión con un contador. Añadiría estado sin efecto visible.

## 13. `Passkeys.isSupported` en el puerto
- **Qué**: saber si el dispositivo tiene passkeys es una propiedad del puerto `Passkeys`; el ViewModel decide
  `LoadError.NoPasskeySupport` sin tipos del navegador.
- **Por qué**: antes, `Main` llamaba a `WebAuthnPasskeys.create()` y, sin passkeys, montaba un controlador
  especial (`PanelController.unavailable`). Ahora hay un solo camino: el ViewModel pregunta al puerto y empieza en
  `Failed(NoPasskeySupport)`. Android e iOS darán su propia respuesta con su implementación del puerto.

## 14. Renombrados internos
- **Qué**: los modelos de presentación pasan de `*View` a `*Model` (`HeaderView` → `HeaderModel`…), porque `View` es
  ahora la palabra de las vistas DOM. `ApiCall.PANEL` → `ApiCall.AUTHENTICATED`, porque también lo usan el
  Cuaderno y el cierre de sesión. Modelos del Cuaderno en inglés y booleanos con `is`
  (`hecho` → `isDone`, `seguido` → `isBackToBack`…).
- **Por qué**: nombres que dicen lo que son (convención de la fase 2). Ninguno es un contrato externo.

## 15. Lo que sigue siendo solo de la vista
- **Qué**: se quedan en la vista: qué ejercicios están desplegados y qué día del mes se lee (Cuaderno), la animación
  de entrada (`PageEntrance`), el borrado «armado» a la espera del segundo toque (`EditorSheet`), el foco y la escala
  de las barras de series por músculo (porcentajes CSS de `StrengthTabView`).
- **Por qué**: no cambian ningún dato ni sobreviven a la pantalla. Llevarlos al ViewModel lo llenaría de detalles
  del DOM. La fracción del progreso, el relleno de cada día y los textos «N días este mes» sí pasan a `shared`,
  porque son reglas.

## 16. La ficha de edición vive en el estado
- **Qué**: `NotebookUiState.editor` es la ficha abierta (bloque o ejercicio, sus campos al abrirla y el problema al
  guardar). `SaveBlock`/`SaveExercise` validan en el ViewModel: con un problema, la ficha sigue abierta y lo enseña;
  si no, se cierra y el cambio va a la copia local. La vista abre o cierra la ficha cuando `editor` cambia.
- **Por qué**: antes, `saveExercise` devolvía el error a la vista, que lo pintaba (un evento de vuelta). Ahora es
  estado y se puede probar sin navegador (`NotebookViewModelTest`).
- **Diferencia invisible aceptada**: la ficha es `aria-modal` pero no atrapa el foco. Si alguien sale de ella con
  el tabulador y vuelve a pedir *la misma* ficha sin haber guardado, antes se rellenaba otra vez y ahora conserva lo
  escrito, porque el estado es igual y no se emite. Para pedir una ficha distinta el comportamiento es el de antes.
  Atrapar el foco sería un cambio funcional y queda propuesto en el INFORME.

## 17. `SyncedNotebook` separado del ViewModel
- **Qué**: la copia local y la sincronización (abrir, sincronizar, casillas, recuperación, ediciones y avisos sin
  red) están en `SyncedNotebook`. El ViewModel suma lo que eligió el usuario y la ficha.
- **Por qué**: detekt (`TooManyFunctions`, `CyclomaticComplexMethod`) marcaba un ViewModel con dos trabajos. Son
  piezas con una sola razón para cambiar y se prueban juntas a través del ViewModel.
- **Alternativa**: subir los umbrales de detekt. Descartada: la regla era cero avisos nuevos.

## 18. Referencias E2E: golden-d y después golden-e
- **Qué**: la foto de cada estado espera a que acabe la entrada escalonada del Cuaderno (`625c70c`): sin esa espera,
  dos pasadas sobre el mismo código daban DOM distinto (clases de animación a medias). Antes de tocar el Cuaderno se
  añadió el escenario `cuaderno-gestos` (casillas, desplegar, flechas, ficha, error, borrado armado, mover y borrar).
  Por eso la referencia `golden-e` se generó desde la build **original** (`26a580b`), dos veces, con resultado igual.
- **Por qué**: cada paso tiene que compararse con el comportamiento de antes del refactor, no con el paso anterior.

## 19. Líneas base de detekt
- **Qué**: se regeneraron al final (103 → 42 entradas) sin ninguna nueva. Las 42 que quedan son deudas de antes del
  refactor (presentadores largos, `CuadernoEdits`, `IndexedDb`) y están en el INFORME.
- **Por qué**: las entradas de código que ya no existe ocultarían una regresión con el mismo nombre.
- **Después**: la segunda pasada de legibilidad las bajó a 9 (`bfed995`, `21f20ea`, `334bb08`), arreglando el
  código, no ampliando la base: cada regeneración se comparó entrada a entrada y solo hubo bajas o re-claves por
  renombrar un parámetro.

## 20. Números que son su propia definición
- **Qué**: los umbrales y códigos pasan a constantes con nombre (`STRONG_DROP_PCT`, `TOO_MANY_REQUESTS`,
  `MUSCLE_LOSS_KG`…). Donde el número *es* la definición (los pasos «redondos» 1-2-5 de un eje, las posiciones de
  una fecha ISO, la versión del contrato en `SUPPORTED_SCHEMA`) se deja la lista con nombre y un
  `@Suppress("MagicNumber") // motivo`, como ya hacía `RecoveryCalendar`.
- **Por qué**: `ISO_DAY_START = 8` y `ISO_DAY_END = 10` se leen peor que `ISO_DAY = 8 until 10`.
- **Alternativa**: configurar detekt para ignorar propiedades (`ignorePropertyDeclaration`). Descartada: dejaría
  pasar números sueltos en cualquier `val` nuevo; el `@Suppress` explica cada caso donde está.
