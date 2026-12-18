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
import coach.data.panel.MediaEnergia
import coach.data.panel.SesionEnergia
import kotlin.math.abs

/** Diferencia con el plan por debajo de la cual se dice «en línea» (las dos cifras son estimaciones). */
private const val BALANCE_NOISE_KCAL = 50.0

private const val ESTIMATE_NOTE = "Estimación (±20-30 %): calorías de Garmin + sesiones de Hevy que el reloj no grabó"
private const val DIET_NOTE = ". La dieta es de tu nutricionista: si ves una diferencia mantenida, coméntaselo."

/**
 * Pestaña Cuerpo, bloque de energía: gasto, plan y balance de cada día.
 *
 * Funciones puras: datos del contrato -> modelos de vista.
 */
object EnergyPresenter {
    /** Null si no hay ni un día con gasto (ni siquiera hoy). */
    fun energy(energy: Energia, dates: DateLabels): EnergyModel? {
        if (energy.dias.none { it.total != null } && energy.hoy?.total == null) return null
        val today = energy.hoy
        return EnergyModel(
            today = today?.total.es(0),
            todaySub = today?.let { "Hasta ahora · " + breakdown(it) }.orEmpty(),
            rows = listOf(yesterdayRow(energy.ayer), weekRow(energy.media7d)),
            note = note(energy),
            chart = chart(days(energy), weekAverage = energy.media7d.gasto.es(0), dates),
            sessions = energy.sesiones.sortedByDescending { it.fecha }.map(::session),
        )
    }

    /** Un día del gráfico por día del contrato; hoy (o un día sin cerrar) va como parcial. */
    internal fun days(energy: Energia): List<EnergyDay> = energy.dias.map { day ->
        val isPartial = day.parcial || day.fecha == energy.hoy?.fecha
        EnergyDay(
            date = day.fecha,
            parts = listOf(day.garmin ?: 0.0, day.gym ?: 0.0).takeIf { day.total != null } ?: emptyList(),
            plan = day.plan,
            isPartial = isPartial,
            tip = dayTip(day, isPartial),
        )
    }

    private fun yesterdayRow(yesterday: DiaEnergia?) = EnergyRow(
        "Ayer",
        yesterday?.total.es(0),
        yesterday?.let { breakdown(it) + it.plan?.let { plan -> " · plan ${plan.es(0)}" }.orEmpty() }.orEmpty(),
    )

    private fun weekRow(average: MediaEnergia) = EnergyRow(
        "Media 7 días",
        average.gasto.es(0),
        listOfNotNull(average.plan?.let { "Plan ${it.es(0)}" }, average.balance?.let(::balance))
            .joinToString(" · ")
            .ifEmpty { "${average.dias} días con dato" },
    )

    /** Balance positivo = gastas más de lo que marca el plan. */
    private fun balance(kcal: Double): String = when {
        abs(kcal) < BALANCE_NOISE_KCAL -> "en línea con el plan"
        kcal > 0 -> "si comes lo del plan, déficit de ~${kcal.es(0)} kcal/día"
        else -> "si comes lo del plan, superávit de ~${(-kcal).es(0)} kcal/día"
    }

    private fun note(energy: Energia): String {
        val met = energy.met
        val kg = energy.peso?.kg
        val formula = if (met != null && kg != null) "(MET ${met.es(1)} × ${kg.es(1)} kg)" else null
        return listOfNotNull(ESTIMATE_NOTE, formula).joinToString(" ") + DIET_NOTE
    }

    private fun session(session: SesionEnergia) = EnergySession(
        title = session.titulo ?: "Entreno",
        sub = shortDate(session.fecha) + session.minutos?.let { " · ${it.es(0)} min" }.orEmpty(),
        value = when {
            session.reloj -> "Ya en Garmin"
            session.kcal == null -> "—"
            else -> "+${session.kcal.es(0)}"
        },
    )

    /** «Garmin 2100 + gimnasio 250». */
    private fun breakdown(day: DiaEnergia): String =
        "Garmin ${day.garmin.es(0)}" + day.gym?.takeIf { it > 0 }?.let { " + gimnasio ${it.es(0)}" }.orEmpty()

    private fun dayTip(day: DiaEnergia, isPartial: Boolean): List<String> {
        if (day.total == null) return listOf("Sin datos de Garmin")
        val split = if (day.reposo != null && day.activas != null) {
            " (reposo ${day.reposo.es(0)} + activas ${day.activas.es(0)})"
        } else {
            ""
        }
        return listOfNotNull(
            "Total ${day.total.es(0)} kcal" + if (isPartial) " (hasta ahora)" else "",
            "Garmin ${day.garmin.es(0)}$split",
            day.gym?.takeIf { it > 0 }?.let { "Gimnasio sin reloj +${it.es(0)}" },
            day.plan?.let { "Plan ${it.es(0)}" },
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
        partial = days.indices.filter { days[it].isPartial }.toSet(),
        emptyText = "Aún no hay calorías de Garmin",
    )
}
