package coach.feature.panel.running

import coach.core.ui.Tone

// Rendimiento de carrera -> modelos de vista. Funciones puras.

data class PredictionRow(val distance: String, val time: String, val change: String, val tone: Tone)

data class PredictionsView(val rows: List<PredictionRow>, val source: String?, val note: String?)

/** Ritmo de rodaje de referencia: el número grande, la FC tope y el rango suave de Daniels. */
data class EasyPaceView(val pace: String, val hrCap: String?, val range: String?, val note: String?)

data class SpikeRow(val date: String, val km: String, val excess: String, val label: String, val tone: Tone)

data class SpikesView(val title: String, val tone: Tone, val summary: String, val rows: List<SpikeRow>)

data class IntensityPart(val label: String, val zones: String, val pct: Int)

data class IntensityView(val parts: List<IntensityPart>, val headline: String, val detail: String)

data class MetricView(val value: String, val detail: String, val tone: Tone)

data class EfficiencyView(val value: String, val change: String, val tone: Tone, val detail: String)
