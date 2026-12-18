package coach.feature.panel.body

import coach.core.ui.Tone
import coach.core.ui.chart.ChartModel

data class TileModel(val label: String, val value: String, val unit: String, val sub: String?, val tone: Tone?)

/** Un valor con su cambio frente a la medición anterior (delta vacío si no hay con qué comparar). */
data class StatDelta(val label: String, val value: String, val delta: String, val tone: Tone)

data class CompositionModel(
    val title: String,
    val phase: String?,
    val stats: List<StatDelta>,
    val segments: List<StatDelta>,
    val rate: String?,
    /** Masa muscular por medición (solo las del mismo equipo que la última). */
    val muscleChart: ChartModel,
    val fatChart: ChartModel,
    val note: String?,
    val seriesNote: String?,
)

data class NutritionRow(
    val type: String,
    val kcal: String,
    val proteinPerKg: String,
    val carbsPerKg: String,
    val fat: String,
    val proteinTone: Tone,
)

data class NutritionModel(val rows: List<NutritionRow>, val week: String?, val note: String)

/** Recuperación diaria: HRV, sueño, FC en reposo y peso en los días elegidos, y la tabla de todos los días. */
data class RecoveryModel(
    val hrv: ChartModel,
    val sleep: ChartModel,
    val restingHeartRate: ChartModel,
    val weight: ChartModel,
    /** Del día más nuevo al más viejo. */
    val table: List<DailyRow>,
)

/** Una fila de la tabla diaria, ya con su formato. */
data class DailyRow(
    val day: String,
    val sleep: String,
    val hrv: String,
    val restingHeartRate: String,
    val weight: String,
    val km: String,
    val gym: String,
)
