package coach.core.ui.chart

import coach.core.format.es
import coach.core.ui.DateLabels

/** Gráficos de tendencia que se repiten: una serie diaria con su media de 7 días y mediciones sueltas. */
object TrendCharts {
    private const val ROLLING_DAYS = 7
    private const val ROLLING_MIN_POINTS = 3
    private const val POINTS_X_TICKS = 3
    private const val FEW_POINTS = 3
    private const val FEW_POINTS_HEIGHT = 120
    private const val POINTS_HEIGHT = 150

    /** Serie diaria: el dato de cada día (puntos o barras) y, encima, su media de 7 días. */
    @Suppress("LongParameterList") // opcionales con nombre: cada gráfico diario cambia solo lo suyo
    fun daily(
        dates: List<String>,
        values: List<Double?>,
        label: String,
        unit: String,
        dateLabels: DateLabels,
        decimals: Int = 0,
        isBars: Boolean = false,
        normalRange: ChartBand? = null,
        reference: ChartReference? = null,
        format: (Double) -> String = { it.es(decimals, unit) },
    ): ChartModel {
        val average = ChartMath.rollingMean(values, window = ROLLING_DAYS, minPoints = ROLLING_MIN_POINTS)
        val withData = values.filterNotNull()
        val series = if (isBars) {
            listOf(
                ChartSeries(label, ChartColor.BODY, values, Mark.BARS),
                ChartSeries("Media 7 días", ChartColor.INK, average, Mark.LINE),
            )
        } else {
            listOf(
                ChartSeries(label, ChartColor.BODY, values, Mark.DOTS),
                ChartSeries("Media 7 días", ChartColor.BODY, average, if (normalRange != null) Mark.LINE else Mark.AREA),
            )
        }
        val summary = Readout(
            "${dates.size} días · ${withData.size} con dato",
            listOfNotNull(withData.takeIf { it.isNotEmpty() }?.let { ReadoutItem(ChartColor.BODY, "media ${format(it.average())}") }),
        )
        val readouts = dates.indices.map { day ->
            Readout(
                dateLabels.day(dates[day]),
                listOfNotNull(
                    ReadoutItem(ChartColor.BODY, values[day]?.let(format) ?: "sin dato"),
                    average[day]?.let { ReadoutItem(if (isBars) ChartColor.INK else null, "7 d ${format(it)}") },
                    normalRange?.let { range -> normalRangeItem(range.lows[day], range.highs[day]) },
                ),
            )
        }
        return ChartModel(
            label = "$label, últimos ${dates.size} días",
            xLabels = dates.map(dateLabels::shortDay),
            series = series,
            summary = summary,
            readouts = readouts,
            decimals = decimals,
            band = normalRange,
            reference = reference,
            emptyText = "Aún no hay datos de ${label.lowercase()}",
        )
    }

    /** Mediciones sueltas (InBody, VO2max, eficiencia): línea con área y lectura por medición. */
    @Suppress("LongParameterList") // opcionales con nombre
    fun points(
        points: List<Pair<String, Double>>,
        color: ChartColor,
        label: String,
        unit: String,
        dateLabels: DateLabels,
        decimals: Int = 1,
    ): ChartModel {
        val values = points.map { it.second }
        val first = values.firstOrNull()
        val last = values.lastOrNull()
        return ChartModel(
            label = label,
            xLabels = points.map { dateLabels.shortDay(it.first) },
            series = listOf(ChartSeries(label, color, values, Mark.AREA, connectsGaps = true)),
            summary = Readout(
                "${points.size} mediciones",
                listOfNotNull(
                    if (first != null && last != null) ReadoutItem(color, "${first.es(decimals)} → ${last.es(decimals, unit)}") else null,
                ),
            ),
            readouts = points.map { (date, value) -> Readout(dateLabels.day(date), listOf(ReadoutItem(color, value.es(decimals, unit)))) },
            decimals = decimals,
            xTicks = POINTS_X_TICKS,
            height = if (points.size <= FEW_POINTS) FEW_POINTS_HEIGHT else POINTS_HEIGHT,
        )
    }

    private fun normalRangeItem(low: Double?, high: Double?): ReadoutItem? =
        if (low != null && high != null) ReadoutItem(null, "normal ${low.es(0)}-${high.es(0)}") else null
}
