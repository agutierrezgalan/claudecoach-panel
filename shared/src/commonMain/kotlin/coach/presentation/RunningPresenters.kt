package coach.presentation

import coach.data.panel.Eficiencia
import coach.data.panel.Intensidad
import coach.data.panel.Picos
import coach.data.panel.Predicciones
import coach.data.panel.RitmoRodaje
import coach.data.panel.Vo2max
import kotlin.math.abs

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

/** Segundos -> "m:ss" o "h:mm:ss". */
fun clock(seconds: Int): String {
    val h = seconds / 3600
    val m = seconds % 3600 / 60
    val s = (seconds % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$s" else "$m:$s"
}

private fun signedClock(delta: Int): String = (
    if (delta > 0) {
        "+"
    } else if (delta < 0) {
        "−"
    } else {
        ""
    }
    ) + clock(abs(delta))

private val DISTANCES = mapOf("5K" to "5 km", "10K" to "10 km", "21K" to "Media")
private val SPIKE_LEVELS = mapOf(
    "pequeno" to ("Pico pequeño" to Tone.WARN),
    "moderado" to ("Pico moderado" to Tone.BAD),
    "grande" to ("Pico grande" to Tone.BAD),
)

fun Presenters.predictions(p: Predicciones): PredictionsView {
    val rows = p.tiempos.map { t ->
        val delta = t.hace90d?.let { t.segundos - it }
        PredictionRow(
            distance = DISTANCES[t.distancia] ?: t.distancia,
            time = clock(t.segundos),
            change = delta?.let(::signedClock).orEmpty(),
            tone = when {
                delta == null || delta == 0 -> Tone.MUTED
                delta < 0 -> Tone.GOOD
                else -> Tone.WARN
            },
        )
    }
    val source = p.esfuerzo?.let { e ->
        "Salen de tu tramo de ${DISTANCES[e.distancia] ?: e.distancia} en ${clock(e.segundos)} del ${shortDate(e.fecha)}" +
            (p.vdot?.let { " (VDOT ${it.es(1)})" }.orEmpty())
    }
    return PredictionsView(rows, source, p.nota)
}

fun Presenters.easyPace(r: RitmoRodaje): EasyPaceView? {
    val pace = r.ritmo ?: return null
    val range = r.rango?.takeIf { it.size == 2 }?.let { (fast, slow) -> "Zona suave de Daniels: ${clock(fast)}-${clock(slow)} /km" }
    return EasyPaceView(
        pace = clock(pace),
        hrCap = r.fcTecho?.let { "FC media hasta $it ppm, ritmo constante" },
        range = range,
        note = r.nota,
    )
}

fun Presenters.spikes(p: Picos): SpikesView {
    val rows = p.sesiones.map { s ->
        val (label, tone) = SPIKE_LEVELS[s.nivel] ?: ("Pico" to Tone.WARN)
        SpikeRow(
            shortDate(s.fecha),
            s.km.es(1),
            "+${s.excesoPct} %",
            "$label · tu más larga de 30 días era ${s.referenciaKm.es(1)} km",
            tone,
        )
    }
    val worst = rows.firstOrNull { it.tone == Tone.BAD } ?: rows.firstOrNull()
    val summary = when {
        p.referenciaKm == null -> "Sin carreras en los últimos 30 días"
        else -> "Tu carrera más larga de 30 días: ${p.referenciaKm.es(1)} km. Hasta ${p.limiteKm.es(1)} km no es pico."
    }
    return SpikesView(
        title = worst?.label?.substringBefore(" ·") ?: "Sin picos esta semana",
        tone = worst?.tone ?: Tone.GOOD,
        summary = summary,
        rows = rows,
    )
}

fun Presenters.intensity(i: Intensidad): IntensityView? {
    val low = i.bajaPct ?: return null
    val parts = listOf(
        IntensityPart("Baja", "Z1-Z3", low),
        IntensityPart("Umbral", "Z4", i.umbralPct ?: 0),
        IntensityPart("Alta", "Z5", i.altaPct ?: 0),
    )
    return IntensityView(parts, "$low % suave", "${i.minutos} min de carrera en ${i.dias} días")
}

fun Presenters.vo2(v: Vo2max): MetricView {
    val parts = listOfNotNull(
        v.cambio28d?.let { "${signedEs(it)} en 4 semanas" },
        v.cambio90d?.let { "${signedEs(it)} en 90 días" },
    )
    val c = v.cambio28d
    return MetricView(
        value = v.actual.es(),
        detail = parts.joinToString(" · ").ifEmpty { if (v.actual == null) "Sin lecturas de Garmin" else "Primeras lecturas" },
        tone = when {
            c == null -> Tone.MUTED
            c >= 0.5 -> Tone.GOOD
            c <= -0.5 -> Tone.WARN
            else -> Tone.MUTED
        },
    )
}

fun Presenters.efficiency(e: Eficiencia): EfficiencyView {
    val c = e.cambioPct
    val detail = listOfNotNull(
        "${e.rodajes} rodajes suaves",
        e.cadencia?.let { "cadencia ${it.es(0)} ppm" },
        e.ratioVertical?.let { "ratio vertical ${it.es(1)} %" },
    ).joinToString(" · ")
    return EfficiencyView(
        value = e.ef28d.es(2),
        change = c?.let { "${signedEs(it)} % vs 4 semanas previas" } ?: "Sin 4 semanas previas con que comparar",
        tone = when {
            c == null -> Tone.MUTED
            c >= 2 -> Tone.GOOD
            c <= -2 -> Tone.WARN
            else -> Tone.MUTED
        },
        detail = detail,
    )
}
