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
