package coach.feature.panel.opinion

import coach.core.ui.Tone
import coach.data.panel.Opinion
import coach.feature.panel.Presenters
// Opinión del coach tras cada entreno -> modelo de vista. Funciones puras.

data class OpinionView(
    val kind: String,
    val title: String,
    val date: String,
    val time: String,
    val verdict: String,
    val tone: Tone,
    val toneLabel: String,
    val points: List<String>,
    val warnings: List<String>,
)

fun Presenters.opinion(o: Opinion): OpinionView {
    val (tone, label) = when (o.tono) {
        "bien" -> Tone.GOOD to "Bien"
        "ojo" -> Tone.WARN to "Ojo"
        "mal" -> Tone.BAD to "A revisar"
        else -> Tone.MUTED to "Opinión"
    }
    return OpinionView(
        kind = if (o.tipo == "carrera") "Carrera" else "Fuerza",
        title = o.titulo,
        date = o.fecha.take(10),
        time = o.fecha.substringAfter('T', "").take(5),
        verdict = o.veredicto,
        tone = tone,
        toneLabel = label,
        points = o.puntos,
        warnings = o.ojo,
    )
}

/** La más reciente (de un tipo, si se pide). */
fun Presenters.latestOpinion(ops: List<Opinion>, tipo: String? = null): OpinionView? =
    ops.filter { tipo == null || it.tipo == tipo }.maxByOrNull { it.fecha }?.let { opinion(it) }
