package coach.ui.chart

import coach.core.ui.chart.ChartModel
import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

/** Ancho de un gráfico que aún no se ha dibujado. */
private const val NOT_DRAWN = -1

/**
 * Gráficos montados en la página. Se dibujan a la medida real de su contenedor (el texto no escala con la
 * pantalla) y se redibujan al cambiar de ancho: giro del móvil o pestaña que se muestra.
 */
internal object Charts {
    private class Mounted(val host: HTMLElement, val model: ChartModel) {
        var width = NOT_DRAWN
        var stopReading: () -> Unit = {}
    }

    private val mounted = mutableListOf<Mounted>()

    /** Cada dibujo lleva un número nuevo para que los ids de sus degradados no choquen. */
    private var drawCount = 0

    fun bind() {
        window.addEventListener("resize", { _: Event -> window.requestAnimationFrame { refresh() } })
        // Tocar fuera de un gráfico suelta la lectura
        document.addEventListener("pointerdown", { event: Event ->
            if ((event.target as? Element)?.closest(".$CHART") == null) clearAll()
        })
    }

    fun mount(host: HTMLElement, model: ChartModel) {
        mounted.removeAll { it.host == host || !it.host.isConnected }
        val chart = Mounted(host, model)
        mounted += chart
        draw(chart)
    }

    /** Redibuja los que han cambiado de ancho (p. ej. al mostrarse su pestaña). */
    fun refresh() {
        for (chart in mounted.toList()) if (chart.host.clientWidth != chart.width) draw(chart)
    }

    /** Suelta la lectura de todos (al cambiar de pestaña o tocar fuera de un gráfico). */
    fun clearAll() {
        for (chart in mounted) if (chart.host.classList.contains(SCRUBBING)) chart.stopReading()
    }

    private fun draw(chart: Mounted) {
        val width = chart.host.clientWidth
        chart.width = width
        if (width <= 0) return // pestaña oculta: se dibuja al mostrarse
        chart.stopReading = drawChart(chart.host, chart.model, width.toDouble(), ++drawCount)
    }
}
