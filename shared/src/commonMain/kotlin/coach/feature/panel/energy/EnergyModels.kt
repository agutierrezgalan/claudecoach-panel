package coach.feature.panel.energy

import coach.core.ui.chart.ChartModel

/** Fila con etiqueta, cifra en kcal y detalle. */
data class EnergyRow(val label: String, val value: String, val sub: String)

/** Un día del gráfico: tramos apilados (Garmin, gimnasio sin reloj), plan de dieta y tooltip. */
data class EnergyDay(val date: String, val parts: List<Double>, val plan: Double?, val isPartial: Boolean, val tip: List<String>)

data class EnergySession(val title: String, val sub: String, val value: String)

data class EnergyModel(
    val today: String,
    val todaySub: String,
    val rows: List<EnergyRow>,
    val note: String,
    /** Gasto de cada día de las 2 últimas semanas, apilado por fuente, con la raya del plan. */
    val chart: ChartModel,
    val sessions: List<EnergySession>,
)
