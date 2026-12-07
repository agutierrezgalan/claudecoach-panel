package coach.ui

import coach.data.Rendimiento
import coach.presentation.EfficiencyView
import coach.presentation.IntensityView
import coach.presentation.LoadView
import coach.presentation.MetricView
import coach.presentation.PredictionsView
import coach.presentation.ProgressionView
import coach.presentation.Tone
import coach.presentation.Trend
import coach.presentation.es
import org.w3c.dom.HTMLElement

// Pestaña Carrera: progresión (suma de votos), predicciones, VO2max, carga, intensidad y eficiencia.

fun renderProgression(v: ProgressionView) {
    titleWithPill(required("prog-title"), "Progresión", v.title, v.tone)
    required<HTMLElement>("prog-summary").textContent = v.summary
    val ul = required<HTMLElement>("prog-votes")
    ul.clear()
    for (vote in v.votes) {
        val li = ul.add(el("li"))
        val (cls, ic, word) = when (vote.trend) {
            Trend.UP -> Triple("vote up", Icon.UP, "sube")
            Trend.DOWN -> Triple("vote down", Icon.DOWN, "baja")
            Trend.FLAT -> Triple("vote", Icon.FLAT, "se mantiene")
        }
        val badge = li.add(el("span", cls))
        badge.setAttribute("role", "img")
        badge.setAttribute("aria-label", word)
        badge.add(icon(ic))
        val text = li.add(el("div"))
        text.add(el("b", null, vote.label))
        text.add(el("span", null, vote.detail))
    }
    notes(required("prog-missing"), v.missing, Icon.CLOCK)
}

/** Resumen de la progresión en Hoy: fila que lleva a la pestaña Carrera (el gesto se enlaza en PanelView). */
fun renderRunLink(v: ProgressionView) {
    val b = required<HTMLElement>("go-run")
    b.clear()
    b.add(icon(when (v.tone) { Tone.GOOD -> Icon.UP; Tone.WARN, Tone.BAD -> Icon.ALERT; Tone.MUTED -> Icon.FLAT }, "ico " + v.tone.css()))
    val main = b.add(el("span", "row-main"))
    main.add(el("span", "row-label", v.title))
    main.add(el("span", "row-sub", v.summary))
    (main.lastElementChild as HTMLElement).css("display", "block")
    b.add(icon(Icon.CHEVRON, "ico chev"))
    b.setAttribute("aria-label", "${v.title}: ${v.summary}. Abrir Carrera")
}

fun renderPredictions(v: PredictionsView, method: String) {
    val host = required<HTMLElement>("pred")
    host.clear()
    if (v.rows.isEmpty()) {
        host.add(el("div", "empty", "Sin VO2max de Garmin todavía: las predicciones salen de él"))
    } else {
        val t = host.add(el("table"))
        val head = t.add(el("thead")).add(el("tr"))
        val headers = listOf("Distancia", "Ahora", "vs hace 90 días") + if (v.hasGarmin) listOf("Garmin") else emptyList()
        headers.forEachIndexed { i, h -> head.add(el("th", if (i > 0) "n" else null, h)) }
        val body = t.add(el("tbody"))
        for (r in v.rows) {
            val tr = body.add(el("tr"))
            tr.add(el("td", null, r.distance))
            tr.add(el("td", "n strong", r.time))
            val c = tr.add(el("td", "n " + r.tone.css(), r.change.ifEmpty { "—" }))
            if (r.change.isNotEmpty()) c.setAttribute("aria-label", if (r.tone == Tone.GOOD) "${r.change}, más rápido" else r.change)
            if (r.garmin != null) tr.add(el("td", "n", r.garmin))
        }
    }
    required<HTMLElement>("pred-method").textContent = listOfNotNull(method, v.note).joinToString(". ")
}

fun renderVo2(v: MetricView, r: Rendimiento) {
    val fig = required<HTMLElement>("vo2-fig")
    bigFigure(fig, v.value, " ml/kg/min", v.detail, v.tone)
    pointsChart(required("ch-vo2"), r.vo2max.serie.map { it.fecha to it.valor }, "", "VO2max de Garmin, últimos 180 días")
}

fun renderLoad(v: LoadView, method: String) {
    titleWithPill(required("load-title"), "Carga", v.title, v.tone)
    figures(required("load-figs"), v.figures.map { it.label to it.value })
    legend(required("load-legend"), listOf("k0" to "Forma física (42 días)", "ks2" to "Fatiga (7 días)"), line = true)
    val s = v.series
    multiLineChart(
        required("ch-load"), s.map { it.fecha },
        listOf(LineSeries("Forma física", "", s.map { it.formaFisica }), LineSeries("Fatiga", "s2", s.map { it.fatiga })),
        "Forma física y fatiga, últimos 42 días",
    ) { i ->
        val p = s[i]
        listOf(dayLabel(p.fecha), "Forma física ${p.formaFisica.es()}", "Fatiga ${p.fatiga.es()}",
            "Frescura ${p.frescura.es()}", "TRIMP del día ${p.trimp.es(0)}")
    }
    val extra = listOf("Ratio agudo:crónico ${v.acwr} · monotonía ${v.monotony}")
    notes(required("load-reasons"), v.reasons + extra, if (v.tone == Tone.GOOD) Icon.INFO else Icon.ALERT)
    required<HTMLElement>("load-method").textContent =
        "$method. Frescura = forma − fatiga: negativa tras cargar, positiva cuando asimilas."
}

fun renderIntensity(v: IntensityView?) {
    val host = required<HTMLElement>("intensity")
    host.clear()
    if (v == null) {
        host.add(el("div", "empty", "Sin tiempo en zonas de FC en tus carreras de 28 días"))
        return
    }
    val head = host.add(el("div", "figure-row"))
    head.add(el("div", "big", v.model))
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
    legend(host.add(el("div", "legend")) as HTMLElement,
        v.parts.mapIndexed { i, p -> "k$i" to "${p.label} ${p.zones} · ${p.pct} %" })
    host.add(el("p", "muted small", v.detail + ". Lo que mejor funciona en fondo: ~80 % suave y el resto fuerte (Seiler)."))
}

fun renderEfficiency(v: EfficiencyView, r: Rendimiento) {
    val fig = required<HTMLElement>("ef-fig")
    bigFigure(fig, v.value, "", v.change, v.tone)
    fig.add(el("div", "row-sub", v.detail)).also { (it as HTMLElement).css("flex-basis", "100%") }
    pointsChart(required("ch-ef"), r.eficiencia.serie.map { it.fecha to it.ef }, "", "Eficiencia por rodaje suave, 56 días", decimals = 2)
}
