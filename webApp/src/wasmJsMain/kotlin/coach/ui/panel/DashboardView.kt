package coach.ui.panel

import coach.feature.panel.Dashboard
import coach.feature.panel.PanelAction
import coach.feature.panel.PanelUiState
import coach.feature.panel.today.HeaderModel
import coach.ui.chart.Charts
import coach.ui.dom.Icon
import coach.ui.dom.add
import coach.ui.dom.clear
import coach.ui.dom.el
import coach.ui.dom.icon
import coach.ui.dom.required
import coach.ui.panel.body.BodyTabView
import coach.ui.panel.running.RunningTabView
import coach.ui.panel.strength.StrengthTabView
import coach.ui.panel.today.TodayTabView
import kotlinx.browser.window
import org.w3c.dom.HTMLElement

/**
 * El panel con datos: cabecera y pestañas. Cada pestaña monta sus gráficos siempre en el mismo orden (ese orden
 * numera los ids de sus degradados).
 */
internal class DashboardView(charts: Charts, tabs: TabNavigator, onAction: (PanelAction) -> Unit) {
    private val today = TodayTabView(onOpen = tabs::open)
    private val running = RunningTabView(charts)
    private val strength = StrengthTabView(charts, onAction)
    private val body = BodyTabView(charts, onAction)

    fun bind() {
        strength.bind()
        body.bind()
    }

    /** Datos nuevos: se pinta todo. */
    fun render(dashboard: Dashboard, recoveryDays: Int) {
        showReadinessLevel(dashboard.today.readiness.nivel)
        renderHeader(dashboard.header)
        today.render(dashboard.today, dashboard.energy)
        running.render(dashboard.running)
        strength.render(dashboard.strength)
        body.render(dashboard.body, dashboard.energy, recoveryDays)
        window.requestAnimationFrame { updateThemeColor() }
    }

    /** Mismos datos con otra semana u otro rango de días: solo se repinta lo que depende de esa elección. */
    fun renderChoice(previous: PanelUiState.Ready, current: PanelUiState.Ready) {
        if (current.dashboard.strength != previous.dashboard.strength) strength.renderWeek(current.dashboard.strength)
        if (current.recoveryDays != previous.recoveryDays) body.renderRange(current.recoveryDays, current.dashboard.body.recovery)
    }

    private fun renderHeader(header: HeaderModel) {
        required<HTMLElement>("subtitle").textContent = header.subtitle
        // Número del dorsal: la semana del año
        required<HTMLElement>("readiness").setAttribute("data-num", header.weekNumber)
        val sync = required<HTMLElement>("sync")
        sync.clear()
        for (source in header.sources) {
            val item = sync.add(el("span", if (source.isSynced) null else "off"))
            // Fuente caída: icono de aviso (un punto hueco no se ve de un vistazo)
            item.add(if (source.isSynced) el("i", "dot") else icon(Icon.ALERT))
            item.add(el("span", null, source.name))
            item.setAttribute("aria-label", source.ariaLabel)
            item.setAttribute("title", source.title)
        }
    }
}
