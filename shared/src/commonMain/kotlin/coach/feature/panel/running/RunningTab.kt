package coach.feature.panel.running

import coach.core.ui.chart.ChartModel
import coach.feature.panel.opinion.OpinionView

/** Pestaña Carrera, ya calculada. */
data class RunningTab(
    val latestRun: OpinionView?,
    val easyPace: EasyPaceView?,
    val spikes: SpikesView,
    /** null si el contrato no trae rendimiento (predicciones, VO2max, intensidad y eficiencia). */
    val performance: PerformanceView?,
    val trackDays: String?,
    val weeks: ChartModel,
    val recentRuns: List<RecentRunRow>,
)

/** Rendimiento: predicciones, VO2max, reparto de intensidad y eficiencia, con sus gráficos. */
data class PerformanceView(
    val predictions: PredictionsView,
    val vo2: MetricView,
    val vo2Chart: ChartModel,
    val intensity: IntensityView?,
    val efficiency: EfficiencyView,
    val efficiencyChart: ChartModel,
)
