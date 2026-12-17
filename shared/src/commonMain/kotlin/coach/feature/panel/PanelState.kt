package coach.feature.panel

import coach.data.LoadError
import coach.data.panel.Payload
/** Estado completo de la pantalla: la UI solo lo pinta. */
sealed interface PanelState {
    data object Loading : PanelState

    /** Pide entrar con Face ID; `error` explica el intento anterior; `busy` mientras se verifica. */
    data class Locked(val error: LoadError?, val busy: Boolean = false) : PanelState

    data class Ready(val payload: Payload) : PanelState

    /** Sin conexión pero con sesión de antes: solo el cuaderno (su copia local); el resto espera a la red. */
    data object Offline : PanelState

    data class Failed(val error: LoadError) : PanelState
}
