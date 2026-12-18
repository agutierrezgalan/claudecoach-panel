package coach.feature.panel.energy

import coach.core.format.es
import coach.core.format.shortDate
import coach.core.ui.DateLabels
import coach.core.ui.chart.ChartColor
import coach.core.ui.chart.ChartModel
import coach.core.ui.chart.ChartSeries
import coach.core.ui.chart.Mark
import coach.core.ui.chart.Readout
import coach.core.ui.chart.ReadoutItem
import coach.data.panel.DiaEnergia
import coach.data.panel.Energia
import kotlin.math.abs

/** Diferencia con el plan por debajo de la cual se dice «en línea» (las dos cifras son estimaciones). */
private const val BALANCE_NOISE_KCAL = 50.0

private fun breakdown(d: DiaEnergia): String =
    "Garmin ${d.garmin.es(0)}" + (d.gym?.takeIf { it > 0 }?.let { " + gimnasio ${it.es(0)}" }.orEmpty())

private fun dayTip(d: DiaEnergia, partial: Boolean): List<String> {
    if (d.total == null) return listOf("Sin datos de Garmin")
    return listOfNotNull(
        "Total ${d.total.es(0)} kcal" + (if (partial) " (hasta ahora)" else ""),
        "Garmin ${d.garmin.es(0)}" + (
            if (d.reposo != null && d.activas != null) {
                " (reposo ${d.reposo.es(0)} + activas ${d.activas.es(0)})"
            } else {
                ""
            }
            ),
        d.gym?.takeIf { it > 0 }?.let { "Gimnasio sin reloj +${it.es(0)}" },
        d.plan?.let { "Plan ${it.es(0)}" },
    )
}

/**
 * Pestaña Cuerpo, bloque de energía: gasto, plan y balance de cada día.
 *
 * Funciones puras: datos del contrato -> modelos de vista.
 */
object EnergyPresenter {
    fun energy(e: Energia, dates: DateLabels): EnergyModel? {
        if (e.dias.none { it.total != null } && e.hoy?.total == null) return null
        val hoy = e.hoy
        val m = e.media7d
        val balance = m.balance?.let { b ->
            when {
                abs(b) < BALANCE_NOISE_KCAL -> "en línea con el plan"
                b > 0 -> "si comes lo del plan, déficit de ~${b.es(0)} kcal/día"
                else -> "si comes lo del plan, superávit de ~${(-b).es(0)} kcal/día"
            }
        }
        val rows = listOf(
            EnergyRow(
                "Ayer",
                e.ayer?.total.es(0),
                e.ayer?.let {
                    breakdown(it) + it.plan?.let { p -> " · plan ${p.es(0)}" }.orEmpty()
                }.orEmpty(),
            ),
            EnergyRow(
                "Media 7 días",
                m.gasto.es(0),
                listOfNotNull(m.plan?.let { "Plan ${it.es(0)}" }, balance).joinToString(" · ")
                    .ifEmpty { "${m.dias} días con dato" },
            ),
        )
        val note = listOfNotNull(
            "Estimación (±20-30 %): calorías de Garmin + sesiones de Hevy que el reloj no grabó",
            e.met?.let { met -> e.peso?.kg?.let { kg -> "(MET ${met.es(1)} × ${kg.es(1)} kg)" } },
        ).joinToString(" ") + ". La dieta es de tu nutricionista: si ves una diferencia mantenida, coméntaselo."
        val sessions = e.sesiones.sortedByDescending { it.fecha }.map { s ->
            EnergySession(
                title = s.titulo ?: "Entreno",
                sub = shortDate(s.fecha) + s.minutos?.let { " · ${it.es(0)} min" }.orEmpty(),
                value = when {
                    s.reloj -> "Ya en Garmin"
                    s.kcal == null -> "—"
                    else -> "+${s.kcal.es(0)}"
                },
            )
        }
        return EnergyModel(
            today = hoy?.total.es(0),
            todaySub = hoy?.let { "Hasta ahora · " + breakdown(it) }.orEmpty(),
            rows = rows,
            note = note,
            chart = chart(days(e), weekAverage = m.gasto.es(0), dates),
            sessions = sessions,
        )
    }

    /** Un día del gráfico por día del contrato; hoy (o un día sin cerrar) va como parcial. */
    internal fun days(e: Energia): List<EnergyDay> = e.dias.map { d ->
        val isPartial = d.parcial || d.fecha == e.hoy?.fecha
        EnergyDay(
            date = d.fecha,
            parts = listOf(d.garmin ?: 0.0, d.gym ?: 0.0).takeIf { d.total != null } ?: emptyList(),
            plan = d.plan,
            partial = isPartial,
            tip = dayTip(d, isPartial),
        )
    }

    private fun chart(days: List<EnergyDay>, weekAverage: String, dates: DateLabels) = ChartModel(
        label = "Calorías gastadas por día, 14 días",
        xLabels = days.map { dates.shortDay(it.date) },
        series = listOf(
            ChartSeries("Garmin", ChartColor.BODY, days.map { it.parts.getOrNull(0) }, Mark.BARS),
            ChartSeries("Gimnasio sin reloj", ChartColor.GYM, days.map { it.parts.getOrNull(1) }, Mark.BARS),
        ),
        summary = Readout("Media 7 días", listOf(ReadoutItem(ChartColor.BODY, "$weekAverage kcal"))),
        readouts = days.map { day -> Readout(dates.day(day.date), day.tip.map { ReadoutItem(null, it) }) },
        isStacked = true,
        targets = days.map { it.plan },
        partial = days.indices.filter { days[it].partial }.toSet(),
        emptyText = "Aún no hay calorías de Garmin",
    )
}
