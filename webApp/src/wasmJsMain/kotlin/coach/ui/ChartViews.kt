package coach.ui

import coach.data.panel.Dia
import coach.presentation.ChartMath
import coach.presentation.es
import org.w3c.dom.HTMLElement

// Gráficos concretos del panel montados sobre el motor de Charts. Color fijo por entidad:
// carrera = c-run (tartán), fuerza = c-gym (cobalto), cuerpo y recuperación = c-body (turquesa).

/** Serie diaria: el dato de cada día (puntos o barras) y, encima, su media de 7 días. */
fun dailyChart(
    host: HTMLElement,
    days: List<Dia>,
    value: (Dia) -> Double?,
    label: String,
    unit: String,
    decimals: Int = 0,
    bars: Boolean = false,
    band: Pair<(Dia) -> Double?, (Dia) -> Double?>? = null,
    reference: Pair<Double, String>? = null,
    format: (Double) -> String = { it.es(decimals, unit) },
) {
    val raw = days.map(value)
    val avg = ChartMath.rollingMean(raw, window = 7, minPoints = 3)
    val withData = raw.filterNotNull()
    val series = if (bars) {
        listOf(Series(label, "c-body", raw, Mark.BARS), Series("Media 7 días", "c-ink", avg, Mark.LINE))
    } else {
        listOf(Series(label, "c-body", raw, Mark.DOTS), Series("Media 7 días", "c-body", avg, if (band != null) Mark.LINE else Mark.AREA))
    }
    Charts.mount(
        host,
        ChartSpec(
            label = "$label, últimos ${days.size} días",
            n = days.size,
            xLabel = { shortDayLabel(days[it].d) },
            series = series,
            decimals = decimals,
            band = band?.let { (lo, hi) -> days.map(lo) to days.map(hi) },
            reference = reference,
            readout = { i ->
                if (i == null) {
                    Readout(
                        "${days.size} días · ${withData.size} con dato",
                        listOfNotNull(
                            withData.takeIf { it.isNotEmpty() }?.let { "c-body" to "media ${format(it.average())}" },
                        ),
                    )
                } else {
                    val d = days[i]
                    Readout(
                        dayLabel(d.d),
                        listOfNotNull(
                            "c-body" to (raw[i]?.let(format) ?: "sin dato"),
                            avg[i]?.let { (if (bars) "c-ink" else null) to "7 d ${format(it)}" },
                            band?.let { (lo, hi) ->
                                val a = lo(d)
                                val b = hi(d)
                                if (a != null && b != null) null to "normal ${a.es(0)}-${b.es(0)}" else null
                            },
                        ),
                    )
                }
            },
            empty = "Aún no hay datos de ${label.lowercase()}",
        ),
    )
}

/** Mediciones sueltas (InBody, VO2max, eficiencia): línea con área y lectura por medición. */
fun pointsChart(host: HTMLElement, points: List<Pair<String, Double>>, cls: String, label: String, unit: String, decimals: Int = 1) {
    val values = points.map { it.second }
    Charts.mount(
        host,
        ChartSpec(
            label = label,
            n = points.size,
            xLabel = { shortDayLabel(points[it].first) },
            series = listOf(Series(label, cls, values, Mark.AREA, connect = true)),
            decimals = decimals,
            xTicks = 3,
            height = if (points.size <= 3) 120 else 150,
            readout = { i ->
                if (i == null) {
                    val first = values.firstOrNull()
                    val last = values.lastOrNull()
                    Readout(
                        "${points.size} mediciones",
                        listOfNotNull(
                            if (first != null && last != null) cls to "${first.es(decimals)} → ${last.es(decimals, unit)}" else null,
                        ),
                    )
                } else {
                    Readout(dayLabel(points[i].first), listOf(cls to values[i].es(decimals, unit)))
                }
            },
        ),
    )
}
