package coach.feature.notebook

import coach.data.notebook.Apartado
import coach.data.notebook.Cuaderno

/** El apartado Recuperación: qué se puede hacer hoy y el mes en curso, sin depender del reloj del navegador. */
object RecoveryCalendar {
    private val MONTHS = listOf(
        "enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre",
        "noviembre", "diciembre",
    )
    private const val EMPTIEST_FILL = 0.18
    private const val FILL_SPAN = 0.82
    private const val DENSE_FROM = 0.6
    private const val YEAR_MONTH = 7 // AAAA-MM
    private const val MONTH_PREFIX = 8 // AAAA-MM-

    /** [today] es AAAA-MM-DD; los días cuentan solo el mes de [today]. */
    fun options(cuaderno: Cuaderno, doneToday: Set<String>, today: String): List<RecoveryOption> {
        val thisMonth = cuaderno.recuperacion.filter { it.fecha.startsWith(today.take(YEAR_MONTH)) }
        return exercises(cuaderno).map { exercise ->
            RecoveryOption(
                id = exercise.id,
                name = exercise.nombre,
                isDoneToday = exercise.id in doneToday,
                daysThisMonth = thisMonth.count { exercise.id in it.hechos },
            )
        }
    }

    fun month(cuaderno: Cuaderno, today: String): RecoveryMonth {
        val (year, month, todayNumber) = today.split("-").map { it.toInt() }
        val exercises = exercises(cuaderno)
        val doneByDate = cuaderno.recuperacion.associate { it.fecha to it.hechos.toSet() }
        val monthPrefix = today.take(MONTH_PREFIX)
        val cells = (1..daysInMonth(year, month)).map { day ->
            val date = monthPrefix + day.toString().padStart(2, '0')
            val doneIds = doneByDate[date].orEmpty()
            val done = exercises.map { it.id in doneIds }
            val doneNames = exercises.filter { it.id in doneIds }.map { it.nombre }
            val ratio = if (done.isEmpty()) 0.0 else done.count { it }.toDouble() / done.size
            MonthCell(
                date = date,
                day = day,
                done = done,
                isToday = day == todayNumber,
                isFuture = day > todayNumber,
                label = "$day de ${MONTHS[month - 1]}: " + if (doneNames.isEmpty()) "nada" else doneNames.joinToString(", "),
                fill = (EMPTIEST_FILL + FILL_SPAN * ratio).takeIf { doneNames.isNotEmpty() },
                isDense = ratio >= DENSE_FROM,
            )
        }
        val title = MONTHS[month - 1].replaceFirstChar { it.uppercase() } + " $year"
        return RecoveryMonth(title, exercises.map { it.nombre }, weekday(monthPrefix + "01"), cells)
    }

    /** Día de la semana de una fecha AAAA-MM-DD (0 = lunes). */
    @Suppress("MagicNumber") // constantes del algoritmo civil de H. Hinnant
    fun weekday(iso: String): Int {
        val (isoYear, month, day) = iso.split("-").map { it.toInt() }
        // Días desde 1970-01-01, que fue jueves (3)
        val year = if (month <= 2) isoYear - 1 else isoYear
        val era = (if (year >= 0) year else year - 399) / 400
        val yearOfEra = year - era * 400
        val dayOfYear = (153 * (month + (if (month > 2) -3 else 9)) + 2) / 5 + day - 1
        val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
        val days = era * 146097 + dayOfEra - 719468
        return (days + 3).mod(7)
    }

    @Suppress("MagicNumber") // calendario gregoriano
    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    private fun exercises(cuaderno: Cuaderno) = cuaderno.apartados[Apartado.RECUPERACION].flatMap { it.ejercicios }
}
