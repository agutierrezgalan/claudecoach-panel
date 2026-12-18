package coach.ui.chart

import coach.core.ui.chart.ChartGeometry
import coach.ui.dom.svg
import org.w3c.dom.Element

/** Un punto con dato: su posición en el eje X y su valor. */
internal typealias Point = Pair<Int, Double>

/** Dónde se dibuja un gráfico: el SVG, su sitio para degradados y la geometría que coloca cada cosa. */
internal class ChartCanvas(val root: Element, val gradients: Element, val geometry: ChartGeometry) {
    /** Trazo SVG que une [points] en orden. */
    fun trace(points: List<Point>): String = points.withIndex().joinToString("") { (k, point) ->
        val move = if (k == 0) "M" else "L"
        "$move${geometry.xs[point.first]} ${geometry.y(point.second)}"
    }

    /** Raya horizontal de lado a lado del área de dibujo. */
    fun horizontalLine(parent: Element, cssClass: String, lineY: Double) {
        svg("line", mapOf("class" to cssClass, "x1" to ChartGeometry.LEFT, "x2" to geometry.gridEnd, "y1" to lineY, "y2" to lineY), parent)
    }

    fun dot(cssClass: String, point: Point, radius: Number) {
        svg("circle", mapOf("class" to cssClass, "cx" to geometry.xs[point.first], "cy" to geometry.y(point.second), "r" to radius), root)
    }
}
