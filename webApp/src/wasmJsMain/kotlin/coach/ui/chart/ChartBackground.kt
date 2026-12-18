package coach.ui.chart

import coach.core.format.es
import coach.core.ui.chart.ChartModel
import coach.core.ui.chart.hasBars
import coach.core.ui.chart.xTickIndexes
import coach.ui.dom.svg

// Lo que va detrás de los datos: rejilla y ejes, franja de normalidad y línea de referencia.

/** Distancia de las fechas al borde de abajo. */
private const val X_LABEL_LIFT = 6

/** Las cifras del eje Y, centradas en su raya. */
private const val Y_LABEL_DROP = 4

/** Rejilla con las cifras del eje Y a la derecha y las fechas debajo. */
internal fun drawAxes(canvas: ChartCanvas, model: ChartModel) {
    val geometry = canvas.geometry
    val axis = svg("g", mapOf("class" to "axis"), canvas.root)
    for (tick in geometry.ticks.values) {
        val tickY = geometry.y(tick)
        canvas.horizontalLine(axis, if (tick == 0.0 && model.hasBars) "baseline" else "gridline", tickY)
        val label = tick.es(geometry.ticks.decimals)
        svg("text", mapOf("x" to geometry.width, "y" to tickY + Y_LABEL_DROP, "text-anchor" to "end"), axis, label)
    }
    for (index in model.xTickIndexes()) {
        val position = mapOf("x" to geometry.xs[index], "y" to geometry.height - X_LABEL_LIFT, "text-anchor" to xLabelAnchor(model, index))
        svg("text", position, axis, model.xLabels[index])
    }
}

/** Con barras, cada fecha bajo su columna; con líneas, la primera y la última no se salen del gráfico. */
private fun xLabelAnchor(model: ChartModel, index: Int): String = when {
    model.hasBars -> "middle"
    index == 0 -> "start"
    index == model.size - 1 -> "end"
    else -> "middle"
}

/** Franja de tu normalidad (p. ej. HRV), solo donde se conocen los dos límites. */
internal fun drawNormalBand(canvas: ChartCanvas, model: ChartModel) {
    val (lows, highs) = model.band ?: return
    val known = (0 until model.size).mapNotNull { index ->
        val low = lows.getOrNull(index)
        val high = highs.getOrNull(index)
        if (low != null && high != null) Triple(index, low, high) else null
    }
    if (known.size < 2) return
    val geometry = canvas.geometry
    val upperEdge = canvas.trace(known.map { (index, _, high) -> index to high })
    val lowerEdge = known.reversed().joinToString("") { (index, low, _) -> "L${geometry.xs[index]} ${geometry.y(low)}" }
    svg("path", mapOf("class" to "nband", "d" to upperEdge + lowerEdge + "Z"), canvas.root)
}

/** Línea horizontal de referencia (p. ej. el objetivo de sueño) con su texto al pasar por encima. */
internal fun drawReference(canvas: ChartCanvas, model: ChartModel) {
    val (value, label) = model.reference ?: return
    canvas.horizontalLine(canvas.root, "ref", canvas.geometry.y(value))
    svg("title", emptyMap(), canvas.root, label)
}
