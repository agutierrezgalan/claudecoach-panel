package coach.feature.panel.strength

import coach.core.ui.Tone
import coach.core.ui.chart.ChartModel

enum class MuscleStatus { LOW, OK, HIGH, NONE }

data class MuscleRow(
    val key: String,
    val name: String,
    val sets: Double,
    val targetLow: Double?,
    val targetHigh: Double?,
    val status: MuscleStatus,
)

// Revisión semanal (números del código + texto del coach) -> modelo de vista. Funciones puras.

data class ChangeModel(val exercise: String, val fromTo: String, val reason: String)

data class ReviewModel(
    val week: String,
    val title: String,
    val tone: Tone,
    val toneLabel: String,
    val figures: List<Pair<String, String>>,
    val tonnageChange: String?,
    val records: List<String>,
    val good: List<String>,
    val changes: List<ChangeModel>,
    val focus: List<String>,
    val nextWeek: String?,
)

/** Hacia dónde va una cifra. */
enum class Trend { UP, DOWN }

/** Un ejercicio con su e1RM reciente, último registro, tendencia de 8 semanas y gráfico de detalle. */
data class E1rmRow(
    val exercise: String,
    val summary: String,
    /** Mejor e1RM de cada semana (null = sin series esa semana). */
    val weekly: List<Double?>,
    val trend: Trend?,
    val change: String,
    val changeTone: Tone,
    val changeLabel: String,
    val chart: ChartModel,
)

/** Una semana del selector de Fuerza. */
data class WeekOption(val value: String, val label: String)
