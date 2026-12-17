package coach

import coach.core.Outcome
import coach.data.notebook.CuadernoRepository
import coach.data.panel.PanelRepository
import coach.feature.notebook.CuadernoController
import coach.feature.panel.PanelController
import coach.platform.BrowserClock
import coach.platform.Connectivity
import coach.platform.HttpCuadernoApi
import coach.platform.HttpPanelApi
import coach.platform.IndexedDbCuadernoStore
import coach.platform.IndexedDbSessionStore
import coach.platform.WebAuthnPasskeys
import coach.platform.randomId
import coach.platform.registerServiceWorker
import coach.ui.CuadernoView
import coach.ui.PanelView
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
    val controller = when (val passkeys = WebAuthnPasskeys.create()) {
        is Outcome.Err -> PanelController.unavailable(passkeys.error)
        is Outcome.Ok -> PanelController(PanelRepository(HttpPanelApi(), passkeys.value, sessions) { notebook.clear() }, scope)
    }
    PanelView(controller, CuadernoView(notebook, scope), scope).bind()
    // Vuelve la red: el panel se carga y lo editado sin conexión se envía solo
    Connectivity.onChange { online ->
        if (online) {
            controller.refresh()
            notebook.sync()
        }
    }
    registerServiceWorker()
    controller.start()
}
