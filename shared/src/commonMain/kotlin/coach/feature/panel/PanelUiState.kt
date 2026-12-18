package coach.feature.panel

import coach.core.ui.Messages
import coach.data.LoadError

/** Lo que enseña la pantalla del panel. Los estados son excluyentes: la UI solo pinta el que toca. */
sealed interface PanelUiState {
    data object Loading : PanelUiState

    /** Pide entrar con Face ID; [error] explica el intento anterior. */
    data class Locked(val error: LoadError?, val isVerifying: Boolean = false) : PanelUiState {
        val message: String
            get() = when {
                isVerifying -> "Verificando…"
                error != null -> Messages.onLock(error)
                else -> ""
            }

        /** El mensaje es informativo (verificando o nada que decir), no un error. */
        val isMessageNeutral: Boolean get() = isVerifying || error == null

        /** Sin passkey todavía o contraseña mal: se abre el registro con la contraseña. */
        val isRegistrationSuggested: Boolean get() = error in REGISTRATION_ERRORS
    }

    /**
     * Panel con datos. [revision] cambia con cada carga del servidor; si no cambia, lo nuevo es solo lo que eligió
     * el usuario (semana, rango de días).
     */
    data class Ready(val dashboard: Dashboard, val recoveryDays: Int, val revision: Int) : PanelUiState

    /** Sin conexión pero con sesión de antes: solo el cuaderno (su copia local); el resto espera a la red. */
    data object Offline : PanelUiState

    data class Failed(val error: LoadError) : PanelUiState {
        val message: String get() = Messages.of(error)
    }

    private companion object {
        val REGISTRATION_ERRORS = setOf(LoadError.NoPasskey, LoadError.WrongPassword, LoadError.TooManyAttempts)
    }
}
