package coach.ui.panel.body

import coach.feature.panel.PanelAction
import coach.feature.panel.body.BodyTab
import coach.feature.panel.body.CompositionModel
import coach.feature.panel.body.NutritionModel
import coach.feature.panel.body.RecoveryModel
import coach.feature.panel.energy.EnergyModel
import coach.ui.chart.Charts
import coach.ui.components.cssClass
import coach.ui.components.dataTable
import coach.ui.components.legend
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.el
import coach.ui.dom.queryAll
import coach.ui.dom.required
import coach.ui.dom.setTextOrHide
import coach.ui.dom.setVisible
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

/** Botones de rango de las gráficas de recuperación (14, 28 y 56 días), con su número en data-days. */
private const val RANGE_BUTTONS = "#range button"
private const val DAYS = "data-days"

private val ENERGY_LEGEND = listOf("c-body" to "Garmin (reposo + activas)", "c-gym" to "Gimnasio sin reloj", "target" to "Plan")
private const val ENERGY_PLAN_KEY = "Raya: kcal del plan ese día. Hoy va más claro porque el día aún no ha acabado."
private val ENERGY_SESSION_HEADERS = listOf("Gimnasio · 7 días", "", "kcal extra")
private const val LEAN_MASS = "Masa magra:"
private val NUTRITION_HEADERS = listOf("Día", "kcal", "Prot. g/kg", "HC g/kg", "Grasa g")
private val DAILY_HEADERS = listOf("Día", "Sueño", "HRV", "FC rep.", "Peso", "Km", "Gym")

/** Día y Gym son texto; el resto, cifras (alineadas a la derecha). */
private val DAILY_NUMERIC_COLUMNS = DAILY_HEADERS.indices.toSet() - setOf(0, DAILY_HEADERS.lastIndex)

/** Pestaña Cuerpo: gasto de energía, composición (InBody), dieta y recuperación con su rango de días. */
internal class BodyTabView(private val charts: Charts, private val onAction: (PanelAction) -> Unit) {
    fun bind() {
        for (button in queryAll(RANGE_BUTTONS)) {
            button.addEventListener("click", { _: Event ->
                val days = button.getAttribute(DAYS)?.toIntOrNull() ?: return@addEventListener
                onAction(PanelAction.SelectRecoveryRange(days))
            })
        }
    }

    fun render(tab: BodyTab, energy: EnergyModel?, recoveryDays: Int) {
        renderEnergyChart(energy)
        renderComposition(tab.composition)
        renderNutrition(tab.nutrition)
        renderRange(recoveryDays, tab.recovery)
    }

    /** Gráficas de recuperación del rango elegido, con su botón marcado. */
    fun renderRange(days: Int, recovery: RecoveryModel) {
        for (button in queryAll(
            RANGE_BUTTONS,
        )) {
            button.setAttribute("aria-checked", (button.getAttribute(DAYS) == days.toString()).toString())
        }
        charts.mount(required("ch-hrv"), recovery.hrv)
        charts.mount(required("ch-sleep"), recovery.sleep)
        charts.mount(required("ch-rhr"), recovery.restingHeartRate)
        charts.mount(required("ch-weight"), recovery.weight)
        val table = required<HTMLElement>("daily-table")
        table.clear()
        val rows = recovery.table.map { listOf(it.day, it.sleep, it.hrv, it.restingHeartRate, it.weight, it.km, it.gym) }
        table.add(dataTable(DAILY_HEADERS, rows, DAILY_NUMERIC_COLUMNS))
    }

    /** Calorías gastadas en 14 días, apiladas por fuente y con la raya del plan (el resumen va en Hoy). */
    private fun renderEnergyChart(energy: EnergyModel?) {
        required<HTMLElement>("kcal-chart-card").setVisible(energy != null)
        if (energy == null) return
        legend(required("kcal-legend"), ENERGY_LEGEND)
        required<HTMLElement>("kcal-plan-key").textContent = ENERGY_PLAN_KEY
        charts.mount(required("ch-kcal"), energy.chart)
        val sessions = required<HTMLElement>("kcal-sessions")
        sessions.clear()
        sessions.setVisible(energy.sessions.isNotEmpty())
        if (energy.sessions.isNotEmpty()) {
            sessions.add(dataTable(ENERGY_SESSION_HEADERS, energy.sessions.map { listOf(it.title, it.sub, it.value) }, setOf(2)))
        }
    }

    /** Último InBody: cifras con su cambio, masa magra por segmento y evolución de músculo y grasa. */
    private fun renderComposition(composition: CompositionModel?) {
        required<HTMLElement>("body-card").setVisible(composition != null)
        if (composition == null) return
        required<HTMLElement>("body-title").textContent = listOfNotNull(composition.title, composition.phase).joinToString(" · ")
        val stats = required<HTMLElement>("body-stats")
        stats.clear()
        for (stat in composition.stats) {
            val box = stats.add(el("div", "stat"))
            box.add(el("div", "lbl", stat.label))
            box.add(el("div", "val", stat.value))
            if (stat.delta.isNotEmpty()) box.add(el("div", "dlt " + stat.tone.cssClass, stat.delta))
        }
        val segments = required<HTMLElement>("body-segments")
        segments.clear()
        segments.hidden = composition.segments.isEmpty()
        if (composition.segments.isNotEmpty()) segments.add(el("span", "seg-lbl", LEAN_MASS))
        for (segment in composition.segments) {
            val chip = segments.add(el("span", "seg"))
            chip.add(el("span", "seg-lbl", segment.label + " "))
            chip.add(el("b", segment.tone.cssClass, segment.delta))
        }
        setTextOrHide("body-note", composition.note)
        setTextOrHide("body-rate", composition.rate)
        charts.mount(required("ch-muscle"), composition.muscleChart)
        charts.mount(required("ch-fat"), composition.fatChart)
        setTextOrHide("body-series-note", composition.seriesNote)
    }

    /** Plan de la dieta por tipo de día, con la proteína coloreada según llegue o no a su objetivo. */
    private fun renderNutrition(nutrition: NutritionModel?) {
        required<HTMLElement>("diet-card").setVisible(nutrition != null)
        if (nutrition == null) return
        required<HTMLElement>("diet-note").textContent = nutrition.note
        val host = required<HTMLElement>("diet")
        host.clear()
        val table = host.add(el("table"))
        val head = table.add(el("thead")).add(el("tr"))
        NUTRITION_HEADERS.forEachIndexed { column, header -> head.add(el("th", if (column > 0) "n" else null, header)) }
        val body = table.add(el("tbody"))
        for (day in nutrition.rows) {
            val row = body.add(el("tr"))
            row.add(el("td", null, day.type))
            row.add(el("td", "n", day.kcal))
            row.add(el("td", "n " + day.proteinTone.cssClass, day.proteinPerKg))
            row.add(el("td", "n", day.carbsPerKg))
            row.add(el("td", "n", day.fat))
        }
        setTextOrHide("diet-week", nutrition.week)
    }
}
