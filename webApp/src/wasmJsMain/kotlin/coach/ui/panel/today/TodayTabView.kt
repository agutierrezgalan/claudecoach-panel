package coach.ui.panel.today

import coach.core.ui.Tone
import coach.feature.panel.energy.EnergyModel
import coach.feature.panel.running.RunLinkModel
import coach.feature.panel.today.AlertItem
import coach.feature.panel.today.FreshnessRow
import coach.feature.panel.today.KpiCard
import coach.feature.panel.today.ReadinessModel
import coach.feature.panel.today.SignalState
import coach.feature.panel.today.TodayTab
import coach.ui.components.cssClass
import coach.ui.components.icon
import coach.ui.components.kpiCard
import coach.ui.components.listRow
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.el
import coach.ui.dom.icon
import coach.ui.dom.required
import coach.ui.dom.setVisible
import coach.ui.panel.OpinionCard
import org.w3c.dom.HTMLElement

private const val ALL_CLEAR = "Todo en orden esta semana"
private const val EASY_RUN = "Rodaje suave"
private const val PER_KM = " /km"
private const val NO_PACE = "—"
private const val KCAL = " kcal"
private const val TODAY = "Hoy"

/** Cómo se ve cada señal en el dorsal: clase CSS, icono y lo que oye un lector de pantalla. */
private class SignalStyle(val cssClass: String?, val shape: Icon, val spoken: String)

private val SignalState.style: SignalStyle
    get() = when (this) {
        SignalState.OK -> SignalStyle(null, Icon.CHECK, "en tu normalidad")
        SignalState.ALERT -> SignalStyle("alert", Icon.ALERT, "fuera de tu normalidad")
        SignalState.MISSING -> SignalStyle("missing", Icon.FLAT, "sin datos")
    }

/** Pestaña Hoy: el dorsal con la preparación, las señales, la semana, avisos y lo último de cada fuente. */
internal class TodayTabView(private val onOpen: (cardKey: String) -> Unit) {
    fun render(tab: TodayTab, energy: EnergyModel?) {
        renderReadiness(tab.readiness)
        // Señales del semáforo y la semana en cuatro cifras; tocar una tarjeta abre su gráfico
        renderCards("r-signals", tab.signalCards, isCompact = false)
        renderCards("tiles", tab.weekTiles, isCompact = true)
        OpinionCard.TODAY.render(tab.latestSession)
        renderEnergy(energy)
        renderAlerts(tab.alerts)
        renderRunLink(tab.runLink)
        renderFreshness(tab.freshness)
    }

    private fun renderReadiness(readiness: ReadinessModel) {
        required<HTMLElement>("r-score").textContent = readiness.word
        required<HTMLElement>("r-title").textContent = readiness.title
        required<HTMLElement>("r-advice").textContent = readiness.advice
        // Dorsal: una ficha por señal; las que están fuera de tu normalidad, rellenas para que salten a la vista
        val lights = required<HTMLElement>("r-lights")
        lights.clear()
        for (signal in readiness.signals) {
            val style = signal.state.style
            val light = lights.add(el("li", style.cssClass))
            light.setAttribute("aria-label", "${signal.label}: ${style.spoken}")
            light.add(icon(style.shape))
            light.add(el("span", null, signal.label))
        }
        val notices = required<HTMLElement>("r-notices")
        notices.clear()
        notices.hidden = readiness.notices.isEmpty()
        for (notice in readiness.notices) {
            notices.add(icon(Icon.INFO))
            notices.add(el("span", null, notice))
        }
    }

    private fun renderCards(hostId: String, cards: List<KpiCard>, isCompact: Boolean) {
        val host = required<HTMLElement>(hostId)
        host.clear()
        for (card in cards) host.add(kpiCard(card, isCompact, onOpen))
    }

    /** Calorías gastadas: el resumen va aquí; el gráfico de 14 días, en Cuerpo. */
    private fun renderEnergy(energy: EnergyModel?) {
        required<HTMLElement>("kcal-card").setVisible(energy != null)
        if (energy == null) return
        val rows = required<HTMLElement>("kcal-rows")
        rows.clear()
        rows.add(listRow(TODAY, energy.today, energy.todaySub, unit = KCAL))
        for (row in energy.rows) rows.add(listRow(row.label, row.value, row.sub.ifEmpty { null }, unit = KCAL))
        required<HTMLElement>("kcal-note").textContent = energy.note
    }

    private fun renderAlerts(alerts: List<AlertItem>) {
        val list = required<HTMLElement>("alerts")
        list.clear()
        if (alerts.isEmpty()) {
            list.add(listRow(ALL_CLEAR, leadingIcon = Icon.CHECK, tone = Tone.GOOD))
            return
        }
        for (alert in alerts) list.add(listRow(alert.text, leadingIcon = alert.tone.icon, tone = alert.tone))
    }

    /** Resumen de la carrera: el ritmo de rodaje y, si hay, el pico de la semana (abre la pestaña Carrera). */
    private fun renderRunLink(link: RunLinkModel) {
        val button = required<HTMLElement>("go-run")
        button.clear()
        val main = button.add(el("span", "link-main"))
        main.add(el("span", "link-kicker", EASY_RUN))
        val pace = main.add(el("b", "link-big", link.pace ?: NO_PACE))
        if (link.pace != null) pace.add(el("small", null, PER_KM))
        main.add(el("span", "link-sub", link.sub))
        link.flag?.let { flag ->
            val shown = main.add(el("span", "link-flag " + flag.tone.cssClass))
            shown.add(icon(Icon.ALERT))
            shown.add(el("span", null, flag.text))
        }
        button.add(icon(Icon.CHEVRON, "ico chev"))
        button.setAttribute("aria-label", link.ariaLabel)
    }

    /** Lo último que llegó de cada fuente. */
    private fun renderFreshness(rows: List<FreshnessRow>) {
        val list = required<HTMLElement>("fresh")
        list.clear()
        for (row in rows) list.add(listRow(row.label, row.value))
    }
}
