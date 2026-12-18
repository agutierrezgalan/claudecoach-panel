package coach.ui.chart

import coach.core.ui.chart.Readout
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.el
import org.w3c.dom.HTMLElement

/** Lo que se lee ENCIMA del gráfico (el dedo no lo tapa): el día o el resumen, y sus valores con su color. */
internal class ChartReadout(host: HTMLElement) {
    private val box = host.add(el("div", "readout")).also { it.setAttribute("aria-live", "polite") }
    private val title = box.add(el("span", "ro-title"))
    private val items = box.add(el("span", "ro-items"))

    fun show(readout: Readout) {
        title.textContent = readout.title
        items.clear()
        for (item in readout.items) {
            val shown = items.add(el("span", "ro-item"))
            item.color?.let { shown.add(el("i", "sw ${it.cssClass}")) }
            shown.add(el("b", null, item.text))
        }
    }
}
