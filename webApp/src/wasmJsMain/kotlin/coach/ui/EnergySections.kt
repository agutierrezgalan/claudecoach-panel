package coach.ui

import coach.feature.panel.energy.EnergyView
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

    legend(required("kcal-legend"), listOf("c-body" to "Garmin (reposo + activas)", "c-gym" to "Gimnasio sin reloj", "target" to "Plan"))
    required<HTMLElement>("kcal-plan-key").textContent = "Raya: kcal del plan ese día. Hoy va más claro porque el día aún no ha acabado."
    val days = v.days
    Charts.mount(
        required("ch-kcal"),
        ChartSpec(
            label = "Calorías gastadas por día, 14 días",
            n = days.size,
            xLabel = { shortDayLabel(days[it].date) },
            series = listOf(
                Series("Garmin", "c-body", days.map { it.parts.getOrNull(0) }, Mark.BARS),
                Series("Gimnasio sin reloj", "c-gym", days.map { it.parts.getOrNull(1) }, Mark.BARS),
            ),
            stacked = true,
            targets = days.map { it.plan },
            partial = days.indices.filter { days[it].partial }.toSet(),
            xTicks = 4,
            empty = "Aún no hay calorías de Garmin",
            readout = { i ->
                if (i == null) {
                    Readout("Media 7 días", listOf("c-body" to "${v.rows.getOrNull(1)?.value ?: "—"} kcal"))
                } else {
                    Readout(dayLabel(days[i].date), days[i].tip.map { null to it })
                }
            },
        ),
    )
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
