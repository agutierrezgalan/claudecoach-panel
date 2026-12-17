package coach.feature.panel.body

import coach.core.ui.Tone

data class TileView(val label: String, val value: String, val unit: String, val sub: String?, val tone: Tone?)

/** Un valor con su cambio frente a la medición anterior (delta vacío si no hay con qué comparar). */
data class StatDelta(val label: String, val value: String, val delta: String, val tone: Tone)

data class CompositionView(
    val title: String,
    val phase: String?,
    val stats: List<StatDelta>,
    val segments: List<StatDelta>,
    val rate: String?,
    val muscleSeries: List<Pair<String, Double>>,
    val fatSeries: List<Pair<String, Double>>,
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

data class NutritionView(val rows: List<NutritionRow>, val week: String?, val note: String)
