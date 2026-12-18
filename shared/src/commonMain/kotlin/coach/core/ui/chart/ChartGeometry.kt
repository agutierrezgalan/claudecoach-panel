package coach.core.ui.chart

import kotlin.math.round

/** Marcas que se buscan en el eje Y (ChartMath.ticks las redondea). */
private const val Y_TICK_TARGET = 3

/** Lleva barras: el eje Y empieza en 0 y cada punto ocupa una columna. */
val ChartModel.hasBars: Boolean get() = series.any { it.mark == Mark.BARS }

/** Hay algo que dibujar (dos puntos con dato o una barra); si no, se enseña [ChartModel.emptyText]. */
val ChartModel.hasEnoughData: Boolean
    get() {
        val pointsWithData = series.sumOf { it.values.count { value -> value != null } }
        val hasABar = series.any { it.mark == Mark.BARS && it.values.any { value -> value != null } }
        return size >= 2 && (pointsWithData >= 2 || hasABar)
    }

/** Marcas del eje Y: abarcan las series (las barras apiladas, por su suma), la franja, la referencia y los objetivos. */
fun ChartModel.yTicks(): Ticks {
    val drawn = mutableListOf<Double>()
    if (isStacked) {
        val bars = series.filter { it.mark == Mark.BARS }
        for (index in 0 until size) drawn += bars.sumOf { it.values.getOrNull(index) ?: 0.0 }
        series.filter { it.mark != Mark.BARS }.forEach { drawn += it.values.filterNotNull() }
    } else {
        series.forEach { drawn += it.values.filterNotNull() }
    }
    band?.let { (lows, highs) ->
        drawn += lows.filterNotNull()
        drawn += highs.filterNotNull()
    }
    reference?.let { drawn += it.value }
    targets?.let { drawn += it.filterNotNull() }
    return ChartMath.ticks(drawn.min(), drawn.max(), target = Y_TICK_TARGET, zero = hasBars)
}

/** Puntos con fecha en el eje X: todos si caben; si no, [ChartModel.xTicks] repartidos del primero al último. */
fun ChartModel.xTickIndexes(): List<Int> = if (size <= xTicks) {
    (0 until size).toList()
} else {
    (0 until xTicks).map { tick -> round(tick * (size - 1).toDouble() / (xTicks - 1)).toInt() }.distinct()
}

/**
 * Dónde cae cada cosa de un gráfico en un lienzo de [width] × [ChartModel.height] px: deja margen a la derecha
 * para las cifras del eje Y y abajo para las fechas.
 */
class ChartGeometry(model: ChartModel, val width: Double) {
    val height: Double = model.height.toDouble()
    val ticks: Ticks = model.yTicks()
    private val plotWidth = width - LEFT - RIGHT

    /** Ancho de la columna de cada punto (gráficos de barras). */
    val slot: Double = plotWidth / model.size

    /** X de cada punto, alineada con [ChartModel.xLabels]: centro de su columna o de borde a borde. */
    val xs: List<Double> = (0 until model.size).map { index ->
        if (model.hasBars) LEFT + slot * index + slot / 2 else LEFT + index * plotWidth / (model.size - 1)
    }

    /** Y del valor más bajo del eje: base de las áreas y fin de la cruz de lectura. */
    val plotBottom: Double = height - BOTTOM

    /** Donde acaban la rejilla y la referencia, un poco antes de las cifras del eje Y. */
    val gridEnd: Double = width - RIGHT + GRID_OVERHANG

    fun y(value: Double): Double = TOP + (1 - (value - ticks.lo) / (ticks.hi - ticks.lo)) * (height - TOP - BOTTOM)

    companion object {
        const val LEFT = 2.0
        const val TOP = 8.0

        /** Hueco para las cifras del eje Y. */
        const val RIGHT = 34.0

        /** Hueco para las fechas. */
        const val BOTTOM = 22.0
        private const val GRID_OVERHANG = 4
    }
}
