package coach.feature.panel.energy

/** Fila con etiqueta, cifra en kcal y detalle. */
data class EnergyRow(val label: String, val value: String, val sub: String)

/** Un día del gráfico: tramos apilados (Garmin, gimnasio sin reloj), plan de dieta y tooltip. */
data class EnergyDay(
    val date: String,
    val label: String,
    val parts: List<Double>,
    val plan: Double?,
    val partial: Boolean,
    val tip: List<String>,
)

data class EnergySession(val title: String, val sub: String, val value: String)

data class EnergyView(
    val today: String,
    val todaySub: String,
    val rows: List<EnergyRow>,
    val note: String,
    val days: List<EnergyDay>,
    val sessions: List<EnergySession>,
)
