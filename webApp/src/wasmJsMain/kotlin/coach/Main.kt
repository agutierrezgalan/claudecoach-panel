package coach

import coach.data.notebook.CuadernoRepository
import coach.data.panel.PanelRepository
import coach.feature.notebook.NotebookAction
import coach.feature.notebook.NotebookViewModel
import coach.feature.panel.DashboardPresenter
import coach.feature.panel.PanelAction
import coach.feature.panel.PanelViewModel
import coach.platform.auth.WebAuthnPasskeys
import coach.platform.device.BrowserClock
import coach.platform.device.Connectivity
import coach.platform.device.IntlDateLabels
import coach.platform.device.randomId
import coach.platform.device.registerServiceWorker
import coach.platform.network.HttpCuadernoApi
import coach.platform.network.HttpPanelApi
import coach.platform.storage.IndexedDbCuadernoStore
import coach.platform.storage.IndexedDbSessionStore
import coach.ui.notebook.NotebookScreen
import coach.ui.panel.PanelScreen
import kotlinx.coroutines.MainScope

/** Raíz de composición: aquí, y solo aquí, se eligen las implementaciones concretas. */
fun main() {
    val scope = MainScope()
    val sessions = IndexedDbSessionStore()
    val notebook = NotebookViewModel(
        CuadernoRepository(HttpCuadernoApi(), IndexedDbCuadernoStore(), sessions, BrowserClock),
        scope,
        BrowserClock,
        ::randomId,
    )
    val panel = PanelViewModel(
        PanelRepository(HttpPanelApi(), WebAuthnPasskeys(), sessions) { notebook.clear() },
        DashboardPresenter(IntlDateLabels),
        scope,
    )
    PanelScreen(panel, NotebookScreen(notebook, scope), scope).bind()
    // Vuelve la red: el panel se carga y lo editado sin conexión se envía solo
    Connectivity.onChange { isOnline ->
        if (isOnline) {
            panel.onAction(PanelAction.Reconnected)
            notebook.onAction(NotebookAction.Reconnected)
        }
    }
    registerServiceWorker()
    panel.onAction(PanelAction.Start)
}
