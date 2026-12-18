package coach.ui.chart

import coach.core.ui.chart.Readout
import coach.ui.add
import coach.ui.clear
import coach.ui.el
import org.w3c.dom.HTMLElement

/** Lo que se lee ENCIMA del gráfico (el dedo no lo tapa): el día o el resumen, y sus valores con su color. */
internal class ChartReadout(host: HTMLElement) {
    private val box = host.add(el("div", "readout")) as HTMLElement
    private val title: HTMLElement
    private val items: HTMLElement

    init {
        box.setAttribute("aria-live", "polite")
        title = box.add(el("span", "ro-title")) as HTMLElement
        items = box.add(el("span", "ro-items")) as HTMLElement
    }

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
