package coach.ui

import coach.core.ui.Tone
import coach.core.ui.chart.ChartModel
import coach.feature.panel.running.EasyPaceModel
import coach.feature.panel.running.EfficiencyModel
import coach.feature.panel.running.IntensityModel
import coach.feature.panel.running.MetricModel
import coach.feature.panel.running.PredictionsModel
import coach.feature.panel.running.RunLinkModel
import coach.feature.panel.running.SpikesModel
import coach.ui.chart.Charts
import org.w3c.dom.HTMLElement

// Pestaña Carrera: ritmo de rodaje, picos de distancia, predicciones, VO2max, intensidad y eficiencia.

fun renderEasyPace(v: EasyPaceModel?) {
    val fig = required<HTMLElement>("ease-fig")
    val notesHost = required<HTMLElement>("ease-notes")
    if (v == null) {
        fig.clear()
        fig.add(el("div", "empty", "Hacen falta tu FC máxima y 2 rodajes suaves en 28 días"))
        notes(notesHost, emptyList())
        required<HTMLElement>("ease-range").textContent = ""
        return
    }
    bigFigure(fig, v.pace, " /km", v.hrCap, Tone.MUTED)
    required<HTMLElement>("ease-range").textContent = v.range.orEmpty()
    notes(notesHost, listOfNotNull(v.note))
}

/** Resumen de la carrera en Hoy: el ritmo de rodaje y, si hay, el pico de la semana (abre la pestaña Carrera). */
fun renderRunLink(v: RunLinkModel) {
    val button = required<HTMLElement>("go-run")
    button.clear()
    val main = button.add(el("span", "link-main"))
    main.add(el("span", "link-kicker", "Rodaje suave"))
    val big = main.add(el("b", "link-big", v.pace ?: "—"))
    if (v.pace != null) big.add(el("small", null, " /km"))
    main.add(el("span", "link-sub", v.sub))
    v.flag?.let { flag ->
        val shown = main.add(el("span", "link-flag " + flag.tone.css()))
        shown.add(icon(Icon.ALERT))
        shown.add(el("span", null, flag.text))
    }
    button.add(icon(Icon.CHEVRON, "ico chev"))
    button.setAttribute("aria-label", v.ariaLabel)
}

fun renderSpikes(v: SpikesModel) {
    titleWithPill(required("spike-title"), "Picos de distancia", v.title, v.tone)
    required<HTMLElement>("spike-summary").textContent = v.summary
    val host = required<HTMLElement>("spikes")
    host.clear()
    if (v.rows.isEmpty()) return
    val ul = host.add(el("ul", "list")) as HTMLElement
    for (r in v.rows) ul.add(listRow("${r.date} · ${r.km} km", r.excess, r.label, tone = r.tone, leading = Icon.ALERT, valueTone = r.tone))
}

/** Predicciones como marcadores de meta: distancia, tiempo y cambio frente a hace 90 días. */
fun renderPredictions(v: PredictionsModel) {
    val host = required<HTMLElement>("pred")
    host.clear()
    if (v.rows.isEmpty()) {
        host.add(el("div", "card empty", "Sin tramos rápidos de 5 o 10 km en tus carreras de 90 días"))
    } else {
        for (r in v.rows) {
            val card = host.add(el("div", "race"))
            card.add(el("span", "race-dist", r.distance))
            card.add(el("b", "race-time", r.time))
            val c = card.add(el("span", "race-chg " + r.tone.css(), r.change.ifEmpty { "sin referencia" }))
            if (r.change.isNotEmpty()) c.setAttribute("aria-label", if (r.tone == Tone.GOOD) "${r.change}, más rápido" else r.change)
        }
    }
    required<HTMLElement>("pred-method").textContent = listOfNotNull(v.source, v.note).joinToString(". ")
}

fun renderVo2(v: MetricModel, chart: ChartModel) {
    val fig = required<HTMLElement>("vo2-fig")
    bigFigure(fig, v.value, " ml/kg/min", v.detail, v.tone)
    Charts.mount(required("ch-vo2"), chart)
}

fun renderIntensity(v: IntensityModel?) {
    val host = required<HTMLElement>("intensity")
    host.clear()
    if (v == null) {
        host.add(el("div", "empty", "Sin tiempo en zonas de FC en tus carreras de 28 días"))
        return
    }
    val head = host.add(el("div", "figure-row"))
    head.add(el("div", "big", v.headline))
    val bar = host.add(el("div", "seg-bar"))
    bar.setAttribute("role", "img")
    bar.setAttribute("aria-label", v.parts.joinToString(", ") { "${it.label} ${it.pct} %" })
    v.parts.forEachIndexed { i, p ->
        if (p.pct <= 0) return@forEachIndexed
        val part = bar.add(el("div", "part p$i")) as HTMLElement
        part.css("flex", "${p.pct} 1 0")
        if (p.pct >= 12) part.textContent = "${p.pct} %"
        part.setAttribute("title", "${p.label} (${p.zones}): ${p.pct} %")
    }
    legend(
        host.add(el("div", "legend")) as HTMLElement,
        v.parts.mapIndexed { i, p -> "k$i" to "${p.label} ${p.zones} · ${p.pct} %" },
    )
    host.add(el("p", "muted small", v.detail + ". Lo que mejor funciona en fondo: ~80 % suave y el resto fuerte (Seiler)."))
}

fun renderEfficiency(v: EfficiencyModel, chart: ChartModel) {
    val fig = required<HTMLElement>("ef-fig")
    bigFigure(fig, v.value, "", v.change, v.tone)
    fig.add(el("div", "row-sub", v.detail)).also { (it as HTMLElement).css("flex-basis", "100%") }
    Charts.mount(required("ch-ef"), chart)
}
