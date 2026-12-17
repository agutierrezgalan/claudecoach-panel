package coach.feature.notebook

import coach.data.notebook.Apartado
import coach.data.notebook.Cuaderno
/** Un ejercicio en la lista: lo vacío llega como null (no se pinta). */
data class ExerciseRow(
    val id: String,
    val nombre: String,
    val dosis: String?,
    val nota: String?,
    val descripcion: String?,
    val hecho: Boolean,
)

/** Tarjeta de un bloque: número visible (por posición), y si sus ejercicios van de seguido. */
data class BlockCard(
    val id: String,
    val numero: String,
    val titulo: String,
    val seguido: Boolean,
    val ejercicios: List<ExerciseRow>,
    val first: Boolean,
    val last: Boolean,
)

/** Una opción de recuperación para hoy, con los días del mes en que se hizo. */
data class RecoveryOption(val id: String, val nombre: String, val hecho: Boolean, val dias: Int)

/** Un día del mes: qué opciones se hicieron (en el orden de las opciones). */
data class MonthCell(
    val fecha: String,
    val dia: Int,
    val hechos: List<Boolean>,
    val hoy: Boolean,
    val futuro: Boolean,
    val etiqueta: String,
)

/** Mes en curso en rejilla de lunes a domingo; `offset` = huecos antes del día 1. */
data class MonthView(val titulo: String, val offset: Int, val cells: List<MonthCell>)

object NotebookPresenters {
    private val MESES = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre",
        "noviembre", "diciembre",
    )

    fun blocks(c: Cuaderno, a: Apartado, hechos: Set<String>): List<BlockCard> {
        val bloques = c.apartados[a]
        return bloques.mapIndexed { i, b ->
            BlockCard(
                id = b.id,
                numero = (i + 1).toString(),
                titulo = b.titulo,
                seguido = b.ejercicios.size > 1,
                ejercicios = b.ejercicios.map { e ->
                    ExerciseRow(
                        e.id,
                        e.nombre,
                        e.dosis?.takeIf { it.isNotBlank() },
                        e.notas.takeIf { it.isNotBlank() },
                        e.descripcion.takeIf { it.isNotBlank() },
                        e.id in hechos,
                    )
                },
                first = i == 0,
                last = i == bloques.lastIndex,
            )
        }
    }

    fun progress(cards: List<BlockCard>): String {
        val all = cards.flatMap { it.ejercicios }
        return "${all.count { it.hecho }} de ${all.size} hechos"
    }

    private fun options(c: Cuaderno) = c.apartados[Apartado.RECUPERACION].flatMap { it.ejercicios }

    fun recoveryToday(c: Cuaderno, hoyHechos: Set<String>, today: String): List<RecoveryOption> {
        val month = today.take(7)
        val days = c.recuperacion.filter { it.fecha.startsWith(month) }
        return options(c).map { e -> RecoveryOption(e.id, e.nombre, e.id in hoyHechos, days.count { e.id in it.hechos }) }
    }

    fun month(c: Cuaderno, today: String): MonthView {
        val (y, m, d) = today.split("-").map { it.toInt() }
        val opts = options(c)
        val byDay = c.recuperacion.associate { it.fecha to it.hechos.toSet() }
        val prefix = today.take(8)
        val cells = (1..daysInMonth(y, m)).map { day ->
            val fecha = prefix + day.toString().padStart(2, '0')
            val done = byDay[fecha].orEmpty()
            val names = opts.filter { it.id in done }.map { it.nombre }
            MonthCell(
                fecha = fecha,
                dia = day,
                hechos = opts.map { it.id in done },
                hoy = day == d,
                futuro = day > d,
                etiqueta = "$day de ${MESES[m - 1]}: " + if (names.isEmpty()) "nada" else names.joinToString(", "),
            )
        }
        return MonthView(MESES[m - 1].replaceFirstChar { it.uppercase() } + " $y", weekday(prefix + "01"), cells)
    }

    /** Línea de estado del cuaderno (sin red / cambios por enviar); null si todo está al día. */
    fun status(pendientes: Int, sinConexion: Boolean): String? {
        val cambios = if (pendientes == 1) "1 cambio" else "$pendientes cambios"
        return when {
            sinConexion && pendientes == 0 -> "Sin conexión · usando la copia de este móvil"
            sinConexion -> "Sin conexión · $cambios ${if (pendientes == 1) "pendiente" else "pendientes"}"
            pendientes > 0 -> "Guardando $cambios…"
            else -> null
        }
    }

    /** Día de la semana de una fecha AAAA-MM-DD (0 = lunes), sin depender del reloj del navegador. */
    fun weekday(iso: String): Int {
        val (y0, m, d) = iso.split("-").map { it.toInt() }
        // días desde 1970-01-01 (algoritmo civil de H. Hinnant); 1970-01-01 fue jueves (3)
        val y = if (m <= 2) y0 - 1 else y0
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        val days = era * 146097 + doe - 719468
        return (days + 3).mod(7)
    }

    fun daysInMonth(y: Int, m: Int): Int = when (m) {
        2 -> if ((y % 4 == 0 && y % 100 != 0) || y % 400 == 0) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
}
