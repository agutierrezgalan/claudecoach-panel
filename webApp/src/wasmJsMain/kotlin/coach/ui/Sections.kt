package coach.ui

import coach.core.format.es
import coach.core.ui.Tone
import coach.feature.panel.body.CompositionModel
import coach.feature.panel.body.NutritionModel
import coach.feature.panel.body.RecoveryModel
import coach.feature.panel.running.RunningTab
import coach.feature.panel.strength.E1rmRow
import coach.feature.panel.strength.MuscleRow
import coach.feature.panel.strength.MuscleStatus
import coach.feature.panel.strength.Trend
import coach.feature.panel.today.AlertItem
import coach.feature.panel.today.FreshnessRow
import coach.feature.panel.today.HeaderModel
import coach.feature.panel.today.KpiCard
import coach.feature.panel.today.ReadinessModel
import coach.feature.panel.today.SignalState
import coach.ui.chart.Charts
import coach.ui.chart.sparkChart
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

// Cada sección: modelo de vista -> DOM. Sin lógica de negocio (eso vive en los XxxPresenter de shared).

fun renderHeader(header: HeaderModel) {
    required<HTMLElement>("subtitle").textContent = header.subtitle
    // Número del dorsal: la semana del año
    required<HTMLElement>("readiness").setAttribute("data-num", header.weekNumber)
    val sync = required<HTMLElement>("sync")
    sync.clear()
    for (source in header.sources) {
        val item = el("span")
        // Fuente caída: icono de aviso (no basta con un punto hueco para verlo de un vistazo)
        if (source.isSynced) item.add(el("i", "dot")) else item.add(icon(Icon.ALERT))
        if (!source.isSynced) item.className = "off"
        item.add(el("span", null, source.name))
        item.setAttribute("aria-label", source.ariaLabel)
        item.setAttribute("title", source.title)
        sync.add(item)
    }
}

fun renderReadiness(r: ReadinessModel) {
    required<HTMLElement>("r-score").textContent = r.word
    required<HTMLElement>("r-title").textContent = r.title
    required<HTMLElement>("r-advice").textContent = r.advice
    // Dorsal: una ficha por señal; las que están fuera de tu normalidad, rellenas para que salten a la vista
    val lights = required<HTMLElement>("r-lights")
    lights.clear()
    for (s in r.signals) {
        val (cls, ic, word) = when (s.state) {
            SignalState.OK -> Triple("", Icon.CHECK, "en tu normalidad")
            SignalState.ALERT -> Triple("alert", Icon.ALERT, "fuera de tu normalidad")
            SignalState.MISSING -> Triple("missing", Icon.FLAT, "sin datos")
        }
        val li = lights.add(el("li", cls.ifEmpty { null })) as HTMLElement
        li.setAttribute("aria-label", "${s.label}: $word")
        li.add(icon(ic))
        li.add(el("span", null, s.label))
    }
    val notices = required<HTMLElement>("r-notices")
    notices.clear()
    notices.hidden = r.notices.isEmpty()
    for (n in r.notices) {
        notices.add(icon(Icon.INFO))
        notices.add(el("span", null, n))
    }
}

/** Señales del semáforo como tarjetas con su tendencia; tocar una abre su gráfico en Cuerpo. */
fun renderSignals(cards: List<KpiCard>, open: (String) -> Unit) {
    val host = required<HTMLElement>("r-signals")
    host.clear()
    for (c in cards) host.add(kpiCard(c, compact = false, onOpen = open))
}

/** La semana en cuatro cifras con su tendencia. */
fun renderWeekTiles(tiles: List<KpiCard>, open: (String) -> Unit) {
    val host = required<HTMLElement>("tiles")
    host.clear()
    for (t in tiles) host.add(kpiCard(t, compact = true, onOpen = open))
}

fun renderAlerts(items: List<AlertItem>) {
    val ul = required<HTMLElement>("alerts")
    ul.clear()
    if (items.isEmpty()) {
        ul.add(listRow("Todo en orden esta semana", leading = Icon.CHECK, tone = Tone.GOOD))
        return
    }
    for (a in items) ul.add(listRow(a.text, leading = a.tone.icon(), tone = a.tone))
}

fun renderMuscles(rows: List<MuscleRow>, unmapped: Collection<String>) {
    val max = maxOf(1.0, rows.maxOfOrNull { maxOf(it.sets, it.targetHigh ?: 0.0) } ?: 1.0) * 1.05
    val host = required<HTMLElement>("muscles")
    host.clear()
    for (r in rows) {
        val row = el("div", "mrow")
        row.add(el("div", "name", r.name))
        val track = el("div", "track")
        val targetLow = r.targetLow
        val targetHigh = r.targetHigh
        if (targetLow != null && targetHigh != null) {
            val band = el("div", "band")
            band.css("left", "${targetLow / max * 100}%")
            band.css("width", "${(targetHigh - targetLow) / max * 100}%")
            track.add(band)
            row.setAttribute("title", "Objetivo ${targetLow.es()}-${targetHigh.es()}")
        }
        val bar = el("div", "bar")
        bar.css("width", "${r.sets / max * 100}%")
        track.add(bar)
        row.add(track)
        val value = el("div", "mval")
        value.add(el("span", null, r.sets.es()))
        when (r.status) {
            MuscleStatus.LOW -> value.add(icon(Icon.DOWN, "ico t-warn")).also { value.setAttribute("title", "Por debajo del objetivo") }
            MuscleStatus.HIGH -> value.add(icon(Icon.UP, "ico t-warn")).also { value.setAttribute("title", "Por encima del objetivo") }
            MuscleStatus.OK -> value.add(icon(Icon.CHECK, "ico t-good")).also { value.setAttribute("title", "Dentro del objetivo") }
            MuscleStatus.NONE -> Unit
        }
        value.setAttribute(
            "aria-label",
            r.sets.es() + when (r.status) {
                MuscleStatus.LOW -> " series, bajo"
                MuscleStatus.HIGH -> " series, alto"
                MuscleStatus.OK -> " series, en objetivo"
                MuscleStatus.NONE -> " series"
            },
        )
        row.add(value)
        host.add(row)
    }
    if (unmapped.isNotEmpty()) host.add(el("p", "muted small", "Sin músculo asignado: " + unmapped.joinToString(", ")))
}

fun renderE1rm(rows: List<E1rmRow>) {
    val host = required<HTMLElement>("e1rm")
    host.clear()
    if (rows.isEmpty()) {
        host.add(el("div", "empty", "Aún no hay series con peso"))
        return
    }
    for (e in rows) {
        val item = host.add(el("div", "erow-item"))
        val row = item.add(el("button", "erow")) as HTMLElement
        row.setAttribute("type", "button")
        row.setAttribute("aria-expanded", "false")
        val ex = row.add(el("span", "ex"))
        ex.add(el("span", "ex-name", e.exercise))
        ex.add(el("span", "ex-sub", e.summary))
        row.add(sparkChart(e.weekly, "c-gym", width = 84.0, height = 30.0))
        val chg = el("span", "chg " + e.changeTone.css())
        when (e.trend) {
            Trend.UP -> chg.add(icon(Icon.UP))
            Trend.DOWN -> chg.add(icon(Icon.DOWN))
            null -> Unit
        }
        chg.add(el("span", null, e.change))
        chg.setAttribute("aria-label", e.changeLabel)
        row.add(chg)
        val detail = item.add(el("div", "erow-detail")) as HTMLElement
        detail.hidden = true
        row.addEventListener("click", { _: Event ->
            val open = detail.hidden
            detail.hidden = !open
            row.setAttribute("aria-expanded", open.toString())
            if (open && detail.firstChild == null) Charts.mount(detail.add(el("div")) as HTMLElement, e.chart)
        })
    }
}

private fun setText(id: String, text: String?) {
    val e = required<HTMLElement>(id)
    e.textContent = text.orEmpty()
    e.hidden = text == null
}

fun renderComposition(v: CompositionModel?) {
    val card = required<HTMLElement>("body-card")
    card.hidden = v == null
    if (v == null) return
    required<HTMLElement>("body-title").textContent = listOfNotNull(v.title, v.phase).joinToString(" · ")
    val stats = required<HTMLElement>("body-stats")
    stats.clear()
    for (s in v.stats) {
        val box = el("div", "stat")
        box.add(el("div", "lbl", s.label))
        box.add(el("div", "val", s.value))
        if (s.delta.isNotEmpty()) box.add(el("div", "dlt " + s.tone.css(), s.delta))
        stats.add(box)
    }
    val segs = required<HTMLElement>("body-segments")
    segs.clear()
    segs.hidden = v.segments.isEmpty()
    if (v.segments.isNotEmpty()) segs.add(el("span", "seg-lbl", "Masa magra:"))
    for (s in v.segments) {
        val chip = el("span", "seg")
        chip.add(el("span", "seg-lbl", s.label + " "))
        chip.add(el("b", s.tone.css(), s.delta))
        segs.add(chip)
    }
    setText("body-note", v.note)
    setText("body-rate", v.rate)
    Charts.mount(required("ch-muscle"), v.muscleChart)
    Charts.mount(required("ch-fat"), v.fatChart)
    setText("body-series-note", v.seriesNote)
}

fun renderNutrition(v: NutritionModel?) {
    val card = required<HTMLElement>("diet-card")
    card.hidden = v == null
    if (v == null) return
    required<HTMLElement>("diet-note").textContent = v.note
    val host = required<HTMLElement>("diet")
    host.clear()
    val t = el("table")
    val head = el("tr")
    listOf("Día", "kcal", "Prot. g/kg", "HC g/kg", "Grasa g").forEachIndexed { i, h -> head.add(el("th", if (i > 0) "n" else null, h)) }
    t.add(el("thead")).add(head)
    val body = el("tbody")
    for (r in v.rows) {
        val tr = el("tr")
        tr.add(el("td", null, r.type))
        tr.add(el("td", "n", r.kcal))
        tr.add(el("td", "n " + r.proteinTone.css(), r.proteinPerKg))
        tr.add(el("td", "n", r.carbsPerKg))
        tr.add(el("td", "n", r.fat))
        body.add(tr)
    }
    t.add(body)
    host.add(t)
    setText("diet-week", v.week)
}

fun renderRunning(tab: RunningTab) {
    setText("track", tab.trackDays)
    Charts.mount(required("run-weeks"), tab.weeks)
    val host = required<HTMLElement>("runs")
    host.clear()
    if (tab.recentRuns.isEmpty()) {
        host.add(el("div", "empty", "Sin salidas en 14 días"))
        return
    }
    for (r in tab.recentRuns) {
        val row = host.add(el("div", "run"))
        row.add(el("span", "run-date", r.date))
        val track = row.add(el("span", "run-bar"))
        val bar = track.add(el("i")) as HTMLElement
        bar.css("width", "${r.barPercent}%")
        row.add(el("b", "run-km", r.km))
        row.add(el("span", "run-pace", r.pace))
        row.add(el("span", "run-hr", r.heartRate))
    }
}

fun renderRecovery(v: RecoveryModel) {
    Charts.mount(required("ch-hrv"), v.hrv)
    Charts.mount(required("ch-sleep"), v.sleep)
    Charts.mount(required("ch-rhr"), v.restingHeartRate)
    Charts.mount(required("ch-weight"), v.weight)
    val host = required<HTMLElement>("daily-table")
    host.clear()
    host.add(
        table(
            listOf("Día", "Sueño", "HRV", "FC rep.", "Peso", "Km", "Gym"),
            v.table.map { listOf(it.day, it.sleep, it.hrv, it.restingHeartRate, it.weight, it.km, it.gym) },
            setOf(1, 2, 3, 4, 5),
        ),
    )
}

fun renderFresh(rows: List<FreshnessRow>) {
    val ul = required<HTMLElement>("fresh")
    ul.clear()
    for (row in rows) ul.add(listRow(row.label, row.value))
}
