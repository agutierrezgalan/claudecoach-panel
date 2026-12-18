package coach.ui.panel

import coach.feature.panel.PanelAction
import coach.feature.panel.PanelUiState
import coach.feature.panel.PanelViewModel
import coach.ui.chart.Charts
import coach.ui.dom.required
import coach.ui.notebook.NotebookScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

private const val LOADING = "Cargando…"

/**
 * La pantalla del panel: pinta cada estado del ViewModel y le pasa los gestos del usuario.
 * Solo enseña una de tres a la vez: arranque (cargando o error), acceso o panel.
 */
internal class PanelScreen(private val viewModel: PanelViewModel, private val notebook: NotebookScreen, private val scope: CoroutineScope) {
    private val boot = required<HTMLElement>("boot")
    private val app = required<HTMLElement>("app")
    private val charts = Charts()
    private val lock = LockScreen(viewModel::onAction)
    private val tabs = TabNavigator(charts, notebook)
    private val dashboard = DashboardView(charts, tabs, viewModel::onAction)

    /** Último panel pintado: con datos nuevos se repinta todo; si no, solo lo que eligió el usuario. */
    private var shown: PanelUiState.Ready? = null

    fun bind() {
        lock.bind()
        required<HTMLButtonElement>("logout").addEventListener("click", { _: Event -> viewModel.onAction(PanelAction.LogOut) })
        charts.bind()
        dashboard.bind()
        tabs.bind()
        notebook.bind()
        scope.launch { viewModel.uiState.collect(::render) }
    }

    private fun render(state: PanelUiState) {
        when (state) {
            PanelUiState.Loading -> showMessage(LOADING)

            is PanelUiState.Failed -> showMessage(state.message)

            is PanelUiState.Locked -> {
                lock.render(state)
                show(lock.root)
            }

            is PanelUiState.Ready -> renderReady(state)

            PanelUiState.Offline -> {
                show(app)
                tabs.enterOffline()
            }
        }
    }

    private fun renderReady(state: PanelUiState.Ready) {
        val previous = shown
        shown = state
        if (previous != null && previous.revision == state.revision) {
            dashboard.renderChoice(previous, state)
            return
        }
        lock.clearPassword()
        dashboard.render(state.dashboard, state.recoveryDays)
        show(app)
        notebook.preload() // copia local al día para poder abrirlo sin red más tarde
        tabs.leaveOffline()
    }

    private fun showMessage(text: String) {
        boot.textContent = text
        show(boot)
    }

    private fun show(screen: HTMLElement) {
        for (each in listOf(boot, lock.root, app)) each.hidden = each != screen
    }
}
