package coach.feature.panel.opinion

import coach.core.ui.Tone

/** Opinión del coach sobre una sesión: tipo y fecha, veredicto con su tono, puntos y avisos. */
data class OpinionModel(
    /** «Fuerza · jue, 26 nov · 17:00» */
    val meta: String,
    val title: String,
    val verdict: String,
    val tone: Tone,
    val toneLabel: String,
    val points: List<String>,
    val warnings: List<String>,
)
