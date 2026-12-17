package coach.feature.panel.strength

import coach.core.format.grouped
import coach.core.format.shortDate
import coach.core.format.weekLabel
import coach.core.ui.Tone
import coach.data.panel.Revision
import coach.feature.panel.Presenters
import kotlin.math.abs
import kotlin.math.roundToInt

// Revisión semanal (números del código + texto del coach) -> modelo de vista. Funciones puras.

data class ChangeView(val exercise: String, val fromTo: String, val reason: String)

data class ReviewView(
    val week: String,
    val title: String,
    val tone: Tone,
    val toneLabel: String,
    val figures: List<Pair<String, String>>,
    val tonnageChange: String?,
    val records: List<String>,
    val good: List<String>,
    val changes: List<ChangeView>,
    val focus: List<String>,
    val nextWeek: String?,
)

fun Presenters.review(r: Revision): ReviewView {
    val (tone, label) = when (r.tono) {
        "bien" -> Tone.GOOD to "Bien"
        "ojo" -> Tone.WARN to "Ojo"
        "mal" -> Tone.BAD to "A revisar"
        else -> Tone.MUTED to "Revisión"
    }
    return ReviewView(
        week = "${weekLabel(r.semana)} · ${shortDate(r.desde)}–${shortDate(r.hasta)}",
        title = r.titulo,
        tone = tone,
        toneLabel = label,
        figures = listOf(
            "Sesiones" to "${r.sesiones.hechas}/${r.sesiones.plan}",
            "Series" to r.series.toString(),
            "Tonelaje (kg)" to r.tonelajeKg.grouped(),
        ),
        tonnageChange = tonnageChange(r.tonelajeKg, r.tonelajePrevKg),
        records = r.records,
        good = r.bien,
        changes = r.cambios.map { ChangeView(it.ejercicio, "${it.antes} → ${it.despues}", it.motivo) },
        focus = r.foco,
        nextWeek = if (r.descarga) "La semana que viene es de descarga" else null,
    )
}

/** Cambio de tonelaje frente a la semana anterior, en % entero con signo (sin semana anterior, nada). */
private fun tonnageChange(now: Int, prev: Int?): String? {
    if (prev == null || prev <= 0) return null
    val pct = ((now - prev) * 100.0 / prev).roundToInt()
    if (pct == 0) return "Mismo tonelaje que la semana anterior"
    return (if (pct > 0) "+" else "−") + abs(pct) + " % de tonelaje frente a la semana anterior"
}

/** La revisión más reciente (la que se enseña). */
fun Presenters.latestReview(revs: List<Revision>): ReviewView? = revs.maxByOrNull { it.semana }?.let { review(it) }
