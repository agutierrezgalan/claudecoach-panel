# Superficie: panel (index.html) · modo Operate

Alcance: toda la app tras el login (la pantalla de passkey conserva su estructura y hereda el mundo).
Visitante: el atleta, a diario, en iPhone (390 px). Tarea: decidir el día y ver si progresa.
Restricciones: Kotlin/Wasm con DOM propio, CSP sin cambios (sin fuentes externas: pila del sistema), contrato v2.
Decisiones abiertas: ninguna. Sin roll de concept-seed (el lanzador de impeccable no se incluyó por seguridad).

## Direction contract
THESIS: Una pregunta por la mañana, ¿aprieto o recupero?, contestada en un vistazo y con su porqué. Rechaza el muro
de tarjetas iguales del dashboard deportivo: cuatro pestañas nativas (Hoy, Carrera, Fuerza, Cuerpo) y en cada una
primero el veredicto, después la evidencia.
OWN-WORLD: Código de color de los discos de competición (verde, azul, amarillo, naranja, rojo = nivel del día) que
inunda la cabecera de Hoy y tiñe el acento de toda la app; suelo pizarra frío (claro y oscuro), listas agrupadas
estilo iOS, cifras grandes en la sans del sistema, iconos SVG de trazo 2.
STORY: Entiende su nota y qué señal resta; ve si su carrera progresa por la suma de tres votos; toca cualquier
señal para leer el detalle; cambia de pestaña con el pulgar.
FIRST VIEWPORT: Cabecera a sangre del color del nivel: fecha y semana arriba, nota a 64 px con «/100», nivel y
consejo, y debajo la barra-presupuesto de 100 puntos; bajo la cabecera, la lista de señales; barra de pestañas fija
abajo con «Hoy» activa.
FORM: Presupuesto de 100 (barra segmentada: cada señal es un bloque de ancho = sus puntos máximos, relleno = los que
conserva) + votos de progresión. Posición 1 de mi lista. seed: none (unavailable)
FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
