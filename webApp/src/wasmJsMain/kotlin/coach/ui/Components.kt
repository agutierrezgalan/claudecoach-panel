package coach.ui

import coach.core.ui.Tone
import coach.ui.chart.sparkChart
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement

// Componentes reutilizables: modelo -> DOM. Los datos entran siempre como textContent o atributos.

fun Tone.css(): String = when (this) {
    Tone.GOOD -> "t-good"
    Tone.WARN -> "t-warn"
    Tone.BAD -> "t-bad"
    Tone.MUTED -> "muted"
}

fun Tone.icon(): Icon = when (this) {
    Tone.GOOD -> Icon.CHECK
    Tone.WARN, Tone.BAD -> Icon.ALERT
    Tone.MUTED -> Icon.INFO
}

/** Fila de lista agrupada: icono opcional, etiqueta con texto secundario y valor a la derecha. */
fun listRow(
    label: String,
    value: String? = null,
    sub: String? = null,
    tone: Tone? = null,
    unit: String = "",
    leading: Icon? = null,
    valueTone: Tone? = null,
): HTMLElement {
    val li = el("li")
    val row = li.add(el("div", "row")) as HTMLElement
    if (leading != null) row.add(icon(leading, "ico " + (tone?.css() ?: "muted")))
    val main = row.add(el("div", "row-main"))
    main.add(el("div", "row-label", label))
    if (sub != null) main.add(el("div", "row-sub" + (tone?.takeIf { leading == null }?.let { " " + it.css() } ?: ""), sub))
    if (value != null) {
        val v = el("div", "row-value" + (valueTone?.let { " " + it.css() } ?: ""), value)
        if (unit.isNotEmpty() && value != "—") v.add(el("small", null, unit))
        row.add(v)
    }
    return li
}

/** Cifra grande con unidad, cambio con tono y una línea de detalle. */
fun bigFigure(host: HTMLElement, value: String, unit: String, delta: String?, tone: Tone) {
    host.clear()
    val big = host.add(el("div", "big", value))
    if (unit.isNotEmpty() && value != "—") big.add(el("small", null, unit))
    if (delta != null) host.add(el("div", "delta " + tone.css(), delta))
}

/** Rejilla de cifras pequeñas (etiqueta encima, valor debajo). */
fun figures(host: HTMLElement, items: List<Pair<String, String>>) {
    host.clear()
    for ((label, value) in items) {
        val d = host.add(el("div"))
        d.add(el("div", "lbl", label))
        d.add(el("div", "val", value))
    }
}

/** Pastilla de estado junto a un título (icono + texto: el color nunca va solo). */
fun pill(text: String, tone: Tone): HTMLElement {
    val p = el("span", "pill " + tone.css())
    p.add(icon(tone.icon()))
    p.add(el("span", null, text))
    return p
}

/** Título de grupo con su pastilla de estado. */
fun titleWithPill(h: HTMLElement, title: String, state: String?, tone: Tone) {
    h.clear()
    h.add(el("span", null, title))
    if (state != null) h.add(pill(state, tone))
}

/** Lista de notas con icono (motivos, avisos, lo que falta). */
fun notes(host: HTMLElement, items: List<String>, i: Icon = Icon.INFO) {
    host.clear()
    for (t in items) {
        val li = host.add(el("li"))
        li.add(icon(i))
        li.add(el("span", null, t))
    }
}

/** Leyenda: muestra (cuadrada o de línea) + nombre, en el orden de las series. */
fun legend(host: HTMLElement, items: List<Pair<String, String>>, line: Boolean = false) {
    host.clear()
    for ((cls, name) in items) {
        val s = host.add(el("span"))
        s.add(el("i", (if (line) "line " else "") + cls))
        s.add(el("span", null, name))
    }
}

fun Element.setVisible(visible: Boolean) {
    (this as HTMLElement).hidden = !visible
}

/** Color de la tarjeta según su entidad (minigráfico). */
private val KPI_COLOR = mapOf("km" to "c-run", "series" to "c-gym")

/**
 * Tarjeta de cifra: etiqueta y estado arriba, cifra grande con su unidad, minigráfico de tendencia y detalle.
 * Con [onOpen], toda la tarjeta es un botón que lleva a su gráfico completo.
 */
fun kpiCard(c: coach.feature.panel.today.KpiCard, compact: Boolean, onOpen: ((String) -> Unit)?): HTMLElement {
    val card = if (onOpen != null) el("button", "kpi" + if (compact) " tile" else "") else el("div", "kpi" + if (compact) " tile" else "")
    if (onOpen != null) {
        card.setAttribute("type", "button")
        card.addEventListener("click", { _: org.w3c.dom.events.Event -> onOpen(c.key) })
    }
    val head = card.add(el("div", "kpi-head"))
    head.add(el("span", "kpi-label", c.label))
    if (c.state != null) {
        val st = head.add(el("span", "kpi-state " + c.tone.css()))
        st.add(icon(c.tone.icon()))
        st.add(el("span", null, c.state))
    }
    val body = card.add(el("div", "kpi-body"))
    val v = body.add(el("div", "kpi-val"))
    v.add(el("b", null, c.value))
    v.add(el("small", null, c.unit))
    body.add(sparkChart(c.spark, KPI_COLOR[c.key] ?: "c-body", isBars = c.bars, band = c.band, reference = c.reference))
    card.add(el("p", "kpi-cap" + if (c.state == null && c.tone != coach.core.ui.Tone.MUTED) " " + c.tone.css() else "", c.caption))
    card.setAttribute("aria-label", listOfNotNull(c.label, "${c.value} ${c.unit}", c.state, c.caption).joinToString(". "))
    return card
}

/** Tabla sencilla; las columnas de [numeric] van alineadas a la derecha. */
fun table(headers: List<String>, rows: List<List<String>>, numeric: Set<Int>): Element {
    val t = el("table")
    val tr = el("tr")
    headers.forEachIndexed { i, hd -> tr.add(el("th", if (i in numeric) "n" else null, hd)) }
    t.add(el("thead")).add(tr)
    val tb = el("tbody")
    for (r in rows) {
        val row = el("tr")
        r.forEachIndexed { i, c -> row.add(el("td", if (i in numeric) "n" else null, c)) }
        tb.add(row)
    }
    t.add(tb)
    return t
}
