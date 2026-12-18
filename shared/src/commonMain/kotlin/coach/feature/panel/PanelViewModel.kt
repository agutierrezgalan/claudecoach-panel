package coach.feature.panel

import coach.core.Outcome
import coach.data.LoadError
import coach.data.panel.PanelRepository
import coach.data.panel.Payload
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Pantalla del panel: acceso con Face ID y datos por pestañas.
 *
 * Estado: [uiState] (acceso + selección del usuario). Gestos: [onAction]. Datos: [PanelRepository].
 * Modelos de vista: [DashboardPresenter].
 */
class PanelViewModel(
    private val repository: PanelRepository,
    private val dashboards: DashboardPresenter,
    private val scope: CoroutineScope,
) {
    private val access = MutableStateFlow(if (repository.canUsePasskeys) Access.Loading else Access.Failed(LoadError.NoPasskeySupport))
    private val selection = MutableStateFlow(Selection())
    private var loadCount = 0

    val uiState: StateFlow<PanelUiState> = combine(access, selection, ::toUiState)
        .stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), toUiState(access.value, selection.value))

    fun onAction(action: PanelAction) {
        when (action) {
            PanelAction.Start -> withRepository {
                access.value = Access.Loading
                access.value = openWithSession()
            }

            PanelAction.Reconnected -> withRepository {
                if (access.value == Access.Offline) access.value = openWithSession()
            }

            PanelAction.LogIn -> withRepository {
                access.value = Access.Locked(error = null, isVerifying = true)
                access.value = repository.loginWithPasskey().toAccess()
            }

            is PanelAction.Register -> withRepository {
                access.value = Access.Locked(error = null, isVerifying = true)
                access.value = repository.registerPasskey(action.password).toAccess()
            }

            PanelAction.LogOut -> withRepository {
                repository.logout()
                access.value = Access.Locked(error = null)
            }

            is PanelAction.SelectWeek -> selection.update { it.copy(week = action.week) }

            is PanelAction.SelectRecoveryRange -> selection.update { it.copy(recoveryDays = action.days) }
        }
    }

    /** Con sesión guardada y sin red se abre sin conexión (solo el cuaderno). */
    private suspend fun openWithSession(): Access =
        repository.openWithSession()?.toAccess(isOfflineAllowed = true) ?: Access.Locked(error = null)

    private fun withRepository(block: suspend () -> Unit) {
        if (!repository.canUsePasskeys) return
        scope.launch { block() }
    }

    private fun Outcome<Payload, LoadError>.toAccess(isOfflineAllowed: Boolean = false): Access = when (this) {
        is Outcome.Ok -> Access.Loaded(value, revision = ++loadCount)

        is Outcome.Err -> when {
            error == OFFLINE && isOfflineAllowed -> Access.Offline
            error in RETRYABLE_ON_LOCK -> Access.Locked(error)
            else -> Access.Failed(error)
        }
    }

    private fun toUiState(access: Access, selection: Selection): PanelUiState = when (access) {
        Access.Loading -> PanelUiState.Loading

        is Access.Locked -> PanelUiState.Locked(access.error, access.isVerifying)

        is Access.Loaded -> PanelUiState.Ready(
            dashboard = dashboards.present(access.payload, selection.week, selection.recoveryDays),
            recoveryDays = selection.recoveryDays,
            revision = access.revision,
        )

        Access.Offline -> PanelUiState.Offline

        is Access.Failed -> PanelUiState.Failed(access.error)
    }

    /** Lo que se sabe de la sesión y los datos. */
    private sealed interface Access {
        data object Loading : Access

        data class Locked(val error: LoadError?, val isVerifying: Boolean = false) : Access

        data class Loaded(val payload: Payload, val revision: Int) : Access

        data object Offline : Access

        data class Failed(val error: LoadError) : Access
    }

    /** Lo que eligió el usuario; se mantiene entre cargas. */
    private data class Selection(val week: String? = null, val recoveryDays: Int = DEFAULT_RECOVERY_DAYS)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val DEFAULT_RECOVERY_DAYS = 28
        val OFFLINE = LoadError.Network(null)

        /** Errores que se resuelven desde la pantalla de acceso (reintentar Face ID o activar el dispositivo). */
        val RETRYABLE_ON_LOCK: Set<LoadError> = setOf(
            LoadError.Unauthorized,
            LoadError.NoPasskey,
            LoadError.PasskeyCancelled,
            LoadError.PasskeyRejected,
            LoadError.WrongPassword,
            LoadError.TooManyAttempts,
            OFFLINE,
        )
    }
}
