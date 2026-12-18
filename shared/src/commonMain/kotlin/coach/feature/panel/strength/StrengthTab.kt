package coach.feature.panel.strength

import coach.feature.panel.opinion.OpinionModel

/** Pestaña Fuerza, ya calculada para la semana elegida. */
data class StrengthTab(
    val latestSession: OpinionModel?,
    val review: ReviewModel?,
    val weekOptions: List<WeekOption>,
    /** Valor del selector («» si la semana pedida ya no está). */
    val shownWeek: String,
    val muscles: List<MuscleRow>,
    /** Ejercicios de Hevy sin músculo asignado. */
    val unmapped: List<String>,
    val e1rm: List<E1rmRow>,
)
