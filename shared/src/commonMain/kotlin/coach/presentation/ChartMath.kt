package coach.presentation

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/** Eje Y: dominio redondeado, marcas y decimales con que rotularlas. */
data class Ticks(val lo: Double, val hi: Double, val values: List<Double>, val decimals: Int)

/** Matemática de los gráficos (pura y testeable): escalas, marcas, medias móviles y punto más cercano. */
object ChartMath {
    /** Paso «redondo» (1, 2 o 5 × 10^n) igual o mayor que [raw]. */
    fun niceStep(raw: Double): Double {
        if (raw <= 0 || raw.isNaN()) return 1.0
        val mag = 10.0.pow(floor(log10(raw)))
        val f = raw / mag
        return mag * when {
            f <= 1.0 + 1e-9 -> 1.0
            f <= 2.0 + 1e-9 -> 2.0
            f <= 5.0 + 1e-9 -> 5.0
            else -> 10.0
        }
    }

    /** Marcas redondas que cubren [min, max]; con [zero], el eje arranca en 0 (barras). */
    fun ticks(min: Double, max: Double, target: Int = 4, zero: Boolean = false): Ticks {
        var lo = if (zero) minOf(0.0, min) else min
        var hi = max
        if (hi - lo < 1e-9) {
            val pad = maxOf(abs(hi) * 0.05, 1.0)
            lo = if (zero) lo else lo - pad
            hi += pad
        }
        val step = niceStep((hi - lo) / (target + 1))
        val start = floor(lo / step + 1e-9) * step
        val end = ceil(hi / step - 1e-9) * step
        val n = ((end - start) / step).roundToInt()
        val values = (0..n).map { round(start + it * step, step) }
        val decimals = max(0, -floor(log10(step) + 1e-9).toInt())
        return Ticks(values.first(), values.last(), values, decimals)
    }

    private fun round(v: Double, step: Double): Double {
        val digits = max(0, -floor(log10(step)).toInt()) + 2
        val f = 10.0.pow(digits)
        return kotlin.math.round(v * f) / f
    }

    /** Media móvil hacia atrás de [window] posiciones; null si hay menos de [minPoints] datos en la ventana. */
    fun rollingMean(values: List<Double?>, window: Int, minPoints: Int = (window + 1) / 2): List<Double?> = values.indices.map { i ->
        val w = values.subList(maxOf(0, i - window + 1), i + 1).filterNotNull()
        if (w.size >= minPoints) w.average() else null
    }

    /** Índice de la posición más cercana a [x] (posiciones en orden creciente). */
    fun nearestIndex(positions: List<Double>, x: Double): Int {
        var best = 0
        for (i in positions.indices) if (abs(positions[i] - x) < abs(positions[best] - x)) best = i
        return best
    }
}

/** 6,61 -> «6:37» (cifra grande de sueño, como un crono). */
fun hoursClock(h: Double?): String {
    if (h == null || h.isNaN()) return "—"
    val total = (h * 60).roundToInt()
    return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
}

/** 6,61 -> «6 h 37 min» (el sueño se lee en horas y minutos). */
fun hoursMinutes(h: Double?): String {
    if (h == null || h.isNaN()) return "—"
    val total = (h * 60).roundToInt()
    val hh = total / 60
    val mm = total % 60
    return if (mm == 0) "$hh h" else "$hh h $mm min"
}
