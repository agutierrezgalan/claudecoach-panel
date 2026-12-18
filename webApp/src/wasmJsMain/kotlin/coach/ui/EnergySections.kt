package coach.ui

import coach.feature.panel.energy.EnergyModel
import coach.ui.chart.Charts
import org.w3c.dom.HTMLElement

// Calorías gastadas: resumen en Hoy y gráfico de 14 días en Cuerpo.

fun renderEnergy(v: EnergyModel?) {
    required<HTMLElement>("kcal-card").setVisible(v != null)
    required<HTMLElement>("kcal-chart-card").setVisible(v != null)
    if (v == null) return
    val rows = required<HTMLElement>("kcal-rows")
    rows.clear()
    rows.add(listRow("Hoy", v.today, v.todaySub, unit = " kcal"))
    for (r in v.rows) rows.add(listRow(r.label, r.value, r.sub.ifEmpty { null }, unit = " kcal"))
    required<HTMLElement>("kcal-note").textContent = v.note

    legend(required("kcal-legend"), listOf("c-body" to "Garmin (reposo + activas)", "c-gym" to "Gimnasio sin reloj", "target" to "Plan"))
    required<HTMLElement>("kcal-plan-key").textContent = "Raya: kcal del plan ese día. Hoy va más claro porque el día aún no ha acabado."
    Charts.mount(required("ch-kcal"), v.chart)
    val host = required<HTMLElement>("kcal-sessions")
    host.clear()
    host.setVisible(v.sessions.isNotEmpty())
    if (v.sessions.isNotEmpty()) {
        host.add(
            table(
                listOf("Gimnasio · 7 días", "", "kcal extra"),
                v.sessions.map { listOf(it.title, it.sub, it.value) },
                setOf(2),
            ),
        )
    }
}
