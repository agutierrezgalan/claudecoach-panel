package coach.ui.components

import coach.core.ui.Tone
import coach.feature.panel.today.KpiCard
import coach.ui.chart.sparkChart
import coach.ui.dom.add
import coach.ui.dom.button
import coach.ui.dom.el
import coach.ui.dom.icon
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

/** Color del minigráfico según la entidad de la tarjeta (carrera, fuerza; el resto, cuerpo). */
private val SPARK_COLORS = mapOf("km" to "c-run", "series" to "c-gym")
private const val DEFAULT_SPARK_COLOR = "c-body"

/**
 * Tarjeta de cifra: etiqueta y estado arriba, cifra grande con su unidad, minigráfico de tendencia y detalle.
 * Con [onOpen], toda la tarjeta es un botón que lleva a su gráfico completo.
 */
internal fun kpiCard(card: KpiCard, isCompact: Boolean, onOpen: ((String) -> Unit)?): HTMLElement {
    val cssClass = "kpi" + if (isCompact) " tile" else ""
    val root = if (onOpen == null) el("div", cssClass) else button(cssClass)
    if (onOpen != null) {
        root.setAttribute("type", "button")
        root.addEventListener("click", { _: Event -> onOpen(card.key) })
    }
    val head = root.add(el("div", "kpi-head"))
    head.add(el("span", "kpi-label", card.label))
    if (card.state != null) {
        val state = head.add(el("span", "kpi-state " + card.tone.cssClass))
        state.add(icon(card.tone.icon))
        state.add(el("span", null, card.state))
    }
    val body = root.add(el("div", "kpi-body"))
    val figure = body.add(el("div", "kpi-val"))
    figure.add(el("b", null, card.value))
    figure.add(el("small", null, card.unit))
    val sparkColor = SPARK_COLORS[card.key] ?: DEFAULT_SPARK_COLOR
    body.add(sparkChart(card.spark, sparkColor, isBars = card.isBars, band = card.band, reference = card.reference))
    // Sin pastilla de estado, el tono colorea el detalle
    val captionTone = card.tone.takeIf { card.state == null && it != Tone.MUTED }
    root.add(el("p", withTone("kpi-cap", captionTone), card.caption))
    root.setAttribute("aria-label", card.ariaLabel)
    return root
}
