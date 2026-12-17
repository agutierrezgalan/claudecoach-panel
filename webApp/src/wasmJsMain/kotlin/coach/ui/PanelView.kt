package coach.ui

import coach.core.format.weekLabel
import coach.core.ui.Messages
import coach.data.LoadError
import coach.data.panel.Payload
import coach.feature.panel.PanelController
import coach.feature.panel.PanelState
import coach.feature.panel.Presenters
import coach.feature.panel.energy.energy
import coach.feature.panel.opinion.latestOpinion
import coach.feature.panel.running.easyPace
import coach.feature.panel.running.efficiency
import coach.feature.panel.running.intensity
import coach.feature.panel.running.predictions
import coach.feature.panel.running.spikes
import coach.feature.panel.running.vo2
import coach.feature.panel.strength.latestReview
import coach.feature.panel.today.signalCards
import coach.feature.panel.today.weekTiles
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

private val REGISTER_ERRORS = setOf(LoadError.NoPasskey, LoadError.WrongPassword, LoadError.TooManyAttempts)

/** Enlaza el estado del controlador con el DOM y los gestos del usuario con sus acciones. */
class PanelView(private val controller: PanelController, private val notebook: CuadernoView, private val scope: CoroutineScope) {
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

    /** Estado solo de interfaz: semana elegida en el selector (no global, no persistente). */
    private var selectedWeek: String? = null
    private var payload: Payload? = null
    private var currentTab = "hoy"

    /** Sin conexión (con sesión de antes): solo el cuaderno; el resto enseña «Sin red». */
    private var offline = false

    /** Días de las gráficas de recuperación (14, 28 o 56). */
    private var recoveryDays = 28

    fun bind() {
        loginButton.addEventListener("click", { _: Event -> controller.login() })
        registerForm.addEventListener("submit", { ev: Event ->
            ev.preventDefault()
            controller.register(password.value)
        })
        required<HTMLButtonElement>("logout").addEventListener("click", { _: Event -> controller.logout() })
        weekSelect.addEventListener("change", { _: Event ->
            selectedWeek = weekSelect.value
            payload?.let(::renderWeek)
        })
        Charts.bind()
        for (b in queryAll("#range button")) {
            val btn = b as HTMLButtonElement
            btn.addEventListener("click", { _: Event ->
                recoveryDays = btn.getAttribute("data-days")?.toIntOrNull() ?: 28
                for (o in queryAll("#range button")) o.setAttribute("aria-checked", (o == btn).toString())
                payload?.let { renderRecovery(it.diario, recoveryDays, it.metricas.umbrales.suenoObjetivo) }
            })
        }
        for (t in tabs) required<HTMLButtonElement>("t-$t").addEventListener("click", { _: Event -> selectTab(t) })
        required<HTMLButtonElement>("go-run").addEventListener("click", { _: Event -> selectTab("carrera") })
        required<HTMLButtonElement>("go-nb").addEventListener("click", { _: Event -> selectTab("cuaderno") })
        notebook.bind()
        scope.launch { controller.state.collect(::render) }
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

    private fun render(state: PanelState) {
        when (state) {
            PanelState.Loading -> {
                boot.textContent = "Cargando…"
                show(boot)
            }

            is PanelState.Failed -> {
                boot.textContent = Messages.of(state.error)
                show(boot)
            }

            is PanelState.Locked -> {
                document.body?.removeAttribute("data-nivel")
                document.body?.let { b ->
                    document.getElementById("theme-color")?.setAttribute("content", window.getComputedStyle(b).backgroundColor)
                }
                loginButton.disabled = state.busy
                registerButton.disabled = state.busy
                lockMessage.className = if (state.busy || state.error == null) "lock-msg ok" else "lock-msg"
                val error = state.error
                lockMessage.textContent = when {
                    state.busy -> "Verificando…"
                    error != null -> Messages.onLock(error)
                    else -> ""
                }
                // Sin passkey todavía o contraseña mal: se abre el registro con la contraseña
                if (state.error in REGISTER_ERRORS) registerBox.setAttribute("open", "")
                show(lock)
            }

            is PanelState.Ready -> {
                password.value = ""
                payload = state.payload
                renderReady(state.payload)
                show(app)
                notebook.preload() // copia local al día para poder abrirlo sin red más tarde
                if (offline) {
                    offline = false
                    selectTab(currentTab, force = true)
                }
            }

            PanelState.Offline -> {
                offline = true
                show(app)
                selectTab("cuaderno", force = true)
            }
        }
    }

    private fun renderReady(p: Payload) {
        val m = p.metricas
        val readiness = Presenters.readiness(m.preparacion)
        readiness.nivel?.let { document.body?.setAttribute("data-nivel", it.name.lowercase()) }
            ?: document.body?.removeAttribute("data-nivel")
        renderHeader(m.fecha, m.semanaActual, p.estado)
        renderReadiness(readiness)
        renderSignals(Presenters.signalCards(m, p.diario), ::open)
        renderWeekTiles(Presenters.weekTiles(m, p.diario), ::open)
        renderOpinion("hoy", "Último entreno", Presenters.latestOpinion(p.opiniones))
        renderOpinion("run", "Última carrera", Presenters.latestOpinion(p.opiniones, "carrera"))
        renderOpinion("gym", "Último entreno de fuerza", Presenters.latestOpinion(p.opiniones, "fuerza"))
        renderEnergy(m.energia?.let { Presenters.energy(it) })
        renderAlerts(Presenters.alerts(m))
        val r = m.rendimiento
        val pace = r?.let { Presenters.easyPace(it.ritmoRodaje) }
        val spikes = Presenters.spikes(m.carrera.picos)
        renderRunLink(pace, spikes)
        renderFresh(m.frescura)
        // Carrera
        renderEasyPace(pace)
        renderSpikes(spikes)
        if (r != null) {
            renderPredictions(Presenters.predictions(r.predicciones))
            renderVo2(Presenters.vo2(r.vo2max), r)
            renderIntensity(Presenters.intensity(r.intensidad))
            renderEfficiency(Presenters.efficiency(r.eficiencia), r)
        }
        renderRunning(m)
        // Fuerza
        renderReview(Presenters.latestReview(p.revisiones))
        fillWeekSelect(p)
        renderWeek(p)
        renderE1rm(m)
        // Cuerpo
        renderComposition(Presenters.composition(m.composicion, m.objetivo.fase))
        renderNutrition(m.nutricion?.let(Presenters::nutrition))
        renderRecovery(p.diario, recoveryDays, m.umbrales.suenoObjetivo)
        window.requestAnimationFrame { updateThemeColor() }
    }

    private fun fillWeekSelect(p: Payload) {
        weekSelect.clear()
        for (w in p.metricas.fuerza.semanas.reversed()) {
            val o = el("option", null, weekLabel(w.semana) + if (w.semana == p.metricas.semanaActual) " (en curso)" else "")
                as HTMLOptionElement
            o.value = w.semana
            weekSelect.add(o)
        }
        weekSelect.value = selectedWeek ?: p.metricas.fuerza.semanaCompleta
    }

    private fun renderWeek(p: Payload) {
        val m = p.metricas
        renderMuscles(Presenters.muscles(m, weekSelect.value), m.fuerza.sinMapear.keys)
    }
}
