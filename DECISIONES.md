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
- **Por qué**: es el código más reciente. Partir de `main` dejaría fuera la pestaña Cuaderno.
- **Alternativa**: partir de `main` (12d7ac6).

## 3. Sin despliegue
- **Qué**: no se despliega nada.
- **Por qué**: no hay entorno de staging ni de preview (solo GitHub Pages de producción desde `main`), no se
  debe crear infraestructura y no hay cambios de código.

## 4. Opción 1 elegida: refactor sin Compose
- **Qué**: el usuario eligió la opción 1 («que el código no legible te dé asco… incluidos los composables»).
  Como no hay Compose, «composables» se interpreta como **las funciones de vista DOM** (`ui/`). Tienen que leerse
  como composables: pequeñas, con nombre, sin estado propio y con una sola responsabilidad.
- **Alternativa**: migrar a Compose. Descartada: el usuario eligió la opción 1, que excluye Compose.

## 5. Caracterización con Playwright fuera de Gradle
- **Qué**: `e2e/characterize.mjs` usa el Playwright del entorno (no se añade a `package.json` ni a Gradle) y
  guarda el DOM y las peticiones de 28 estados. Las salidas «doradas» no se versionan: se generan desde la base y
  se comparan con `diff -r --exclude='*.png'`.
- **Por qué**: la UI no tenía ningún test y el refactor no puede cambiar nada visible. El DOM serializado es más
  estricto que una captura (también fija aria-*, ids y textos). Los PNG solo informan, porque una animación
  hace variar uno de ellos entre pasadas.
- **Alternativas**: tests de navegador en Gradle (`wasmJsBrowserTest`), descartados porque necesitan Karma y
  dependencias npm nuevas en un lock que es obligatorio; versionar las salidas doradas, descartado porque son
  ~1,8 MB de HTML que cambian con cualquier fixture.

## 6. Los bugs que ya estaban no se corrigen en esta rama
- **Qué**: la pérdida de una edición del cuaderno en vuelo, la fuga de listeners `chart-clear`, las líneas
  muertas de `deploy.yml` y las escrituras de IndexedDB en `onsuccess` quedan documentadas
  (AUDITORIA §8, INFORME), no arregladas.
- **Por qué**: regla 1, cero cambios funcionales. Arreglarlos cambia el comportamiento (aunque sea a mejor) y
  merece su propia revisión.
