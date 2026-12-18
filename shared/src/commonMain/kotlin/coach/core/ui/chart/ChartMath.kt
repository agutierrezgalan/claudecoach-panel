package coach.core.ui.chart

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt

/** Margen numérico al comparar decimales (evita que 2,0000000001 cuente como «más de 2»). */
private const val EPSILON = 1e-9

/** Pasos «redondos» dentro de cada potencia de 10; por encima de 5 se salta a la siguiente. */
@Suppress("MagicNumber") // la lista es la definición de «redondo»
private val NICE_STEPS = listOf(1.0, 2.0, 5.0)
private const val NEXT_POWER = 10.0

/** Con todos los valores iguales, el eje se abre un 5 % por cada lado (y al menos 1). */
private const val FLAT_PADDING = 0.05

/** Decimales de más al redondear una marca, para que la suma de pasos no deje restos. */
private const val EXTRA_DIGITS = 2

/** Eje Y: dominio redondeado, marcas y decimales con que rotularlas. */
data class Ticks(val lo: Double, val hi: Double, val values: List<Double>, val decimals: Int)

/** Matemática de los gráficos (pura y testeable): escalas, marcas, medias móviles y punto más cercano. */
object ChartMath {
    /** Paso «redondo» (1, 2 o 5 × 10^n) igual o mayor que [raw]. */
    fun niceStep(raw: Double): Double {
        if (raw <= 0 || raw.isNaN()) return 1.0
        val power = 10.0.pow(floor(log10(raw)))
        val mantissa = raw / power
        return power * (NICE_STEPS.firstOrNull { mantissa <= it + EPSILON } ?: NEXT_POWER)
    }

    /** Marcas redondas que cubren [min, max]; con [zero], el eje arranca en 0 (barras). */
    fun ticks(min: Double, max: Double, target: Int = 4, zero: Boolean = false): Ticks {
        var low = if (zero) minOf(0.0, min) else min
        var high = max
        if (high - low < EPSILON) {
            val padding = maxOf(abs(high) * FLAT_PADDING, 1.0)
            low = if (zero) low else low - padding
            high += padding
        }
        val step = niceStep((high - low) / (target + 1))
        val start = floor(low / step + EPSILON) * step
        val end = ceil(high / step - EPSILON) * step
        val steps = ((end - start) / step).roundToInt()
        val values = (0..steps).map { roundToStep(start + it * step, step) }
        val decimals = max(0, -floor(log10(step) + EPSILON).toInt())
        return Ticks(values.first(), values.last(), values, decimals)
    }

    private fun roundToStep(value: Double, step: Double): Double {
        val digits = max(0, -floor(log10(step)).toInt()) + EXTRA_DIGITS
        val factor = 10.0.pow(digits)
        return round(value * factor) / factor
    }

    /** Media móvil hacia atrás de [window] posiciones; null si hay menos de [minPoints] datos en la ventana. */
    fun rollingMean(values: List<Double?>, window: Int, minPoints: Int = (window + 1) / 2): List<Double?> = values.indices.map { index ->
        val inWindow = values.subList(maxOf(0, index - window + 1), index + 1).filterNotNull()
        if (inWindow.size >= minPoints) inWindow.average() else null
    }

    /** Índice de la posición más cercana a [x] (posiciones en orden creciente). */
    fun nearestIndex(positions: List<Double>, x: Double): Int {
        var best = 0
        for (index in positions.indices) if (abs(positions[index] - x) < abs(positions[best] - x)) best = index
        return best
    }
}
