package coach.ui.panel.running

import coach.core.ui.Tone
import coach.feature.panel.running.EasyPaceModel
import coach.feature.panel.running.EfficiencyModel
import coach.feature.panel.running.IntensityModel
import coach.feature.panel.running.PredictionsModel
import coach.feature.panel.running.RecentRunRow
import coach.feature.panel.running.RunningTab
import coach.feature.panel.running.SpikesModel
import coach.ui.chart.Charts
import coach.ui.components.bigFigure
import coach.ui.components.cssClass
import coach.ui.components.legend
import coach.ui.components.listRow
import coach.ui.components.notes
import coach.ui.components.titleWithPill
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.css
import coach.ui.dom.el
import coach.ui.dom.required
import coach.ui.dom.setTextOrHide
import coach.ui.panel.OpinionCard
import org.w3c.dom.HTMLElement

private const val EASY_PACE_MISSING = "Hacen falta tu FC máxima y 2 rodajes suaves en 28 días"
private const val SPIKES_TITLE = "Picos de distancia"
private const val NO_PREDICTIONS = "Sin tramos rápidos de 5 o 10 km en tus carreras de 90 días"
private const val NO_REFERENCE = "sin referencia"
private const val FASTER = "más rápido"
private const val NO_INTENSITY = "Sin tiempo en zonas de FC en tus carreras de 28 días"
private const val INTENSITY_ADVICE = ". Lo que mejor funciona en fondo: ~80 % suave y el resto fuerte (Seiler)."
private const val NO_RECENT_RUNS = "Sin salidas en 14 días"
private const val PER_KM = " /km"
private const val VO2_UNIT = " ml/kg/min"

/** Por debajo de este %, el tramo de intensidad es demasiado estrecho para llevar su cifra dentro. */
private const val MIN_LABELLED_PERCENT = 12

/** Pestaña Carrera: ritmo de rodaje, picos de distancia, rendimiento (predicciones, VO2max, intensidad, eficiencia) y salidas. */
internal class RunningTabView(private val charts: Charts) {
    fun render(tab: RunningTab) {
        OpinionCard.RUNNING.render(tab.latestRun)
        renderEasyPace(tab.easyPace)
        renderSpikes(tab.spikes)
        tab.performance?.let { performance ->
            renderPredictions(performance.predictions)
            bigFigure(required("vo2-fig"), performance.vo2.value, VO2_UNIT, performance.vo2.detail, performance.vo2.tone)
            charts.mount(required("ch-vo2"), performance.vo2Chart)
            renderIntensity(performance.intensity)
            renderEfficiency(performance.efficiency)
            charts.mount(required("ch-ef"), performance.efficiencyChart)
        }
        setTextOrHide("track", tab.trackDays)
        charts.mount(required("run-weeks"), tab.weeks)
        renderRecentRuns(tab.recentRuns)
    }

    private fun renderEasyPace(easyPace: EasyPaceModel?) {
        val figure = required<HTMLElement>("ease-fig")
        val notesHost = required<HTMLElement>("ease-notes")
        val range = required<HTMLElement>("ease-range")
        if (easyPace == null) {
            figure.clear()
            figure.add(el("div", "empty", EASY_PACE_MISSING))
            notes(notesHost, emptyList())
            range.textContent = ""
            return
        }
        bigFigure(figure, easyPace.pace, PER_KM, easyPace.hrCap, Tone.MUTED)
        range.textContent = easyPace.range.orEmpty()
        notes(notesHost, listOfNotNull(easyPace.note))
    }

    private fun renderSpikes(spikes: SpikesModel) {
        titleWithPill(required("spike-title"), SPIKES_TITLE, spikes.title, spikes.tone)
        required<HTMLElement>("spike-summary").textContent = spikes.summary
        val host = required<HTMLElement>("spikes")
        host.clear()
        if (spikes.rows.isEmpty()) return
        val list = host.add(el("ul", "list"))
        for (spike in spikes.rows) {
            val label = "${spike.date} · ${spike.km} km"
            list.add(listRow(label, spike.excess, spike.label, tone = spike.tone, leadingIcon = Icon.ALERT, valueTone = spike.tone))
        }
    }

    /** Predicciones como marcadores de meta: distancia, tiempo y cambio frente a hace 90 días. */
    private fun renderPredictions(predictions: PredictionsModel) {
        val host = required<HTMLElement>("pred")
        host.clear()
        if (predictions.rows.isEmpty()) host.add(el("div", "card empty", NO_PREDICTIONS))
        for (race in predictions.rows) {
            val card = host.add(el("div", "race"))
            card.add(el("span", "race-dist", race.distance))
            card.add(el("b", "race-time", race.time))
            val change = card.add(el("span", "race-chg " + race.tone.cssClass, race.change.ifEmpty { NO_REFERENCE }))
            if (race.change.isNotEmpty()) {
                change.setAttribute("aria-label", if (race.tone == Tone.GOOD) "${race.change}, $FASTER" else race.change)
            }
        }
        required<HTMLElement>("pred-method").textContent = listOfNotNull(predictions.source, predictions.note).joinToString(". ")
    }

    /** Reparto de intensidad: barra por zonas (cada tramo con su % si cabe) y su leyenda. */
    private fun renderIntensity(intensity: IntensityModel?) {
        val host = required<HTMLElement>("intensity")
        host.clear()
        if (intensity == null) {
            host.add(el("div", "empty", NO_INTENSITY))
            return
        }
        host.add(el("div", "figure-row")).add(el("div", "big", intensity.headline))
        val bar = host.add(el("div", "seg-bar"))
        bar.setAttribute("role", "img")
        bar.setAttribute("aria-label", intensity.parts.joinToString(", ") { "${it.label} ${it.pct} %" })
        intensity.parts.forEachIndexed { zone, part ->
            if (part.pct <= 0) return@forEachIndexed
            val segment = bar.add(el("div", "part p$zone"))
            segment.css("flex", "${part.pct} 1 0")
            if (part.pct >= MIN_LABELLED_PERCENT) segment.textContent = "${part.pct} %"
            segment.setAttribute("title", "${part.label} (${part.zones}): ${part.pct} %")
        }
        val legendItems = intensity.parts.mapIndexed { zone, part -> "k$zone" to "${part.label} ${part.zones} · ${part.pct} %" }
        legend(host.add(el("div", "legend")), legendItems)
        host.add(el("p", "muted small", intensity.detail + INTENSITY_ADVICE))
    }

    private fun renderEfficiency(efficiency: EfficiencyModel) {
        val figure = required<HTMLElement>("ef-fig")
        bigFigure(figure, efficiency.value, "", efficiency.change, efficiency.tone)
        figure.add(el("div", "row-sub", efficiency.detail)).css("flex-basis", "100%")
    }

    /** Salidas de los últimos 14 días: fecha, barra de distancia, km, ritmo y FC. */
    private fun renderRecentRuns(runs: List<RecentRunRow>) {
        val host = required<HTMLElement>("runs")
        host.clear()
        if (runs.isEmpty()) {
            host.add(el("div", "empty", NO_RECENT_RUNS))
            return
        }
        for (run in runs) {
            val row = host.add(el("div", "run"))
            row.add(el("span", "run-date", run.date))
            row.add(el("span", "run-bar")).add(el("i")).css("width", "${run.barPercent}%")
            row.add(el("b", "run-km", run.km))
            row.add(el("span", "run-pace", run.pace))
            row.add(el("span", "run-hr", run.heartRate))
        }
    }
}
