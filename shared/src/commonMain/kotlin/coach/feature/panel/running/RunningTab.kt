package coach.feature.panel.running

import coach.core.ui.chart.ChartModel
import coach.feature.panel.opinion.OpinionModel

/** Pestaña Carrera, ya calculada. */
data class RunningTab(
    val latestRun: OpinionModel?,
    val easyPace: EasyPaceModel?,
    val spikes: SpikesModel,
    /** null si el contrato no trae rendimiento (predicciones, VO2max, intensidad y eficiencia). */
    val performance: PerformanceModel?,
    val trackDays: String?,
    val weeks: ChartModel,
    val recentRuns: List<RecentRunRow>,
)

/** Rendimiento: predicciones, VO2max, reparto de intensidad y eficiencia, con sus gráficos. */
data class PerformanceModel(
    val predictions: PredictionsModel,
    val vo2: MetricModel,
    val vo2Chart: ChartModel,
    val intensity: IntensityModel?,
    val efficiency: EfficiencyModel,
    val efficiencyChart: ChartModel,
)
