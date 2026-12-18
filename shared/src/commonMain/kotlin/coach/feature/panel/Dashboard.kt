package coach.feature.panel

import coach.feature.panel.body.BodyTab
import coach.feature.panel.energy.EnergyView
import coach.feature.panel.running.RunningTab
import coach.feature.panel.strength.StrengthTab
import coach.feature.panel.today.HeaderView
import coach.feature.panel.today.TodayTab

/** Todo lo que enseña el panel con datos, ya calculado y por pestañas: la plataforma solo lo pinta. */
data class Dashboard(
    val header: HeaderView,
    val today: TodayTab,
    /** Resumen en Hoy y gráfico en Cuerpo; null si no hay datos de gasto. */
    val energy: EnergyView?,
    val running: RunningTab,
    val strength: StrengthTab,
    val body: BodyTab,
)
