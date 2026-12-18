package coach.feature.panel

import coach.core.Outcome
import coach.core.ui.FakeDateLabels
import coach.data.FakeSessionStore
import coach.data.LoadError
import coach.data.SessionToken
import coach.data.panel.FakePanelApi
import coach.data.panel.FakePasskeys
import coach.data.panel.PanelRepository
import coach.fixtures.ContractFixtures
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class) // runCurrent, UnconfinedTestDispatcher
class PanelViewModelTest {
    private val api = FakePanelApi()
    private var passkeys = FakePasskeys()
    private val sessions = FakeSessionStore()
    private var wiped = 0

    /**
     * La pantalla suscrita al ViewModel (como la UI). El ViewModel trabaja en `backgroundScope`, que
     * `advanceUntilIdle` no espera: `runCurrent` procesa cada gesto entero antes de mirar el estado.
     */
    private class Screen(private val viewModel: PanelViewModel, private val test: TestScope) {
        val state: PanelUiState get() = viewModel.uiState.value

        fun act(action: PanelAction) {
            viewModel.onAction(action)
            test.runCurrent()
        }
    }

    private fun TestScope.screen(): Screen {
        val repository = PanelRepository(api, passkeys, sessions) { wiped++ }
        val viewModel = PanelViewModel(repository, DashboardPresenter(FakeDateLabels), backgroundScope)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        runCurrent()
        return Screen(viewModel, this)
    }

    private fun TestScope.started(): Screen = screen().also { it.act(PanelAction.Start) }

    private fun TestScope.ready(): Pair<Screen, PanelUiState.Ready> {
        sessions.stored = SessionToken("tok-ok")
        val screen = started()
        return screen to assertIs<PanelUiState.Ready>(screen.state)
    }

    @Test
    fun startsLoading() = runTest {
        assertEquals(PanelUiState.Loading, screen().state)
    }

    @Test
    fun withoutSessionAsksToLogIn() = runTest {
        assertEquals(PanelUiState.Locked(error = null), started().state)
        assertEquals(emptyList(), api.calls) // ni siquiera pide datos sin sesión
    }

    @Test
    fun validSessionOpensDirectly() = runTest {
        val (_, ready) = ready()
        assertTrue(ready.dashboard.header.subtitle.contains("2026-11-26"))
        assertEquals(0, passkeys.gets) // sin Face ID mientras dure la sesión
    }

    @Test
    fun expiredSessionIsForgottenAndAsksToLogIn() = runTest {
        sessions.stored = SessionToken("caducado")
        assertEquals(PanelUiState.Locked(error = null), started().state)
        assertEquals(null, sessions.stored)
    }

    @Test
    fun faceIdLoginOpensAndKeepsTheSession() = runTest {
        val screen = started()
        screen.act(PanelAction.LogIn)
        assertIs<PanelUiState.Ready>(screen.state)
        assertEquals(SessionToken("tok-ok"), sessions.stored)
        assertEquals(listOf("loginOptions", "login", "panel"), api.calls)
    }

    @Test
    fun whileVerifyingTheLockScreenSaysSo() {
        val verifying = PanelUiState.Locked(error = null, isVerifying = true)
        assertEquals("Verificando…", verifying.message)
        assertTrue(verifying.isMessageNeutral)
    }

    @Test
    fun cancelledFaceIdStaysLockedWithAMessage() = runTest {
        passkeys.cancel = true
        val screen = started()
        screen.act(PanelAction.LogIn)
        val locked = assertIs<PanelUiState.Locked>(screen.state)
        assertEquals(LoadError.PasskeyCancelled, locked.error)
        assertTrue(locked.message.isNotEmpty())
        assertEquals(false, locked.isMessageNeutral)
        assertEquals(false, locked.isRegistrationSuggested)
        assertEquals(null, sessions.stored)
    }

    @Test
    fun withoutAPasskeyYetAsksToRegister() = runTest {
        api.hasPasskey = false
        val screen = started()
        screen.act(PanelAction.LogIn)
        val locked = assertIs<PanelUiState.Locked>(screen.state)
        assertEquals(LoadError.NoPasskey, locked.error)
        assertTrue(locked.isRegistrationSuggested)
    }

    @Test
    fun registeringWithThePasswordCreatesThePasskeyAndLogsIn() = runTest {
        api.hasPasskey = false
        val screen = started()
        screen.act(PanelAction.Register("buena"))
        assertIs<PanelUiState.Ready>(screen.state)
        assertEquals(1, passkeys.creates)
        assertEquals(listOf("registrationOptions", "register", "loginOptions", "login", "panel"), api.calls)
    }

    @Test
    fun wrongPasswordOrTooManyAttemptsStayLocked() = runTest {
        val screen = started()
        screen.act(PanelAction.Register("mala"))
        assertEquals(PanelUiState.Locked(error = LoadError.WrongPassword), screen.state)
        assertEquals(0, passkeys.creates)
        api.tooManyAttempts = true
        screen.act(PanelAction.Register("buena"))
        assertEquals(PanelUiState.Locked(error = LoadError.TooManyAttempts), screen.state)
    }

    @Test
    fun networkErrorsAreTypedFailures() = runTest {
        sessions.stored = SessionToken("tok-ok")
        api.panelResult = Outcome.Err(LoadError.Network(503))
        assertEquals(PanelUiState.Failed(LoadError.Network(503)), started().state)
    }

    @Test
    fun unsupportedVersionIsAFailure() = runTest {
        sessions.stored = SessionToken("tok-ok")
        api.panelResult = Outcome.Ok(ContractFixtures.PLAIN.replaceFirst("\"schema_version\": 3", "\"schema_version\": 4"))
        assertEquals(PanelUiState.Failed(LoadError.UnsupportedVersion(4, 3..3)), started().state)
    }

    @Test
    fun logoutClosesTheSessionOnTheServerAndHereAndWipesTheNotebook() = runTest {
        val (screen, _) = ready()
        screen.act(PanelAction.LogOut)
        assertEquals(PanelUiState.Locked(error = null), screen.state)
        assertEquals(null, sessions.stored)
        assertEquals("logout", api.calls.last())
        assertEquals(1, wiped)
    }

    @Test
    fun withoutNetworkButWithASessionOpensOfflineAndLoadsWhenTheNetworkComesBack() = runTest {
        sessions.stored = SessionToken("tok-ok")
        api.panelResult = Outcome.Err(LoadError.Network(null))
        val screen = started()
        assertEquals(PanelUiState.Offline, screen.state)
        assertEquals(SessionToken("tok-ok"), sessions.stored) // no se olvida la sesión por no tener red
        api.panelResult = Outcome.Ok(ContractFixtures.PLAIN)
        screen.act(PanelAction.Reconnected)
        assertIs<PanelUiState.Ready>(screen.state)
    }

    @Test
    fun reconnectingWhileStillOfflineStaysOffline() = runTest {
        sessions.stored = SessionToken("tok-ok")
        api.panelResult = Outcome.Err(LoadError.Network(null))
        val screen = started()
        screen.act(PanelAction.Reconnected)
        assertEquals(PanelUiState.Offline, screen.state)
    }

    @Test
    fun reconnectingWhenNotOfflineDoesNothing() = runTest {
        val (screen, ready) = ready()
        val calls = api.calls.size
        screen.act(PanelAction.Reconnected)
        assertEquals(ready, screen.state)
        assertEquals(calls, api.calls.size)
    }

    @Test
    fun faceIdWithoutNetworkStaysLockedAndSaysWhy() = runTest {
        api.offline = true
        val screen = started()
        screen.act(PanelAction.LogIn)
        assertEquals(PanelUiState.Locked(error = LoadError.Network(null)), screen.state)
    }

    @Test
    fun choosingAWeekOnlyChangesTheStrengthTab() = runTest {
        val (screen, before) = ready()
        val week = assertIs<String>(before.dashboard.strength.weekOptions.last().value)
        screen.act(PanelAction.SelectWeek(week))
        val after = assertIs<PanelUiState.Ready>(screen.state)
        assertEquals(week, after.dashboard.strength.shownWeek)
        assertEquals(before.revision, after.revision)
        assertEquals(before.dashboard.copy(strength = after.dashboard.strength), after.dashboard)
    }

    @Test
    fun theRecoveryRangeIsKeptAcrossReloads() = runTest {
        val (screen, before) = ready()
        assertEquals(28, before.recoveryDays)
        screen.act(PanelAction.SelectRecoveryRange(14))
        screen.act(PanelAction.LogOut)
        screen.act(PanelAction.LogIn)
        val after = assertIs<PanelUiState.Ready>(screen.state)
        assertEquals(14, after.recoveryDays)
        assertTrue(after.dashboard.body.recovery.hrv.size <= 14)
        assertTrue(after.revision > before.revision)
    }

    @Test
    fun withoutPasskeysOnTheDeviceItFailsAtOnceAndNeverCallsTheServer() = runTest {
        passkeys = FakePasskeys(isSupported = false)
        val screen = started()
        screen.act(PanelAction.LogIn)
        assertEquals(PanelUiState.Failed(LoadError.NoPasskeySupport), screen.state)
        assertEquals(emptyList(), api.calls)
    }
}
