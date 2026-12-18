package coach.feature.panel.today

import coach.feature.panel.opinion.OpinionModel
import coach.feature.panel.running.RunLinkModel

/** Pestaña Hoy, ya calculada. */
data class TodayTab(
    val readiness: ReadinessModel,
    val signalCards: List<KpiCard>,
    val weekTiles: List<KpiCard>,
    val latestSession: OpinionModel?,
    val alerts: List<AlertItem>,
    val runLink: RunLinkModel,
    val freshness: List<FreshnessRow>,
)
