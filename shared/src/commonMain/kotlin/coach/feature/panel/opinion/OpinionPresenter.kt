package coach.feature.panel.opinion

import coach.core.ui.DateLabels
import coach.core.ui.Tone
import coach.data.panel.Opinion

/**
 * Opinión del entrenador sobre cada sesión.
 *
 * Funciones puras: datos del contrato -> modelos de vista.
 */
object OpinionPresenter {
    fun opinion(o: Opinion, dates: DateLabels): OpinionModel {
        val (tone, label) = when (o.tono) {
            "bien" -> Tone.GOOD to "Bien"
            "ojo" -> Tone.WARN to "Ojo"
            "mal" -> Tone.BAD to "A revisar"
            else -> Tone.MUTED to "Opinión"
        }
        return OpinionModel(
            meta = listOf(
                if (o.tipo == "carrera") "Carrera" else "Fuerza",
                dates.day(o.fecha.take(ISO_DATE_LENGTH)),
                o.fecha.substringAfter('T', "").take(HOUR_MINUTE_LENGTH),
            ).filter { it.isNotEmpty() }.joinToString(" · "),
            title = o.titulo,
            verdict = o.veredicto,
            tone = tone,
            toneLabel = label,
            points = o.puntos,
            warnings = o.ojo,
        )
    }

    /** La más reciente (de un tipo, si se pide). */
    fun latestOpinion(ops: List<Opinion>, dates: DateLabels, tipo: String? = null): OpinionModel? =
        ops.filter { tipo == null || it.tipo == tipo }.maxByOrNull { it.fecha }?.let { opinion(it, dates) }

    private const val ISO_DATE_LENGTH = 10
    private const val HOUR_MINUTE_LENGTH = 5
}
