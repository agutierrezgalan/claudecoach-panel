package coach.feature.panel.today

import coach.feature.panel.opinion.OpinionView
import coach.feature.panel.running.RunLinkView

/** Pestaña Hoy, ya calculada. */
data class TodayTab(
    val readiness: ReadinessView,
    val signalCards: List<KpiCard>,
    val weekTiles: List<KpiCard>,
    val latestSession: OpinionView?,
    val alerts: List<AlertItem>,
    val runLink: RunLinkView,
    val freshness: List<FreshnessRow>,
)
