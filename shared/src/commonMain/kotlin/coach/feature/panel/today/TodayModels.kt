package coach.feature.panel.today

import coach.core.ui.Tone
import coach.data.panel.Nivel

enum class SignalState { OK, ALERT, MISSING }

data class SignalRow(val key: String, val label: String, val state: SignalState, val detail: String)

/** Semáforo del día: la palabra del nivel, qué hacer y cada señal frente a tu normalidad. */
data class ReadinessModel(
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
    val isBars: Boolean = false,
) {
    /** Lo que lee un lector de pantalla: etiqueta, cifra con su unidad, estado y detalle. */
    val ariaLabel: String get() = listOfNotNull(label, "$value $unit", state, caption).joinToString(". ")
}

/** Cabecera: fecha y semana, número de semana para el dorsal y estado de cada fuente de datos. */
data class HeaderModel(val subtitle: String, val weekNumber: String, val sources: List<SyncSource>)

/** Una fuente (Garmin, Hevy) y si su última sincronización fue bien. */
data class SyncSource(val name: String, val isSynced: Boolean, val ariaLabel: String, val title: String)

/** Lo último que llegó de cada fuente. */
data class FreshnessRow(val label: String, val value: String)
