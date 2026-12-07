package coach.ui

import coach.presentation.EnergyView
import org.w3c.dom.HTMLElement

// Calorías gastadas: resumen en Hoy y gráfico de 14 días en Cuerpo.

fun renderEnergy(v: EnergyView?) {
    required<HTMLElement>("kcal-card").setVisible(v != null)
    required<HTMLElement>("kcal-chart-card").setVisible(v != null)
    if (v == null) return
    val rows = required<HTMLElement>("kcal-rows")
    rows.clear()
    rows.add(listRow("Hoy", v.today, v.todaySub, unit = " kcal"))
    for (r in v.rows) rows.add(listRow(r.label, r.value, r.sub.ifEmpty { null }, unit = " kcal"))
    required<HTMLElement>("kcal-note").textContent = v.note

    legend(required("kcal-legend"), listOf("k0" to "Garmin (reposo + activas)", "ks2" to "Gimnasio sin reloj"))
    required<HTMLElement>("kcal-plan-key").textContent = "Raya: kcal del plan ese día. Hoy va más claro porque el día aún no ha acabado."
    stackedChart(
        required("ch-kcal"),
        v.days.map { d -> Stack(d.label, d.parts, d.plan, d.partial, listOf(shortDayLabel(d.date)) + d.tip) },
        "Calorías gastadas por día, 14 días", "Aún no hay calorías de Garmin",
    )
    val host = required<HTMLElement>("kcal-sessions")
    host.clear()
    host.setVisible(v.sessions.isNotEmpty())
    if (v.sessions.isNotEmpty()) {
        host.add(table(listOf("Gimnasio · 7 días", "", "kcal extra"),
            v.sessions.map { listOf(it.title, it.sub, it.value) }, setOf(2)))
    }
}
