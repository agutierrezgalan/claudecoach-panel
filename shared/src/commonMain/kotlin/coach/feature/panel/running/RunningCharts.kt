package coach.feature.panel.running

import coach.core.format.es
import coach.core.format.weekLabel
import coach.core.ui.DateLabels
import coach.core.ui.chart.ChartColor
import coach.core.ui.chart.ChartModel
import coach.core.ui.chart.ChartSeries
import coach.core.ui.chart.Mark
import coach.core.ui.chart.Readout
import coach.core.ui.chart.ReadoutItem
import coach.core.ui.chart.TrendCharts
import coach.data.panel.Eficiencia
import coach.data.panel.SemanaCarrera
import coach.data.panel.Vo2max

/** Gráficos de la pestaña Carrera: km por semana, VO2max y eficiencia. */
object RunningCharts {
    private const val WEEKS_HEIGHT = 190

    /** Km por semana; la semana en curso, más clara. Resumen: media y máximo de las semanas acabadas. */
    fun weeks(weeks: List<SemanaCarrera>, currentWeek: String): ChartModel {
        val current = weeks.indexOfFirst { it.semana == currentWeek }
        val finished = weeks.filterIndexed { index, _ -> index != current }.filter { it.km > 0 }
        return ChartModel(
            label = "Km de carrera por semana",
            xLabels = weeks.map { weekLabel(it.semana) },
            series = listOf(ChartSeries("Km", ChartColor.RUN, weeks.map { it.km }, Mark.BARS)),
            summary = Readout(
                "${weeks.size} semanas",
                listOfNotNull(
                    finished.takeIf { it.isNotEmpty() }
                        ?.let { ReadoutItem(ChartColor.RUN, "media ${it.map { week -> week.km }.average().es(1, " km")}") },
                    finished.maxByOrNull { it.km }?.let { ReadoutItem(null, "máx. ${it.km.es(1)}") },
                ),
            ),
            readouts = weeks.mapIndexed { index, week ->
                Readout(
                    weekLabel(week.semana) + if (index == current) " · en curso" else "",
                    listOfNotNull(
                        ReadoutItem(ChartColor.RUN, week.km.es(1, " km")),
                        ReadoutItem(null, "${week.salidas} salidas"),
                        week.ritmo?.let { ReadoutItem(null, "$it /km") },
                        week.larga.takeIf { it > 0 }?.let { ReadoutItem(null, "larga ${it.es(1)}") },
                    ),
                )
            },
            partial = if (current >= 0) setOf(current) else emptySet(),
            height = WEEKS_HEIGHT,
            xTicks = weeks.size,
            emptyText = "Sin carreras registradas",
        )
    }

    fun vo2(vo2: Vo2max, dates: DateLabels): ChartModel =
        TrendCharts.points(vo2.serie.map { it.fecha to it.valor }, ChartColor.RUN, "VO2max de Garmin, últimos 180 días", "", dates)

    fun efficiency(efficiency: Eficiencia, dates: DateLabels): ChartModel = TrendCharts.points(
        efficiency.serie.map { it.fecha to it.ef },
        ChartColor.RUN,
        "Eficiencia por rodaje suave, 56 días",
        "",
        dates,
        decimals = 2,
    )
}
