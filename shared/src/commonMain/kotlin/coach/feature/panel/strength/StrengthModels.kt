package coach.feature.panel.strength

import coach.core.ui.Tone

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

data class ChangeView(val exercise: String, val fromTo: String, val reason: String)

data class ReviewView(
    val week: String,
    val title: String,
    val tone: Tone,
    val toneLabel: String,
    val figures: List<Pair<String, String>>,
    val tonnageChange: String?,
    val records: List<String>,
    val good: List<String>,
    val changes: List<ChangeView>,
    val focus: List<String>,
    val nextWeek: String?,
)
