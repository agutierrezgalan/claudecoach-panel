package coach.ui.chart

import coach.ui.dom.svg
import org.w3c.dom.Element
import kotlin.math.max

private const val PADDING = 4.0
private const val MIN_HEIGHT = 1.0
private const val MIN_BAR_WIDTH = 2.0

/** Parte de la columna que ocupa la barra. */
private const val BAR_FILL = 0.62
private const val BAR_CORNER = 1.5

/** Minigráfico de una tarjeta (sin ejes ni lectura): línea o barras, con franja y referencia opcionales. */
@Suppress("LongParameterList") // las opciones del minigráfico, con valores por defecto
internal fun sparkChart(
    values: List<Double?>,
    colorClass: String,
    isBars: Boolean = false,
    band: Pair<Double, Double>? = null,
    reference: Double? = null,
    width: Double = 132.0,
    height: Double = 44.0,
): Element {
    val root = svg(
        "svg",
        mapOf(
            "viewBox" to "0 0 $width $height",
            "class" to "spark $colorClass",
            "aria-hidden" to "true",
            "preserveAspectRatio" to "none",
        ),
    )
    val known = values.filterNotNull()
    if (known.isEmpty()) return root
    val extremes = listOfNotNull(band?.first, band?.second, reference)
    val low = if (isBars) 0.0 else (known + extremes).min()
    val high = (known + extremes).max()
    val span = (high - low).takeIf { it > 0 } ?: 1.0
    fun y(value: Double) = PADDING + (1 - (value - low) / span) * (height - 2 * PADDING)
    band?.let { (bandLow, bandHigh) ->
        svg(
            "rect",
            mapOf(
                "class" to "sp-band",
                "x" to 0,
                "width" to width,
                "y" to y(bandHigh),
                "height" to max(MIN_HEIGHT, y(bandLow) - y(bandHigh)),
            ),
            root,
        )
    }
    if (isBars) drawSparkBars(root, values, width, height, ::y) else drawSparkLine(root, values, width, ::y)
    reference?.let { svg("line", mapOf("class" to "sp-ref", "x1" to 0, "x2" to width, "y1" to y(it), "y2" to y(it)), root) }
    return root
}

/** Una barra por valor positivo; la última (el periodo en curso) con su propia clase. */
private fun drawSparkBars(root: Element, values: List<Double?>, width: Double, height: Double, y: (Double) -> Double) {
    val slot = width / values.size
    val barWidth = max(MIN_BAR_WIDTH, slot * BAR_FILL)
    values.forEachIndexed { index, value ->
        if (value == null || value <= 0) return@forEachIndexed
        val top = y(value)
        val attributes = mapOf(
            "class" to if (index == values.size - 1) "sp-bar last" else "sp-bar",
            "x" to index * slot + (slot - barWidth) / 2,
            "y" to top,
            "width" to barWidth,
            "height" to max(MIN_HEIGHT, height - PADDING - top),
            "rx" to BAR_CORNER,
        )
        svg("rect", attributes, root)
    }
}

/** Línea que une los valores con dato aunque haya huecos. */
private fun drawSparkLine(root: Element, values: List<Double?>, width: Double, y: (Double) -> Double) {
    fun x(index: Int) = PADDING + index * (width - 2 * PADDING) / max(1, values.size - 1)
    val path = StringBuilder()
    values.forEachIndexed { index, value ->
        if (value != null) path.append(if (path.isEmpty()) "M" else "L").append("${x(index)} ${y(value)}")
    }
    svg("path", mapOf("class" to "sp-line", "d" to path.toString()), root)
}
