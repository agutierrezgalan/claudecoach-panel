---
name: ClaudeCoach · panel
description: Una pregunta por la mañana («¿cómo estoy hoy?») respondida en el primer vistazo del iPhone.
colors:
  ground: "#f2f4f7"
  surface: "#ffffff"
  surface-2: "#eef1f5"
  text: "#0f1720"
  text-2: "#5b6775"
  line: "#e1e6ec"
  grid: "#e9edf1"
  axis: "#c3cad3"
  series-1: "#257de0"
  series-2: "#f47230"
  good-text: "#0f7a3d"
  warn-text: "#8a5a00"
  bad-text: "#b42318"
  level-verde: "#157a4a"
  level-azul: "#1d5fc4"
  level-amarillo: "#8c6a00"
  level-naranja: "#b04a0c"
  level-rojo: "#b3261e"
  ground-dark: "#0a0e13"
  surface-dark: "#141a21"
  text-dark: "#e9eef3"
  text-2-dark: "#96a3b1"
typography:
  score:
    fontFamily: "-apple-system, BlinkMacSystemFont, SF Pro Text, system-ui, Segoe UI, Roboto, sans-serif"
    fontSize: "72px"
    fontWeight: 700
    lineHeight: 0.95
    letterSpacing: "-0.035em"
  headline:
    fontFamily: "-apple-system, BlinkMacSystemFont, SF Pro Text, system-ui, Segoe UI, Roboto, sans-serif"
    fontSize: "32px"
    fontWeight: 700
    lineHeight: 1.1
    letterSpacing: "-0.02em"
  title:
    fontFamily: "-apple-system, BlinkMacSystemFont, SF Pro Text, system-ui, Segoe UI, Roboto, sans-serif"
    fontSize: "22px"
    fontWeight: 650
    lineHeight: 1.2
  body:
    fontFamily: "-apple-system, BlinkMacSystemFont, SF Pro Text, system-ui, Segoe UI, Roboto, sans-serif"
    fontSize: "16px"
    fontWeight: 400
    lineHeight: 1.45
  label:
    fontFamily: "-apple-system, BlinkMacSystemFont, SF Pro Text, system-ui, Segoe UI, Roboto, sans-serif"
    fontSize: "13px"
    fontWeight: 400
    lineHeight: 1.4
    fontFeature: "tnum"
rounded:
  bar: "4px"
  group: "14px"
  hero: "22px"
  pill: "999px"
spacing:
  gutter: "16px"
  row: "12px"
  section: "28px"
components:
  hero:
    backgroundColor: "{colors.level-rojo}"
    textColor: "{colors.surface}"
    padding: "14px 20px 22px"
  list-group:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.text}"
    rounded: "{rounded.group}"
  tab-selected:
    textColor: "{colors.level-rojo}"
  pill:
    backgroundColor: "{colors.surface-2}"
    rounded: "{rounded.pill}"
---

# Design System: ClaudeCoach · panel

## Overview

**La placa del día.** El panel toma el código de color de los discos de competición (verde, azul, amarillo, naranja, rojo) y lo usa para una sola cosa: el nivel de preparación de hoy. Ese color inunda la cabecera de «Hoy» y es el acento de toda la app; el resto es un suelo pizarra frío con listas agrupadas al estilo iOS. Es una herramienta (modo Operate): se lee en el iPhone, a menudo recién despierto con poca luz o en la pista a pleno sol, así que manda la escaneabilidad sobre la expresión.

Cuatro pestañas nativas (Hoy, Carrera, Fuerza, Cuerpo). Cada pantalla abre con su veredicto y luego el porqué.

## Colors

### Primary
- **Color del nivel** (verde, azul, amarillo, naranja, rojo de los tokens `level-*`): cabecera de Hoy a sangre, pestaña activa, foco y enlaces. En oscuro el acento sube de luminosidad; la cabecera conserva el tono.

### Neutral
- **Suelo pizarra** (`ground`) bajo **tarjetas blancas** (`surface`); en oscuro, casi negro azulado con tarjetas grafito.
- **Tinta** (`text`) y **tinta secundaria** (`text-2`) para todo el texto; separadores (`line`) con sangría de 16 px.

### Series de datos
- **Serie 1 azul** (`series-1`) y **serie 2 naranja** (`series-2`): color fijo por entidad (forma física = azul, fatiga = naranja). Intensidad: azul (baja), ámbar `#f2a600` (umbral), rojo `#ec4647` (alta).

### Named Rules
**La regla de la placa única.** El color del nivel solo significa «cómo estás hoy». Nunca se usa para una serie ni para un estado de otra métrica.
**La regla del color que no va solo.** Bueno/aviso/malo llevan siempre icono SVG o texto («sube», «−25») además del color.

## Typography

Fuente del sistema (SF Pro en iPhone), sin fuentes web. Cifras tabulares en tablas, ejes y valores.

### Hierarchy
- **Nota** (72 px, 700, −0,035 em): solo la puntuación de Hoy, con «/100» a 22 px.
- **Titular de pantalla** (32 px, 700): Carrera, Fuerza, Cuerpo.
- **Título** (22 px, 650): nivel de Hoy y títulos de grupo (20 px).
- **Cuerpo** (16 px / 15 px en filas): etiquetas y explicación.
- **Etiqueta** (13 px): texto secundario de fila, notas de método, ejes (11 px).

## Layout

Columna única de 390 px pensada para iPhone, con márgenes de 16 px y como máximo 720 px de ancho (centrada en pantallas grandes, cabecera con esquinas inferiores de 22 px a partir de 752 px). Barra de pestañas fija abajo con el área segura; las pantallas reservan 84 px debajo. Grupos separados ~28 px, filas de 12 px de relleno vertical.

## Elevation & Depth

Plano. La profundidad la dan el tono (suelo vs tarjeta) y un borde de 1 px; la única translucidez es la barra de pestañas (desenfoque 20 px, saturación 180 %). Los tooltips de gráficos llevan una sombra suave para separarse del dato.

## Shapes

Esquinas de 14 px en grupos, 4 px en barras y extremos de datos, pastillas redondas. Sin bordes decorativos ni franjas laterales.

## Components

### Navigation
Barra inferior de 4 pestañas con icono SVG de trazo + nombre; la activa toma el color del nivel y engrosa el trazo. `:active` escala 0,94.

### Cards / Containers
Lista agrupada: tarjeta blanca, filas con etiqueta, subtítulo y valor a la derecha; separadores con sangría.

### Chips
Pastilla de estado junto al título de grupo: icono + palabra («Carga alta», «Estable»).

### Presupuesto de 100 (componente propio)
Barra en la cabecera: un tramo por señal (HRV 25, sueño 20, carga 20, FC reposo 15, body battery 10, piernas 10), ancho = sus puntos máximos, relleno blanco = puntos que conserva; tramo con contorno = sin dato. Entra con un barrido de 520 ms (ease-out) solo la primera vez; tocar un tramo muestra su señal. Debajo, «Qué resta hoy» ordena las señales por lo que restan, con un medidor fino.

### Gráficos
Líneas de 2 px, punto final con anillo del color de la superficie, etiqueta final directa, cruz + tooltip al tocar, un solo eje. Leyenda siempre con ≥2 series. Con más de 24 puntos solo se marca el último.

## Do's and Don'ts

### Do:
- Abrir cada pantalla con el veredicto (cifra o palabra) y luego el porqué.
- Animar solo con ease-out `cubic-bezier(.23, 1, .32, 1)` y por debajo de 300 ms (salvo el barrido del presupuesto), con `prefers-reduced-motion` respetado.
- Pintar los datos con `textContent` o atributos.

### Don't:
- No usar el color del nivel para series, avisos ni decoración.
- No usar emojis ni glifos como iconos: solo SVG de trazo 2.
- No poner hover que dependa del ratón sin `@media (hover: hover)`.
- No mezclar dos escalas en un gráfico (dos ejes Y).
