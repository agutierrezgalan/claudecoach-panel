package coach.ui.components

import coach.core.ui.Tone
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.el
import coach.ui.dom.icon
import org.w3c.dom.HTMLElement

/** Lo que enseñan los presentadores cuando no hay dato: sin unidad detrás. */
private const val NO_VALUE = "—"

/** Fila de lista agrupada: icono opcional, etiqueta con su detalle debajo y valor a la derecha. */
@Suppress("LongParameterList") // opciones con valor por defecto, como los parámetros de un composable
internal fun listRow(
    label: String,
    value: String? = null,
    detail: String? = null,
    tone: Tone? = null,
    unit: String = "",
    leadingIcon: Icon? = null,
    valueTone: Tone? = null,
): HTMLElement {
    val item = el("li")
    val row = item.add(el("div", "row"))
    if (leadingIcon != null) row.add(icon(leadingIcon, "ico " + (tone?.cssClass ?: "muted")))
    val main = row.add(el("div", "row-main"))
    main.add(el("div", "row-label", label))
    // Con icono, el tono va en el icono; sin él, en el detalle
    if (detail != null) main.add(el("div", withTone("row-sub", tone.takeIf { leadingIcon == null }), detail))
    if (value != null) {
        val shown = row.add(el("div", withTone("row-value", valueTone), value))
        if (unit.isNotEmpty() && value != NO_VALUE) shown.add(el("small", null, unit))
    }
    return item
}

/** Lista de notas con icono (motivos, avisos, lo que falta). */
internal fun notes(host: HTMLElement, items: List<String>, shape: Icon = Icon.INFO) {
    host.clear()
    for (text in items) {
        val item = host.add(el("li"))
        item.add(icon(shape))
        item.add(el("span", null, text))
    }
}

/** Leyenda: muestra de color + nombre, en el orden de las series ([items]: clase CSS del color y nombre). */
internal fun legend(host: HTMLElement, items: List<Pair<String, String>>) {
    host.clear()
    for ((colorClass, name) in items) {
        val item = host.add(el("span"))
        item.add(el("i", colorClass))
        item.add(el("span", null, name))
    }
}
