package coach.feature.panel

/** Lo que el usuario (o el dispositivo) pide a la pantalla del panel. */
sealed interface PanelAction {
    /** Abrir la app: con la sesión guardada si la hay. */
    data object Start : PanelAction

    /** Vuelve la red estando sin conexión. */
    data object Reconnected : PanelAction

    /** Entrar con Face ID. */
    data object LogIn : PanelAction

    /** Activar Face ID en este dispositivo (la primera vez), con la contraseña del panel. */
    data class Register(val password: String) : PanelAction

    data object LogOut : PanelAction

    /** Semana del selector de Fuerza («2026-W47»). */
    data class SelectWeek(val week: String) : PanelAction

    /** Días de los gráficos de recuperación (14, 28 o 56). */
    data class SelectRecoveryRange(val days: Int) : PanelAction
}
