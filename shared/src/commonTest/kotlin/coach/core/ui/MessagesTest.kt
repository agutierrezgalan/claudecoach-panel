package coach.core.ui

import coach.core.format.es
import coach.core.format.weekLabel
import coach.data.LoadError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MessagesTest {
    @Test
    fun everyErrorHasAHumanMessage() {
        val errors = listOf(
            LoadError.Network(503), LoadError.Network(null), LoadError.WrongPassword,
            LoadError.UnsupportedVersion(4, 3..3), LoadError.UnsupportedVersion(1, 3..3), LoadError.Corrupt("x"),
            LoadError.Unauthorized, LoadError.NoPasskey, LoadError.PasskeyCancelled, LoadError.PasskeyRejected,
            LoadError.TooManyAttempts, LoadError.NoPasskeySupport, LoadError.Rejected,
        )
        errors.forEach { assertTrue(Messages.of(it).isNotBlank(), "$it") }
    }

    @Test
    fun versionMessagesSayWhatToDo() {
        assertTrue(Messages.of(LoadError.UnsupportedVersion(4, 3..3)).contains("Recarga"))
        assertTrue(Messages.of(LoadError.UnsupportedVersion(1, 3..3)).contains("próxima sincronización"))
    }

    @Test
    fun networkMessageShowsStatus() {
        assertEquals("No se pudieron cargar los datos (HTTP 503). Reintenta en un momento.", Messages.of(LoadError.Network(503)))
    }

    @Test
    fun offlineLockScreenExplainsFaceIdNeedsNetwork() {
        assertTrue(Messages.onLock(LoadError.Network(null)).startsWith("Sin conexión: Face ID necesita internet"))
        assertEquals(Messages.of(LoadError.PasskeyCancelled), Messages.onLock(LoadError.PasskeyCancelled))
    }

    @Test
    fun numberFormatIsSpanishAndStable() {
        assertEquals("1,38", 1.38.es(2))
        assertEquals("6", 6.0.es())
        assertEquals("-2,5", (-2.5).es())
        assertEquals("0", (-0.04).es())
        assertEquals("—", (null as Double?).es())
        assertEquals("119,5 kg", 119.5.es(1, " kg"))
        assertEquals("S47", weekLabel("2026-W47"))
    }
}
