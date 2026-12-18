package coach.ui

import coach.core.format.es
import coach.core.format.hoursMinutes
import coach.core.format.weekLabel
import coach.core.ui.Tone
import coach.data.panel.Dia
import coach.data.panel.Estado
import coach.data.panel.Metricas
import coach.feature.panel.body.CompositionView
import coach.feature.panel.body.NutritionView
import coach.feature.panel.running.RunningPresenter
import coach.feature.panel.strength.MuscleRow
import coach.feature.panel.strength.MuscleStatus
import coach.feature.panel.strength.StrengthPresenter
import coach.feature.panel.today.AlertItem
import coach.feature.panel.today.KpiCard
import coach.feature.panel.today.ReadinessView
import coach.feature.panel.today.SignalState
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import kotlin.math.abs

// Cada sección: modelo de vista -> DOM. Sin lógica de negocio (eso vive en los XxxPresenter de shared).

fun renderHeader(fecha: String, semana: String, estado: Map<String, Estado>) {
    required<HTMLElement>("subtitle").textContent = "${dayLabel(fecha)} · ${weekLabel(semana)}"
    // Número del dorsal: la semana del año
    required<HTMLElement>("readiness").setAttribute("data-num", semana.substringAfter("-W").trimStart('0'))
    val sync = required<HTMLElement>("sync")
    sync.clear()
    for ((src, name) in listOf("garmin" to "Garmin", "hevy" to "Hevy")) {
        val s = estado[src]
        val ok = s?.ok == true
        val item = el("span")
        // Fuente caída: icono de aviso (no basta con un punto hueco para verlo de un vistazo)
        if (ok) item.add(el("i", "dot")) else item.add(icon(Icon.ALERT))
        if (!ok) item.className = "off"
        item.add(el("span", null, name))
        item.setAttribute("aria-label", name + if (ok) " sincronizado" else " sin sincronizar")
        item.setAttribute(
            "title",
            when {
                s == null -> "$name: sin datos"
                ok -> "$name: última sincronización ${s.ultimaOk.orEmpty()}"
                else -> "$name: falló (último OK ${s.ultimaOk ?: "nunca"})"
            },
        )
        sync.add(item)
    }
}

fun renderReadiness(r: ReadinessView) {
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

fun renderE1rm(m: Metricas) {
    val host = required<HTMLElement>("e1rm")
    host.clear()
    if (m.fuerza.e1rm.isEmpty()) {
        host.add(el("div", "empty", "Aún no hay series con peso"))
        return
    }
    val weeks = m.fuerza.semanas.map { it.semana }
    for (e in m.fuerza.e1rm) {
        val item = host.add(el("div", "erow-item"))
        val row = item.add(el("button", "erow")) as HTMLElement
        row.setAttribute("type", "button")
        row.setAttribute("aria-expanded", "false")
        val ex = row.add(el("span", "ex"))
        ex.add(el("span", "ex-name", e.ejercicio))
        val last = e.ultima
        ex.add(
            el(
                "span",
                "ex-sub",
                "e1RM ${e.reciente.es(1, " kg")}" +
                    (if (last != null) " · últ. ${last.kg.es(1, " kg")} × ${last.reps ?: "—"}" else ""),
            ),
        )
        val series = weeks.map { e.porSemana[it] }
        row.add(spark(series, "c-gym", w = 84.0, h = 30.0))
        val c = e.cambio
        val chg = el("span", "chg " + StrengthPresenter.changeTone(c).css())
        when {
            c == null -> Unit
            c > 0 -> chg.add(icon(Icon.UP))
            c < 0 -> chg.add(icon(Icon.DOWN))
        }
        chg.add(el("span", null, if (c == null) "—" else abs(c).es(1, " %")))
        chg.setAttribute("aria-label", if (c == null) "sin cambio calculable" else "cambio ${c.es(1)} %")
        row.add(chg)
        val detail = item.add(el("div", "erow-detail")) as HTMLElement
        detail.hidden = true
        row.addEventListener("click", { _: Event ->
            val open = detail.hidden
            detail.hidden = !open
            row.setAttribute("aria-expanded", open.toString())
            if (open && detail.firstChild == null) {
                val ch = detail.add(el("div")) as HTMLElement
                Charts.mount(
                    ch,
                    ChartSpec(
                        label = "e1RM de ${e.ejercicio} por semana",
                        n = weeks.size,
                        xLabel = { weekLabel(weeks[it]) },
                        series = listOf(Series("e1RM", "c-gym", series, Mark.AREA, connect = true)),
                        decimals = 0,
                        height = 150,
                        xTicks = 4,
                        readout = { i ->
                            if (i == null) {
                                Readout("Mejor e1RM por semana", listOf("c-gym" to "ahora ${e.reciente.es(1, " kg")}"))
                            } else {
                                Readout("Semana ${weekLabel(weeks[i])}", listOf("c-gym" to (series[i]?.es(1, " kg") ?: "sin series")))
                            }
                        },
                    ),
                )
            }
        })
    }
}

private fun setText(id: String, text: String?) {
    val e = required<HTMLElement>(id)
    e.textContent = text.orEmpty()
    e.hidden = text == null
}

fun renderComposition(v: CompositionView?) {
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
    pointsChart(required("ch-muscle"), v.muscleSeries, "c-body", "Masa muscular por medición", " kg")
    pointsChart(required("ch-fat"), v.fatSeries, "c-body", "Masa grasa por medición", " kg")
    setText("body-series-note", v.seriesNote)
}

fun renderNutrition(v: NutritionView?) {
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

fun renderRunning(m: Metricas) {
    setText("track", RunningPresenter.trackDays(m.carrera.diasPista))
    val weeks = m.carrera.semanas
    val current = weeks.indexOfFirst { it.semana == m.semanaActual }
    Charts.mount(
        required("run-weeks"),
        ChartSpec(
            label = "Km de carrera por semana",
            n = weeks.size,
            xLabel = { weekLabel(weeks[it].semana) },
            series = listOf(Series("Km", "c-run", weeks.map { it.km }, Mark.BARS)),
            partial = if (current >= 0) setOf(current) else emptySet(),
            xTicks = weeks.size,
            height = 190,
            empty = "Sin carreras registradas",
            readout = { i ->
                if (i == null) {
                    val done = weeks.filterIndexed { k, _ -> k != current }.filter { it.km > 0 }
                    Readout(
                        "${weeks.size} semanas",
                        listOfNotNull(
                            done.takeIf { it.isNotEmpty() }?.let { "c-run" to "media ${it.map { w -> w.km }.average().es(1, " km")}" },
                            done.maxByOrNull { it.km }?.let { null to "máx. ${it.km.es(1)}" },
                        ),
                    )
                } else {
                    val w = weeks[i]
                    Readout(
                        "${weekLabel(w.semana)}${if (i == current) " · en curso" else ""}",
                        listOfNotNull(
                            "c-run" to w.km.es(1, " km"),
                            null to "${w.salidas} salidas",
                            w.ritmo?.let { null to "$it /km" },
                            w.larga.takeIf { it > 0 }?.let { null to "larga ${it.es(1)}" },
                        ),
                    )
                }
            },
        ),
    )
    val host = required<HTMLElement>("runs")
    host.clear()
    val runs = m.carrera.recientes.reversed()
    if (runs.isEmpty()) {
        host.add(el("div", "empty", "Sin salidas en 14 días"))
        return
    }
    val longest = runs.maxOf { it.km }.takeIf { it > 0 } ?: 1.0
    for (r in runs) {
        val row = host.add(el("div", "run"))
        row.add(el("span", "run-date", dayLabel(r.fecha)))
        val track = row.add(el("span", "run-bar"))
        val bar = track.add(el("i")) as HTMLElement
        bar.css("width", "${(r.km / longest * 100).coerceIn(4.0, 100.0)}%")
        row.add(el("b", "run-km", r.km.es(1)))
        row.add(el("span", "run-pace", r.ritmo?.let { "$it /km" } ?: "—"))
        row.add(el("span", "run-hr", r.fc?.let { "${it.es(0)} ppm" } ?: "—"))
    }
}

fun renderRecovery(all: List<Dia>, n: Int, sleepTarget: Double) {
    val days = all.takeLast(n)
    dailyChart(required("ch-hrv"), days, { it.hrv }, "HRV", " ms", band = Dia::hrvLo to Dia::hrvHi)
    dailyChart(
        required("ch-sleep"),
        days,
        { it.sueno },
        "Sueño",
        " h",
        bars = true,
        reference = sleepTarget to "objetivo ${sleepTarget.es()} h",
        format = { hoursMinutes(it) },
    )
    dailyChart(required("ch-rhr"), days, { it.fcr }, "FC en reposo", " ppm")
    dailyChart(required("ch-weight"), days, { it.peso }, "Peso", " kg", decimals = 1)
    val host = required<HTMLElement>("daily-table")
    host.clear()
    host.add(
        table(
            listOf("Día", "Sueño", "HRV", "FC rep.", "Peso", "Km", "Gym"),
            all.reversed().map {
                listOf(
                    shortDayLabel(it.d),
                    it.sueno?.let(::hoursMinutes) ?: "—",
                    it.hrv.es(),
                    it.fcr.es(),
                    it.peso.es(2),
                    it.km.es(),
                    if ((it.gym ?: 0) > 0) "sí" else "",
                )
            },
            setOf(1, 2, 3, 4, 5),
        ),
    )
}

private val FRESH_NAMES = mapOf(
    "hevy_ultimo_entreno" to "Último entreno (Hevy)",
    "garmin_ultima_actividad" to "Última actividad (Garmin)",
    "garmin_ultimo_sueno" to "Último sueño",
    "garmin_ultimo_hrv" to "Último HRV",
    "garmin_ultimo_peso" to "Último peso",
)

fun renderFresh(frescura: Map<String, String?>) {
    val ul = required<HTMLElement>("fresh")
    ul.clear()
    for ((k, v) in frescura) ul.add(listRow(FRESH_NAMES[k] ?: k, if (v != null) dayLabel(v) else "—"))
}
