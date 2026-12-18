package coach.ui.chart

import coach.core.ui.chart.ChartModel
import coach.core.ui.chart.ChartSeries
import coach.core.ui.chart.Mark
import coach.ui.dom.svg

private const val DOT_RADIUS = 2.6
private const val END_RADIUS = 4

/** Series que no son barras, en orden: puntos sueltos, o líneas (con área si toca). */
internal fun drawLines(canvas: ChartCanvas, model: ChartModel, drawId: Int) {
    for (series in model.series.filter { it.mark != Mark.BARS }) {
        val points = series.values.mapIndexedNotNull { index, value -> value?.let { index to it } }
        if (series.mark == Mark.DOTS) {
            for (point in points) canvas.dot("dot ${series.color.cssClass}", point, DOT_RADIUS)
        } else {
            drawLine(canvas, series, points, gradientId = "g$drawId-${series.color.cssClass}")
        }
    }
}

/** Línea (con área si toca), sus puntos sin vecinos para que no desaparezcan y el último punto marcado. */
private fun drawLine(canvas: ChartCanvas, series: ChartSeries, points: List<Point>, gradientId: String) {
    val colorClass = series.color.cssClass
    val runs = runsOf(series, points)
    if (series.mark == Mark.AREA && points.size > 1) drawArea(canvas, colorClass, runs, gradientId)
    svg("path", mapOf("class" to "line $colorClass", "d" to runs.joinToString("") { canvas.trace(it) }), canvas.root)
    if (!series.connectsGaps) {
        for (run in runs) run.singleOrNull()?.let { canvas.dot("dot solo $colorClass", it, DOT_RADIUS) }
    }
    points.lastOrNull()?.let { canvas.dot("end $colorClass", it, END_RADIUS) }
}

/** Tramos seguidos de puntos con dato; si la serie une los huecos, un único tramo. */
private fun runsOf(series: ChartSeries, points: List<Point>): List<List<Point>> {
    if (series.connectsGaps) return listOf(points)
    val runs = mutableListOf<MutableList<Point>>()
    for (point in points) {
        val run = runs.lastOrNull()
        if (run != null && run.last().first == point.first - 1) run += point else runs += mutableListOf(point)
    }
    return runs
}

/** Área con degradado bajo cada tramo. */
private fun drawArea(canvas: ChartCanvas, colorClass: String, runs: List<List<Point>>, gradientId: String) {
    val geometry = canvas.geometry
    val direction = mapOf("x1" to 0, "y1" to 0, "x2" to 0, "y2" to 1)
    val gradient = svg("linearGradient", mapOf("id" to gradientId) + direction + mapOf("class" to colorClass), canvas.gradients)
    svg("stop", mapOf("offset" to "0", "class" to "stop-a"), gradient)
    svg("stop", mapOf("offset" to "1", "class" to "stop-b"), gradient)
    val area = runs.joinToString("") { run ->
        val first = geometry.xs[run.first().first]
        val last = geometry.xs[run.last().first]
        canvas.trace(run) + "L$last ${geometry.plotBottom}L$first ${geometry.plotBottom}Z"
    }
    svg("path", mapOf("class" to "area", "d" to area, "fill" to "url(#$gradientId)"), canvas.root)
}
