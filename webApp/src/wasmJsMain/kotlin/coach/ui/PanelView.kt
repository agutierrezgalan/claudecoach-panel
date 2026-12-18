package coach.ui

import coach.feature.panel.Dashboard
import coach.feature.panel.PanelAction
import coach.feature.panel.PanelUiState
import coach.feature.panel.PanelViewModel
import coach.feature.panel.strength.StrengthTab
import coach.ui.chart.Charts
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLFormElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.HTMLOptionElement
import org.w3c.dom.HTMLSelectElement
import org.w3c.dom.events.Event

/** Enlaza el estado del ViewModel con el DOM y los gestos del usuario con sus acciones. */
class PanelView(private val viewModel: PanelViewModel, private val notebook: CuadernoView, private val scope: CoroutineScope) {
    private val boot = required<HTMLElement>("boot")
    private val lock = required<HTMLElement>("lock")
    private val app = required<HTMLElement>("app")
    private val loginButton = required<HTMLButtonElement>("passkey-login")
    private val registerBox = required<HTMLElement>("register-box")
    private val registerForm = required<HTMLFormElement>("register-form")
    private val password = required<HTMLInputElement>("pw")
    private val registerButton = required<HTMLButtonElement>("register")
    private val lockMessage = required<HTMLElement>("lock-msg")
    private val weekSelect = required<HTMLSelectElement>("week")
    private val tabs = listOf("hoy", "carrera", "fuerza", "cuerpo", "cuaderno")
    private val offlineScreen = required<HTMLElement>("tab-offline")

    private var currentTab = "hoy"

    /** Sin conexión (con sesión de antes): solo el cuaderno; el resto enseña «Sin red». */
    private var offline = false

    /** Último panel pintado: decide si se repinta todo (datos nuevos) o solo lo que eligió el usuario. */
    private var shown: PanelUiState.Ready? = null

    fun bind() {
        loginButton.addEventListener("click", { _: Event -> viewModel.onAction(PanelAction.LogIn) })
        registerForm.addEventListener("submit", { ev: Event ->
            ev.preventDefault()
            viewModel.onAction(PanelAction.Register(password.value))
        })
        required<HTMLButtonElement>("logout").addEventListener("click", { _: Event -> viewModel.onAction(PanelAction.LogOut) })
        weekSelect.addEventListener("change", { _: Event -> viewModel.onAction(PanelAction.SelectWeek(weekSelect.value)) })
        Charts.bind()
        for (button in queryAll("#range button")) {
            button.addEventListener("click", { _: Event ->
                val days = button.getAttribute("data-days")?.toIntOrNull() ?: DEFAULT_RECOVERY_DAYS
                viewModel.onAction(PanelAction.SelectRecoveryRange(days))
            })
        }
        for (t in tabs) required<HTMLButtonElement>("t-$t").addEventListener("click", { _: Event -> selectTab(t) })
        required<HTMLButtonElement>("go-run").addEventListener("click", { _: Event -> selectTab("carrera") })
        required<HTMLButtonElement>("go-nb").addEventListener("click", { _: Event -> selectTab("cuaderno") })
        notebook.bind()
        scope.launch { viewModel.uiState.collect(::render) }
    }

    /** Pestañas: solo estado de interfaz. Al cambiar, arriba del todo y una entrada corta (200 ms). */
    private fun selectTab(tab: String, force: Boolean = false) {
        Charts.clearAll()
        if (tab == currentTab && !force) {
            window.scrollTo(0.0, 0.0)
            return
        }
        currentTab = tab
        val blocked = offline && tab != "cuaderno"
        for (t in tabs) {
            val selected = t == tab
            required<HTMLButtonElement>("t-$t").setAttribute("aria-selected", selected.toString())
            val screen = required<HTMLElement>("tab-$t")
            screen.hidden = !selected || blocked
            screen.classList.remove("enter")
            if (selected && !blocked) {
                screen.getBoundingClientRect() // reinicia la animación de entrada
                screen.classList.add("enter")
            }
        }
        offlineScreen.hidden = !blocked
        if (tab == "cuaderno") notebook.shown()
        window.scrollTo(0.0, 0.0)
        Charts.refresh() // los gráficos de una pestaña oculta se dibujan al mostrarse
        updateThemeColor()
    }

    /** De una tarjeta de Hoy a su gráfico completo. */
    private fun open(key: String) {
        when (key) {
            "km" -> selectTab("carrera")
            "series" -> selectTab("fuerza")
            "kcal" -> openFigure("kcal-chart-card")
            else -> openFigure("fig-$key")
        }
    }

    private fun openFigure(id: String) {
        selectTab("cuerpo")
        val target = document.getElementById(id) as? HTMLElement ?: return
        window.requestAnimationFrame {
            val top = target.getBoundingClientRect().top + window.scrollY - (window.innerHeight - target.offsetHeight) / 2.0
            window.scrollTo(0.0, maxOf(0.0, top))
            target.classList.remove("flash")
            target.getBoundingClientRect()
            target.classList.add("flash")
        }
    }

    /** Barra de estado del iPhone: el color del fondo (el dorsal va dentro, con margen). */
    private fun updateThemeColor() {
        val meta = document.getElementById("theme-color") ?: return
        val probe = document.body ?: return
        meta.setAttribute("content", window.getComputedStyle(probe).backgroundColor)
    }

    private fun show(target: HTMLElement) {
        for (e in listOf(boot, lock, app)) e.hidden = e != target
    }

    private fun render(state: PanelUiState) {
        when (state) {
            PanelUiState.Loading -> {
                boot.textContent = "Cargando…"
                show(boot)
            }

            is PanelUiState.Failed -> {
                boot.textContent = state.message
                show(boot)
            }

            is PanelUiState.Locked -> renderLocked(state)

            is PanelUiState.Ready -> {
                val previous = shown
                shown = state
                if (previous == null || previous.revision != state.revision) renderLoaded(state) else renderChoices(previous, state)
            }

            PanelUiState.Offline -> {
                offline = true
                show(app)
                selectTab("cuaderno", force = true)
            }
        }
    }

    private fun renderLocked(state: PanelUiState.Locked) {
        document.body?.removeAttribute("data-nivel")
        document.body?.let { b ->
            document.getElementById("theme-color")?.setAttribute("content", window.getComputedStyle(b).backgroundColor)
        }
        loginButton.disabled = state.isVerifying
        registerButton.disabled = state.isVerifying
        lockMessage.className = if (state.isMessageNeutral) "lock-msg ok" else "lock-msg"
        lockMessage.textContent = state.message
        if (state.isRegistrationSuggested) registerBox.setAttribute("open", "")
        show(lock)
    }

    /** Datos nuevos del servidor: se pinta todo el panel. */
    private fun renderLoaded(state: PanelUiState.Ready) {
        password.value = ""
        renderReady(state.dashboard)
        markRange(state.recoveryDays)
        show(app)
        notebook.preload() // copia local al día para poder abrirlo sin red más tarde
        if (offline) {
            offline = false
            selectTab(currentTab, force = true)
        }
    }

    /** Mismos datos, otra semana u otro rango de días: solo se repinta lo que cambia. */
    private fun renderChoices(previous: PanelUiState.Ready, state: PanelUiState.Ready) {
        if (state.dashboard.strength != previous.dashboard.strength) renderMuscles(state.dashboard.strength)
        if (state.recoveryDays != previous.recoveryDays) {
            markRange(state.recoveryDays)
            renderRecovery(state.dashboard.body.recovery)
        }
    }

    /** Marca el botón de rango (14, 28 o 56 días) que está elegido. */
    private fun markRange(days: Int) {
        for (button in queryAll("#range button")) {
            button.setAttribute("aria-checked", (button.getAttribute("data-days") == days.toString()).toString())
        }
    }

    private fun renderReady(d: Dashboard) {
        val today = d.today
        today.readiness.nivel?.let { document.body?.setAttribute("data-nivel", it.name.lowercase()) }
            ?: document.body?.removeAttribute("data-nivel")
        renderHeader(d.header)
        renderReadiness(today.readiness)
        renderSignals(today.signalCards, ::open)
        renderWeekTiles(today.weekTiles, ::open)
        renderOpinion("hoy", "Último entreno", today.latestSession)
        renderOpinion("run", "Última carrera", d.running.latestRun)
        renderOpinion("gym", "Último entreno de fuerza", d.strength.latestSession)
        renderEnergy(d.energy)
        renderAlerts(today.alerts)
        renderRunLink(today.runLink)
        renderFresh(today.freshness)
        // Carrera
        val running = d.running
        renderEasyPace(running.easyPace)
        renderSpikes(running.spikes)
        running.performance?.let {
            renderPredictions(it.predictions)
            renderVo2(it.vo2, it.vo2Chart)
            renderIntensity(it.intensity)
            renderEfficiency(it.efficiency, it.efficiencyChart)
        }
        renderRunning(running)
        // Fuerza
        renderReview(d.strength.review)
        fillWeekSelect(d.strength)
        renderMuscles(d.strength)
        renderE1rm(d.strength.e1rm)
        // Cuerpo
        renderComposition(d.body.composition)
        renderNutrition(d.body.nutrition)
        renderRecovery(d.body.recovery)
        window.requestAnimationFrame { updateThemeColor() }
    }

    private fun fillWeekSelect(strength: StrengthTab) {
        weekSelect.clear()
        for (week in strength.weekOptions) {
            val option = el("option", null, week.label) as HTMLOptionElement
            option.value = week.value
            weekSelect.add(option)
        }
        weekSelect.value = strength.shownWeek
    }

    private fun renderMuscles(strength: StrengthTab) = renderMuscles(strength.muscles, strength.unmapped)

    private companion object {
        /** El botón de rango marcado de inicio en index.html. */
        const val DEFAULT_RECOVERY_DAYS = 28
    }
}
