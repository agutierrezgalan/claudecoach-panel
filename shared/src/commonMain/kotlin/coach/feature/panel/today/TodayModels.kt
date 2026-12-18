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

/** Tarjeta de cifra con su tendencia: valor grande, estado (icono + palabra), detalle y minigráfico. */
data class KpiCard(
    val key: String,
    val label: String,
    val value: String,
    val unit: String,
    val state: String?,
    val tone: Tone,
    val caption: String,
    /** Valores del minigráfico, del más viejo al más nuevo (null = sin dato ese día). */
    val spark: List<Double?>,
    /** Franja de tu normalidad (HRV). */
    val band: Pair<Double, Double>? = null,
    /** Línea de referencia (objetivo de sueño). */
    val reference: Double? = null,
    /** Minigráfico de barras (volúmenes) en vez de línea (estados). */
    val bars: Boolean = false,
)
