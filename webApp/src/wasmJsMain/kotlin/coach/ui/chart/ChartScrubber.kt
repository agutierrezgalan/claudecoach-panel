package coach.ui.chart

import coach.core.ui.chart.ChartGeometry
import coach.core.ui.chart.ChartMath
import coach.core.ui.chart.ChartModel
import coach.core.ui.chart.Mark
import coach.core.ui.chart.hasBars
import coach.ui.dom.svg
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent
import org.w3c.dom.events.MouseEvent
import org.w3c.dom.pointerevents.PointerEvent
import kotlin.math.max
import kotlin.math.min

private const val HIDDEN = "hidden"
private const val VISIBLE = "visible"
private const val SELECTED_COLUMN = "sel"
private const val HIGHLIGHT_RADIUS = 5

/**
 * Lectura de un punto: con el dedo al tocar o arrastrar (el desplazamiento vertical sigue siendo de la página),
 * con el ratón al pasar y con el teclado con flechas, Inicio, Fin y Esc. Marca el punto con una cruz (líneas) o
 * resaltando su columna (barras) y enseña su lectura encima.
 */
internal class ChartScrubber(
    private val host: HTMLElement,
    private val root: Element,
    private val model: ChartModel,
    private val geometry: ChartGeometry,
    private val columns: List<Element>,
    private val readout: ChartReadout,
) {
    private val cross =
        svg("line", mapOf("class" to "cross", "y1" to ChartGeometry.TOP, "y2" to geometry.plotBottom, "visibility" to HIDDEN), root)
    private val highlights = model.series.filter { it.mark != Mark.BARS }.map { series ->
        series to svg("circle", mapOf("class" to "hot ${series.color.cssClass}", "r" to HIGHLIGHT_RADIUS, "visibility" to HIDDEN), root)
    }
    private val hitArea =
        svg("rect", mapOf("class" to "hit", "x" to 0, "y" to 0, "width" to geometry.width, "height" to geometry.height), root)
    private var selected: Int? = null

    init {
        hitArea.addEventListener("pointerdown", ::selectUnderPointer)
        hitArea.addEventListener("pointermove", { event: Event ->
            if (event.isMouse || selected != null) selectUnderPointer(event)
        })
        hitArea.addEventListener("pointerleave", { event: Event -> if (event.isMouse) select(null) })
        root.addEventListener("keydown", ::selectWithKeys)
        root.addEventListener("blur", { _: Event -> select(null) })
    }

    /** Suelta la lectura: vuelve el resumen. */
    fun release() = select(null)

    private fun select(index: Int?) {
        selected = index
        columns.forEachIndexed { k, column ->
            if (k ==
                index
            ) {
                column.classList.add(SELECTED_COLUMN)
            } else {
                column.classList.remove(SELECTED_COLUMN)
            }
        }
        if (index == null) {
            host.classList.remove(SCRUBBING)
            cross.setAttribute("visibility", HIDDEN)
            highlights.forEach { (_, circle) -> circle.setAttribute("visibility", HIDDEN) }
            readout.show(model.readout(null))
            return
        }
        host.classList.add(SCRUBBING)
        val x = "${geometry.xs[index]}"
        if (!model.hasBars) {
            cross.setAttribute("x1", x)
            cross.setAttribute("x2", x)
            cross.setAttribute("visibility", VISIBLE)
        }
        for ((series, circle) in highlights) {
            val value = series.values.getOrNull(index)
            if (value == null) {
                circle.setAttribute("visibility", HIDDEN)
            } else {
                circle.setAttribute("cx", x)
                circle.setAttribute("cy", "${geometry.y(value)}")
                circle.setAttribute("visibility", VISIBLE)
            }
        }
        readout.show(model.readout(index))
    }

    private fun selectUnderPointer(event: Event) {
        val box = root.getBoundingClientRect()
        val pointerX = ((event as? MouseEvent)?.clientX?.toDouble() ?: 0.0) - box.left
        select(ChartMath.nearestIndex(geometry.xs, pointerX / box.width * geometry.width))
    }

    private fun selectWithKeys(event: Event) {
        val key = (event as? KeyboardEvent)?.key ?: return
        val current = selected
        val next = when (key) {
            "ArrowRight" -> min(model.size - 1, (current ?: -1) + 1)
            "ArrowLeft" -> max(0, (current ?: model.size) - 1)
            "Home" -> 0
            "End" -> model.size - 1
            "Escape" -> null
            else -> return
        }
        event.preventDefault()
        select(next)
    }
}

/** Con ratón basta pasar por encima; con el dedo hay que tocar o arrastrar. */
private val Event.isMouse: Boolean get() = (this as? PointerEvent)?.pointerType == "mouse"
