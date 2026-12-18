package coach.feature.notebook

/** Un ejercicio en la lista; lo vacío llega como null y no se pinta. */
data class ExerciseRow(
    val id: String,
    val name: String,
    val dose: String?,
    val note: String?,
    val description: String?,
    val isDone: Boolean,
)

/** Tarjeta de un bloque: su número visible (por posición) y si sus ejercicios van de seguido. */
data class BlockCard(
    val id: String,
    val number: String,
    val title: String,
    val isBackToBack: Boolean,
    val exercises: List<ExerciseRow>,
    val isFirst: Boolean,
    val isLast: Boolean,
)

/** Barra «N de M hechos» de las tarjetas. */
data class BlockProgress(val text: String, val done: Int, val total: Int) {
    /** Parte hecha de 0 a 1; null si no hay ejercicios. */
    val fraction: Double? get() = if (total == 0) null else done.toDouble() / total

    val isComplete: Boolean get() = total > 0 && done == total
}

/** Un bloque en el desplegable de la ficha de ejercicio: «1 · Movilidad». */
data class BlockChoice(val id: String, val label: String)

/** Una opción de recuperación para hoy y los días del mes en que se hizo. */
data class RecoveryOption(val id: String, val name: String, val isDoneToday: Boolean, val daysThisMonth: Int) {
    val daysLabel: String
        get() = when (daysThisMonth) {
            0 -> "Ningún día este mes"
            1 -> "1 día este mes"
            else -> "$daysThisMonth días este mes"
        }
}

/**
 * Un día del mes: qué opciones se hicieron, en el orden de las opciones.
 * [fill]: intensidad del relleno (null = nada hecho); [isDense]: tanto relleno que la tinta va oscura.
 */
data class MonthCell(
    val date: String,
    val day: Int,
    val done: List<Boolean>,
    val isToday: Boolean,
    val isFuture: Boolean,
    val label: String,
    val fill: Double?,
    val isDense: Boolean,
)

/** El mes en curso en rejilla de lunes a domingo, con la leyenda de opciones y los huecos antes del día 1. */
data class RecoveryMonth(val title: String, val legend: List<String>, val leadingBlanks: Int, val cells: List<MonthCell>)
