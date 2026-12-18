package coach

import coach.data.notebook.CuadernoRepository
import coach.data.panel.PanelRepository
import coach.feature.notebook.CuadernoController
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
import coach.ui.notebook.CuadernoView
import coach.ui.panel.PanelScreen
import kotlinx.coroutines.MainScope

/** Raíz de composición: aquí, y solo aquí, se eligen las implementaciones concretas. */
fun main() {
    val scope = MainScope()
    val sessions = IndexedDbSessionStore()
    val notebook = CuadernoController(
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
    PanelScreen(panel, CuadernoView(notebook, scope), scope).bind()
    // Vuelve la red: el panel se carga y lo editado sin conexión se envía solo
    Connectivity.onChange { isOnline ->
        if (isOnline) {
            panel.onAction(PanelAction.Reconnected)
            notebook.sync()
        }
    }
    registerServiceWorker()
    panel.onAction(PanelAction.Start)
}
