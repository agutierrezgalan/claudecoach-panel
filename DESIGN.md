---
name: ClaudeCoach · panel
description: «Dorsal y tartán». Un panel de corredor que responde en el primer vistazo del iPhone («¿cómo estoy hoy?») y se lee con el dedo.
colors:
  ground-dark: "#0b0d10"
  surface-dark: "#14171c"
  surface-2-dark: "#1c2026"
  line-dark: "#242930"
  text-dark: "#f2f4f6"
  text-2-dark: "#9aa3ae"
  ground-light: "#f2f0eb"
  surface-light: "#ffffff"
  text-light: "#0e0f11"
  text-2-light: "#5e636b"
  run-dark: "#ff5a1f"
  gym-dark: "#4d7cff"
  body-dark: "#16b5ab"
  run-light: "#e0480e"
  gym-light: "#2f5fe8"
  body-light: "#0b958c"
  level-verde: "#0e9f5e"
  level-amarillo: "#f5b400"
  level-rojo: "#e5322d"
  notebook-dark: "#d4ff3a"
  notebook-light: "#cdf733"
  notebook-text-light: "#4b6400"
typography:
  bib-word:
    fontFamily: "-apple-system, SF Pro Display, system-ui, sans-serif"
    fontSize: "88px (120px ancho)"
    fontWeight: 900
    fontStyle: italic
    letterSpacing: "-0.055em"
    textTransform: uppercase
  screen-title:
    fontSize: "52px (72px ancho)"
    fontWeight: 900
    fontStyle: italic
    textTransform: uppercase
  figure:
    fontSize: "34-76px"
    fontWeight: 850
    fontStyle: italic
    fontFeature: "tnum"
  kicker:
    fontSize: "12px"
    fontWeight: 750
    letterSpacing: "0.14em"
    textTransform: uppercase
  body:
    fontSize: "15-16px"
    fontWeight: 400
rounded:
  bar: "3px"
  card: "16px"
  bib: "20px"
  dock: "24px"
  pill: "999px"
---

# Design System: ClaudeCoach · panel

## Overview

**Dorsal y tartán.** El panel es de un corredor que además hace fuerza, y se nota: asfalto de madrugada (oscuro)
o papel de dorsal (claro), cifras de cronómetro enormes en cursiva gruesa y rótulos en mayúsculas espaciadas
como los de un dorsal. Es una herramienta (modo Operate) que se mira en el iPhone recién despierto o en la pista:
primero la cifra, luego el porqué, y todo se puede tocar para ver más.

Referencias consultadas (sin copiar ninguna): los diales de Whoop (puntuación grande y tendencia debajo), Nike Run
Club (tipografía atlética, una cifra por pantalla), Bevel/Athlytic (estado del día con su motivo) y las pistas de
atletismo (el tartán y sus calles son el motivo gráfico propio).

## Colors

### La placa del día (semáforo)
Verde, amarillo y rojo SOLO para la preparación de hoy: llenan el dorsal de Hoy y la pestaña Hoy activa. Nunca
para series, avisos ni decoración.

### Dominios (color por entidad)
- **Carrera = tartán** (`run`): el naranja rojizo de la pista. Km, ritmo, VO2max, eficiencia, intensidad (rampa del tartán).
- **Fuerza = cobalto** (`gym`): series, e1RM, gimnasio en el gasto.
- **Cuerpo = turquesa** (`body`): recuperación (HRV, sueño, FC en reposo), peso, composición, gasto de Garmin.

Validado con `dataviz/scripts/validate_palette.js` (todas las parejas, claro sobre #ffffff y oscuro sobre #14171c):
pasan luminosidad, croma, separación CVD (≥ 15) y contraste ≥ 3:1. Cada dominio da color a su pantalla
(franja del título, pestaña activa, foco).

### Neutros
Suelo (`ground`) bajo tarjetas (`surface`) con borde de 1 px (`line`); tinta (`text`, `text-2`, `text-3`).

**La regla del color que no va solo.** Bueno, aviso y malo llevan siempre icono SVG o palabra.

## Typography

Fuente del sistema (SF Pro), sin fuentes web (la CSP no las permite y no hacen falta).
- **Cifras**: 850-900, cursiva, −0,035 em, `tabular-nums`: la palabra del dorsal, los valores de las tarjetas,
  el ritmo de rodaje, las predicciones.
- **Títulos de pantalla**: 52 px (72 px en ancho), 900, cursiva, mayúsculas, con una franja de velocidad sesgada del
  color del dominio debajo.
- **Rótulos (kicker)**: 12 px, 750, mayúsculas, +0,14 em. Encabezan cada grupo y cada tarjeta.
- **Cuerpo**: 15-16 px; notas de método 13 px en `text-2`.

## Layout

Móvil primero: una columna con 14 px de margen y 26 px entre grupos. Desde 700 px, dashboard a 2 columnas
(máx. 1180 px): las señales de Hoy pasan a 3 columnas, la semana a 4 y los gráficos de recuperación a 2.
El dock de pestañas (5: Hoy, Carrera, Fuerza, Cuerpo, Cuaderno) flota abajo (24 px de radio) respetando el área segura; las pantallas reservan 108 px.

## Components

### El dorsal (Hoy)
Tarjeta del color del nivel con 4 imperdibles (agujeros del color del suelo), banda rayada arriba y el número de la
semana enorme al fondo (`data-num`). Dentro: fecha y sincronización, «Preparación de hoy», la palabra del nivel
(ROJO), qué hacer y una ficha por señal (rellena si está fuera de tu normalidad, con borde si no, discontinua sin dato).

### Tarjeta de cifra (KPI)
Rótulo + estado (icono y palabra) arriba; cifra grande con su unidad; minigráfico de 14 días (línea con franja de tu
normalidad, o barras con la raya del objetivo); una línea de detalle. Es un botón: lleva a su gráfico completo
(Cuerpo, Carrera o Fuerza) y lo resalta un instante. Las baldosas de la semana son la misma tarjeta en compacto.

### Gráficos
- Dibujados al ancho real del contenedor (el texto no escala) y redibujados al girar o al mostrarse su pestaña.
- **Lectura encima del gráfico**: sin tocar, resume (media, rango); al tocar o arrastrar con el dedo muestra el día y
  sus valores con su muestra de color. El dedo nunca la tapa. Ratón: al pasar. Teclado: flechas, Inicio, Fin, Esc.
- Series diarias: el dato de cada día (puntos o barras) y su **media de 7 días** encima; HRV con su franja de
  normalidad; sueño con la raya del objetivo. Rango de 14/28/56 días con un segmentado.
- Marcas finas: líneas de 2,4 px, barras de 3 px de radio arriba, 2 px de separación en las apiladas, punto final con
  anillo del color de la superficie, área con degradado del color de la serie. Un solo eje Y, a la derecha.
- Al seleccionar una barra, las demás bajan al 28 %; la semana o el día en curso van al 45 %.

### Predicciones
Marcadores de meta: tres tarjetas (5 km, 10 km, media) con franja de tartán arriba y el tiempo en cifra de crono.

### Progresión de fuerza
Fila por ejercicio (nombre, e1RM, minigráfico, cambio). Al tocarla se abre su gráfico semanal de e1RM.

### Cuaderno
Un cuaderno de entreno, no un panel: sin fechas ni cifras, papel con trama de puntos y un solo acento, el amarillo
fosforito (`--nb`, `#d4ff3a`; texto `--nb-text` en claro). Ese amarillo es solo del Cuaderno.
- **Sub-pestañas** en píldora (Calentamiento, Técnica de carrera, Recuperación) con tinta que se desliza; flechas del
  teclado. Cambiar de apartado entra desde el lado hacia el que vas.
- **Bloque** = tarjeta con su número enorme en cursiva. Los ejercicios del bloque se hacen de seguido: una línea
  une sus casillas (como las superseries de Hevy).
- **Ejercicio**: nombre, dosis y nota; al tocarlo se despliega la descripción. La casilla «hecho» tacha el nombre con
  un trazo de rotulador; se borra sola al día siguiente. Barra de progreso «N de M hechos».
- **Recuperación**: tres filas grandes (estiramientos, rodillo, calor) que se marcan cada día, y el calendario del mes
  con un punto amarillo cuya intensidad sube con lo que hiciste ese día; al tocar un día se lee qué fue.
- **Edición** (botón Editar/Listo): flechas para reordenar, lápiz para editar y botones para añadir. Se edita en una
  hoja inferior; borrar pide confirmación en dos pasos.
- **Sin conexión**: una línea de estado («Sin conexión · 1 cambio pendiente») y el resto de pestañas muestran «Sin red».
- **Movimiento**: entrada escalonada de tarjetas, rotulador al tachar, descripción que se despliega con
  `grid-template-rows`. Con «reducir movimiento» todo pasa a fundido y el tachado es instantáneo.

## Do's and Don'ts

### Do
- Abrir cada pantalla con su cifra (veredicto) y luego el porqué.
- Animar solo con ease-out `cubic-bezier(.23, 1, .32, 1)`, < 300 ms, respetando `prefers-reduced-motion`.
- Pintar los datos con `textContent` o atributos; estilos solo desde style.css (CSP).

### Don't
- No usar el color del nivel fuera del dorsal y la pestaña Hoy, ni el amarillo del Cuaderno fuera del Cuaderno.
- No reutilizar un color de dominio para otra entidad (el turquesa no es «bueno», es «cuerpo»).
- No usar emojis ni glifos como iconos: solo SVG de trazo.
- No mezclar dos escalas en un gráfico (dos ejes Y).
- No poner tooltips flotantes que tape el dedo: la lectura va encima del gráfico.
