package coach.ui.chart

import coach.core.ui.chart.ChartModel
import coach.core.ui.chart.Mark
import coach.core.ui.chart.hasBars
import coach.ui.dom.svg
import org.w3c.dom.Element
import kotlin.math.max
import kotlin.math.min

private const val MIN_BAR_WIDTH = 3.0
private const val MAX_BAR_WIDTH = 22.0

/** Parte de la columna que ocupa la barra. */
private const val BAR_FILL = 0.62

/** Hueco entre las partes de una barra apilada. */
private const val STACK_GAP = 2.0

/** Radio de las esquinas de arriba de una barra. */
private const val BAR_CORNER = 3.0

/** Por debajo de esto (px) una barra no se ve: no se dibuja. */
private const val MIN_BAR_HEIGHT = 0.5

/** La marca de objetivo sobresale un poco de la barra. */
private const val TARGET_OVERHANG = 3

/** Una columna por punto (apilada si toca) con su marca de objetivo. Devuelve las columnas para resaltarlas. */
internal fun drawBars(canvas: ChartCanvas, model: ChartModel): List<Element> {
    if (!model.hasBars) return emptyList()
    val geometry = canvas.geometry
    val bars = model.series.filter { it.mark == Mark.BARS }
    val stacked = if (model.isStacked) bars else bars.take(1)
    val barWidth = min(MAX_BAR_WIDTH, max(MIN_BAR_WIDTH, geometry.slot * BAR_FILL))
    return (0 until model.size).map { index ->
        val column = svg("g", mapOf("class" to "col" + if (index in model.partial) " partial" else ""), canvas.root)
        val left = geometry.xs[index] - barWidth / 2
        val right = geometry.xs[index] + barWidth / 2
        val visible = stacked.filter { (it.values.getOrNull(index) ?: 0.0) > 0 }
        var base = 0.0
        visible.forEachIndexed { k, series ->
            val value = series.values[index] ?: 0.0
            val bottom = geometry.y(base) - if (k > 0) STACK_GAP else 0.0
            val top = geometry.y(base + value)
            if (bottom - top > MIN_BAR_HEIGHT) {
                val path = barPath(left, right, bottom, top, isRounded = k == visible.lastIndex)
                svg("path", mapOf("class" to "bar-part ${series.color.cssClass}", "d" to path), column)
            }
            base += value
        }
        model.targets?.getOrNull(index)?.let { target ->
            val targetY = geometry.y(target)
            val ends = mapOf("x1" to left - TARGET_OVERHANG, "x2" to right + TARGET_OVERHANG, "y1" to targetY, "y2" to targetY)
            svg("line", mapOf("class" to "target") + ends, column)
        }
        column
    }
}

/** Rectángulo de [left] a [right] y de [bottom] a [top]; la parte de arriba de la pila, con esquinas redondas. */
private fun barPath(left: Double, right: Double, bottom: Double, top: Double, isRounded: Boolean): String {
    if (!isRounded) return "M$left ${bottom}V${top}H${right}V${bottom}Z"
    val corner = min(BAR_CORNER, bottom - top)
    val roundedTop = "Q$left $top ${left + corner} ${top}H${right - corner}Q$right $top $right ${top + corner}"
    return "M$left ${bottom}V${top + corner}${roundedTop}V${bottom}Z"
}
