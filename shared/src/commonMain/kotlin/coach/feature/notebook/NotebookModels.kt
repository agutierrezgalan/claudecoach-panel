package coach.feature.notebook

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
data class MonthModel(val titulo: String, val offset: Int, val cells: List<MonthCell>)
