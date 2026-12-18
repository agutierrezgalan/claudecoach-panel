package coach.ui.components

import coach.core.ui.Tone
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.el
import coach.ui.dom.icon
import org.w3c.dom.HTMLElement

/** Lo que enseñan los presentadores cuando no hay dato: sin unidad detrás. */
private const val NO_VALUE = "—"

/** Cifra grande con su unidad, el cambio con su tono y una línea de detalle. */
internal fun bigFigure(host: HTMLElement, value: String, unit: String, change: String?, tone: Tone) {
    host.clear()
    val big = host.add(el("div", "big", value))
    if (unit.isNotEmpty() && value != NO_VALUE) big.add(el("small", null, unit))
    if (change != null) host.add(el("div", "delta " + tone.cssClass, change))
}

/** Rejilla de cifras pequeñas: etiqueta encima y valor debajo. */
internal fun figures(host: HTMLElement, items: List<Pair<String, String>>) {
    host.clear()
    for ((label, value) in items) {
        val figure = host.add(el("div"))
        figure.add(el("div", "lbl", label))
        figure.add(el("div", "val", value))
    }
}

/** Pastilla de estado: icono + texto (el color nunca va solo). */
internal fun pill(text: String, tone: Tone): HTMLElement {
    val pill = el("span", "pill " + tone.cssClass)
    pill.add(icon(tone.icon))
    pill.add(el("span", null, text))
    return pill
}

/** Título de grupo con su pastilla de estado. */
internal fun titleWithPill(heading: HTMLElement, title: String, state: String?, tone: Tone) {
    heading.clear()
    heading.add(el("span", null, title))
    if (state != null) heading.add(pill(state, tone))
}
