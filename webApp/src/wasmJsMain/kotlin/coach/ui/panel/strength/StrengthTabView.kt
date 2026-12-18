package coach.ui.panel.strength

import coach.core.format.es
import coach.feature.panel.PanelAction
import coach.feature.panel.strength.E1rmRow
import coach.feature.panel.strength.MuscleRow
import coach.feature.panel.strength.MuscleStatus
import coach.feature.panel.strength.StrengthTab
import coach.feature.panel.strength.Trend
import coach.ui.chart.Charts
import coach.ui.chart.sparkChart
import coach.ui.components.cssClass
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.button
import coach.ui.dom.clear
import coach.ui.dom.css
import coach.ui.dom.el
import coach.ui.dom.icon
import coach.ui.dom.option
import coach.ui.dom.required
import coach.ui.panel.OpinionCard
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLSelectElement
import org.w3c.dom.events.Event

private const val NO_WEIGHTED_SETS = "Aún no hay series con peso"
private const val UNMAPPED = "Sin músculo asignado: "

/** Margen a la derecha de la barra más larga. */
private const val SCALE_HEADROOM = 1.05
private const val PERCENT = 100

/** Cómo se ve el estado de un músculo frente a su objetivo: icono, texto al pasar y lo que oye un lector. */
private class StatusStyle(val shape: Icon?, val iconClass: String, val title: String?, val spoken: String)

private val MuscleStatus.style: StatusStyle
    get() = when (this) {
        MuscleStatus.LOW -> StatusStyle(Icon.DOWN, "ico t-warn", "Por debajo del objetivo", " series, bajo")
        MuscleStatus.HIGH -> StatusStyle(Icon.UP, "ico t-warn", "Por encima del objetivo", " series, alto")
        MuscleStatus.OK -> StatusStyle(Icon.CHECK, "ico t-good", "Dentro del objetivo", " series, en objetivo")
        MuscleStatus.NONE -> StatusStyle(null, "", null, " series")
    }

/** Pestaña Fuerza: revisión semanal, series por músculo de la semana elegida y e1RM de cada ejercicio. */
internal class StrengthTabView(private val charts: Charts, private val onAction: (PanelAction) -> Unit) {
    private val weekSelect = required<HTMLSelectElement>("week")

    fun bind() {
        weekSelect.addEventListener("change", { _: Event -> onAction(PanelAction.SelectWeek(weekSelect.value)) })
    }

    fun render(tab: StrengthTab) {
        OpinionCard.STRENGTH.render(tab.latestSession)
        renderReviewCard(tab.review)
        fillWeekSelect(tab)
        renderWeek(tab)
        renderE1rm(tab.e1rm)
    }

    /** Series por músculo de la semana elegida (el selector ya la enseña). */
    fun renderWeek(tab: StrengthTab) = renderMuscles(tab.muscles, tab.unmapped)

    private fun fillWeekSelect(tab: StrengthTab) {
        weekSelect.clear()
        for (week in tab.weekOptions) weekSelect.add(option(week.label, week.value))
        weekSelect.value = tab.shownWeek
    }

    /** Barra de series de cada músculo sobre la franja de su objetivo, con su estado. */
    private fun renderMuscles(rows: List<MuscleRow>, unmapped: Collection<String>) {
        val scale = maxOf(1.0, rows.maxOfOrNull { maxOf(it.sets, it.targetHigh ?: 0.0) } ?: 1.0) * SCALE_HEADROOM
        fun percent(value: Double) = "${value / scale * PERCENT}%"
        val host = required<HTMLElement>("muscles")
        host.clear()
        for (muscle in rows) {
            val row = host.add(el("div", "mrow"))
            row.add(el("div", "name", muscle.name))
            val track = row.add(el("div", "track"))
            val targetLow = muscle.targetLow
            val targetHigh = muscle.targetHigh
            if (targetLow != null && targetHigh != null) {
                val band = track.add(el("div", "band"))
                band.css("left", percent(targetLow))
                band.css("width", percent(targetHigh - targetLow))
                row.setAttribute("title", "Objetivo ${targetLow.es()}-${targetHigh.es()}")
            }
            track.add(el("div", "bar")).css("width", percent(muscle.sets))
            val style = muscle.status.style
            val value = row.add(el("div", "mval"))
            value.add(el("span", null, muscle.sets.es()))
            style.shape?.let { value.add(icon(it, style.iconClass)) }
            style.title?.let { value.setAttribute("title", it) }
            value.setAttribute("aria-label", muscle.sets.es() + style.spoken)
        }
        if (unmapped.isNotEmpty()) host.add(el("p", "muted small", UNMAPPED + unmapped.joinToString(", ")))
    }

    /** e1RM por ejercicio; al tocar uno se despliega su gráfico (se dibuja la primera vez que se abre). */
    private fun renderE1rm(rows: List<E1rmRow>) {
        val host = required<HTMLElement>("e1rm")
        host.clear()
        if (rows.isEmpty()) {
            host.add(el("div", "empty", NO_WEIGHTED_SETS))
            return
        }
        for (exercise in rows) {
            val item = host.add(el("div", "erow-item"))
            val row = item.add(button("erow"))
            row.setAttribute("type", "button")
            row.setAttribute("aria-expanded", "false")
            val name = row.add(el("span", "ex"))
            name.add(el("span", "ex-name", exercise.exercise))
            name.add(el("span", "ex-sub", exercise.summary))
            row.add(sparkChart(exercise.weekly, "c-gym", width = 84.0, height = 30.0))
            val change = row.add(el("span", "chg " + exercise.changeTone.cssClass))
            when (exercise.trend) {
                Trend.UP -> change.add(icon(Icon.UP))
                Trend.DOWN -> change.add(icon(Icon.DOWN))
                null -> Unit
            }
            change.add(el("span", null, exercise.change))
            change.setAttribute("aria-label", exercise.changeLabel)
            val detail = item.add(el("div", "erow-detail"))
            detail.hidden = true
            row.addEventListener("click", { _: Event ->
                val isOpening = detail.hidden
                detail.hidden = !isOpening
                row.setAttribute("aria-expanded", isOpening.toString())
                if (isOpening && detail.firstChild == null) charts.mount(detail.add(el("div")), exercise.chart)
            })
        }
    }
}
