package coach.ui.chart

import coach.core.ui.chart.ChartGeometry
import coach.core.ui.chart.ChartModel
import coach.core.ui.chart.hasEnoughData
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.el
import coach.ui.dom.svg
import org.w3c.dom.HTMLElement

/** Clase del contenedor de un gráfico (styles.css). */
internal const val CHART = "chart"

/** El gráfico se está leyendo con el dedo, el ratón o el teclado. */
internal const val SCRUBBING = "scrub"

/**
 * Dibuja [model] en [host] a [width] px, capa a capa: ejes, franja de normalidad, barras, referencia y líneas.
 * La lectura va ENCIMA del gráfico para que el dedo no la tape. Devuelve cómo soltar esa lectura.
 */
internal fun drawChart(host: HTMLElement, model: ChartModel, width: Double, drawId: Int): () -> Unit {
    host.clear()
    host.classList.add(CHART)
    host.classList.remove(SCRUBBING)
    if (!model.hasEnoughData) {
        host.add(el("div", "empty", model.emptyText))
        return {}
    }
    val readout = ChartReadout(host)
    readout.show(model.readout(null))
    val geometry = ChartGeometry(model, width)
    val root = svg(
        "svg",
        mapOf(
            "viewBox" to "0 0 $width ${geometry.height}",
            "width" to width,
            "height" to geometry.height,
            "role" to "img",
            "aria-label" to model.label,
            "tabindex" to 0,
            "focusable" to "true",
        ),
    )
    val canvas = ChartCanvas(root, gradients = svg("defs", emptyMap(), root), geometry)
    drawAxes(canvas, model)
    drawNormalBand(canvas, model)
    val columns = drawBars(canvas, model)
    drawReference(canvas, model)
    drawLines(canvas, model, drawId)
    val scrubber = ChartScrubber(host, root, model, geometry, columns, readout)
    host.add(root)
    return scrubber::release
}
