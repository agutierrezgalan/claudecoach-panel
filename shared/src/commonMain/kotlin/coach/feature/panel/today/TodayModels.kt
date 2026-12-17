package coach.feature.panel.today

import coach.core.ui.Tone
import coach.data.panel.Nivel

enum class SignalState { OK, ALERT, MISSING }

data class SignalRow(val key: String, val label: String, val state: SignalState, val detail: String)

/** Semáforo del día: la palabra del nivel, qué hacer y cada señal frente a tu normalidad. */
data class ReadinessView(
    val nivel: Nivel?,
    val word: String,
    val title: String,
    val advice: String,
    val signals: List<SignalRow>,
    val notices: List<String>,
)

data class AlertItem(val text: String, val tone: Tone)
