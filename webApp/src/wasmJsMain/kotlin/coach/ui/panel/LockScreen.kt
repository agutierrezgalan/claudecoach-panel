package coach.ui.panel

import coach.feature.panel.PanelAction
import coach.feature.panel.PanelUiState
import coach.ui.dom.required
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLFormElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.events.Event

/** Pantalla de acceso: Face ID y, si hace falta, registrar la passkey con la contraseña. */
internal class LockScreen(private val onAction: (PanelAction) -> Unit) {
    val root = required<HTMLElement>("lock")
    private val loginButton = required<HTMLButtonElement>("passkey-login")
    private val registerBox = required<HTMLElement>("register-box")
    private val registerForm = required<HTMLFormElement>("register-form")
    private val password = required<HTMLInputElement>("pw")
    private val registerButton = required<HTMLButtonElement>("register")
    private val message = required<HTMLElement>("lock-msg")

    fun bind() {
        loginButton.addEventListener("click", { _: Event -> onAction(PanelAction.LogIn) })
        registerForm.addEventListener("submit", { event: Event ->
            event.preventDefault()
            onAction(PanelAction.Register(password.value))
        })
    }

    fun render(state: PanelUiState.Locked) {
        showReadinessLevel(null)
        updateThemeColor()
        loginButton.disabled = state.isVerifying
        registerButton.disabled = state.isVerifying
        message.className = if (state.isMessageNeutral) "lock-msg ok" else "lock-msg"
        message.textContent = state.message
        if (state.isRegistrationSuggested) registerBox.setAttribute("open", "")
    }

    /** Tras entrar, la contraseña no se queda escrita en el formulario. */
    fun clearPassword() {
        password.value = ""
    }
}
