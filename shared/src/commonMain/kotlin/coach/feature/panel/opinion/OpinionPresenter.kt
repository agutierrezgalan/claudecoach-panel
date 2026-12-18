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
    fun opinion(opinion: Opinion, dates: DateLabels): OpinionModel {
        val (tone, label) = when (opinion.tono) {
            "bien" -> Tone.GOOD to "Bien"
            "ojo" -> Tone.WARN to "Ojo"
            "mal" -> Tone.BAD to "A revisar"
            else -> Tone.MUTED to "Opinión"
        }
        return OpinionModel(
            meta = listOf(
                if (opinion.tipo == "carrera") "Carrera" else "Fuerza",
                dates.day(opinion.fecha.take(ISO_DATE_LENGTH)),
                opinion.fecha.substringAfter('T', "").take(HOUR_MINUTE_LENGTH),
            ).filter { it.isNotEmpty() }.joinToString(" · "),
            title = opinion.titulo,
            verdict = opinion.veredicto,
            tone = tone,
            toneLabel = label,
            points = opinion.puntos,
            warnings = opinion.ojo,
        )
    }

    /** La más reciente (de un tipo, si se pide). */
    fun latestOpinion(opinions: List<Opinion>, dates: DateLabels, tipo: String? = null): OpinionModel? =
        opinions.filter { tipo == null || it.tipo == tipo }.maxByOrNull { it.fecha }?.let { opinion(it, dates) }

    private const val ISO_DATE_LENGTH = 10
    private const val HOUR_MINUTE_LENGTH = 5
}
