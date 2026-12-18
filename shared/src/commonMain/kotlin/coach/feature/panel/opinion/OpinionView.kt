package coach.feature.panel.opinion

import coach.core.ui.Tone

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
