package coach.ui

import coach.core.ui.Tone
import coach.data.panel.Rendimiento
import coach.feature.panel.running.EasyPaceView
import coach.feature.panel.running.EfficiencyView
import coach.feature.panel.running.IntensityView
import coach.feature.panel.running.MetricView
import coach.feature.panel.running.PredictionsView
import coach.feature.panel.running.SpikesView
import org.w3c.dom.HTMLElement

// Pestaña Carrera: ritmo de rodaje, picos de distancia, predicciones, VO2max, intensidad y eficiencia.

fun renderEasyPace(v: EasyPaceView?) {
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
fun renderRunLink(pace: EasyPaceView?, spikes: SpikesView) {
    val b = required<HTMLElement>("go-run")
    b.clear()
    val spike = spikes.rows.firstOrNull { it.tone == Tone.BAD } ?: spikes.rows.firstOrNull()
    val main = b.add(el("span", "link-main"))
    main.add(el("span", "link-kicker", "Rodaje suave"))
    val big = main.add(el("b", "link-big", pace?.pace ?: "—"))
    if (pace != null) big.add(el("small", null, " /km"))
    main.add(el("span", "link-sub", pace?.hrCap ?: "Ritmos, picos y predicciones"))
    if (spike != null) {
        val p = main.add(el("span", "link-flag " + spike.tone.css()))
        p.add(icon(Icon.ALERT))
        p.add(el("span", null, "${spikes.title} el ${spike.date} (${spike.excess})"))
    }
    b.add(icon(Icon.CHEVRON, "ico chev"))
    b.setAttribute("aria-label", "Rodaje suave a ${pace?.pace ?: "sin dato"} por km. Abrir Carrera")
}

fun renderSpikes(v: SpikesView) {
    titleWithPill(required("spike-title"), "Picos de distancia", v.title, v.tone)
    required<HTMLElement>("spike-summary").textContent = v.summary
    val host = required<HTMLElement>("spikes")
    host.clear()
    if (v.rows.isEmpty()) return
    val ul = host.add(el("ul", "list")) as HTMLElement
    for (r in v.rows) ul.add(listRow("${r.date} · ${r.km} km", r.excess, r.label, tone = r.tone, leading = Icon.ALERT, valueTone = r.tone))
}

/** Predicciones como marcadores de meta: distancia, tiempo y cambio frente a hace 90 días. */
fun renderPredictions(v: PredictionsView) {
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

fun renderVo2(v: MetricView, r: Rendimiento) {
    val fig = required<HTMLElement>("vo2-fig")
    bigFigure(fig, v.value, " ml/kg/min", v.detail, v.tone)
    pointsChart(
        required("ch-vo2"),
        r.vo2max.serie.map {
            it.fecha to it.valor
        },
        "c-run",
        "VO2max de Garmin, últimos 180 días",
        "",
        decimals = 1,
    )
}

fun renderIntensity(v: IntensityView?) {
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

fun renderEfficiency(v: EfficiencyView, r: Rendimiento) {
    val fig = required<HTMLElement>("ef-fig")
    bigFigure(fig, v.value, "", v.change, v.tone)
    fig.add(el("div", "row-sub", v.detail)).also { (it as HTMLElement).css("flex-basis", "100%") }
    pointsChart(
        required("ch-ef"),
        r.eficiencia.serie.map {
            it.fecha to it.ef
        },
        "c-run",
        "Eficiencia por rodaje suave, 56 días",
        "",
        decimals = 2,
    )
}
