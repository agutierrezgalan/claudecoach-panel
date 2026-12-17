package coach.feature.panel.strength

enum class MuscleStatus { LOW, OK, HIGH, NONE }

data class MuscleRow(
    val key: String,
    val name: String,
    val sets: Double,
    val targetLow: Double?,
    val targetHigh: Double?,
    val status: MuscleStatus,
)
