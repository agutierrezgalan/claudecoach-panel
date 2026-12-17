package coach.feature.panel.energy

import coach.core.format.es
import coach.core.format.shortDate
import coach.data.panel.DiaEnergia
import coach.data.panel.Energia
import coach.feature.panel.Presenters
import kotlin.math.abs

/** Fila con etiqueta, cifra en kcal y detalle. */
data class EnergyRow(val label: String, val value: String, val sub: String)

/** Un día del gráfico: tramos apilados (Garmin, gimnasio sin reloj), plan de dieta y tooltip. */
data class EnergyDay(
    val date: String,
    val label: String,
    val parts: List<Double>,
    val plan: Double?,
    val partial: Boolean,
    val tip: List<String>,
)

data class EnergySession(val title: String, val sub: String, val value: String)

data class EnergyView(
    val today: String,
    val todaySub: String,
    val rows: List<EnergyRow>,
    val note: String,
    val days: List<EnergyDay>,
    val sessions: List<EnergySession>,
)

/** Diferencia con el plan por debajo de la cual se dice «en línea» (las dos cifras son estimaciones). */
private const val BALANCE_NOISE_KCAL = 50.0

fun Presenters.energy(e: Energia): EnergyView? {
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
    val days = e.dias.map { d ->
        EnergyDay(
            date = d.fecha,
            label = d.fecha.takeLast(2),
            parts = listOf(d.garmin ?: 0.0, d.gym ?: 0.0).takeIf { d.total != null } ?: emptyList(),
            plan = d.plan,
            partial = d.parcial || d.fecha == hoy?.fecha,
            tip = dayTip(d, d.parcial || d.fecha == hoy?.fecha),
        )
    }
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
    return EnergyView(
        today = hoy?.total.es(0),
        todaySub = hoy?.let { "Hasta ahora · " + breakdown(it) }.orEmpty(),
        rows = rows,
        note = note,
        days = days,
        sessions = sessions,
    )
}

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
