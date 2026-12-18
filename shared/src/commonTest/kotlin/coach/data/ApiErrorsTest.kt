package coach.data

import kotlin.test.Test
import kotlin.test.assertEquals

class ApiErrorsTest {
    @Test
    fun statusCodesBecomeTypedErrors() {
        assertEquals(LoadError.Network(null), ApiErrors.of(null, ApiCall.AUTHENTICATED))
        assertEquals(LoadError.Unauthorized, ApiErrors.of(401, ApiCall.AUTHENTICATED))
        assertEquals(LoadError.Unauthorized, ApiErrors.of(401, ApiCall.LOGIN))
        assertEquals(LoadError.WrongPassword, ApiErrors.of(401, ApiCall.REGISTER))
        assertEquals(LoadError.NoPasskey, ApiErrors.of(404, ApiCall.LOGIN_OPTIONS))
        assertEquals(LoadError.TooManyAttempts, ApiErrors.of(429, ApiCall.REGISTER))
        assertEquals(LoadError.PasskeyRejected, ApiErrors.of(400, ApiCall.REGISTER_VERIFY))
        assertEquals(LoadError.Network(503), ApiErrors.of(503, ApiCall.AUTHENTICATED))
        // cuaderno: lo que el backend no acepta no se reintenta; un 5xx sí
        assertEquals(LoadError.Rejected, ApiErrors.of(400, ApiCall.CUADERNO_WRITE))
        assertEquals(LoadError.Rejected, ApiErrors.of(413, ApiCall.CUADERNO_WRITE))
        assertEquals(LoadError.Network(503), ApiErrors.of(503, ApiCall.CUADERNO_WRITE))
        assertEquals(LoadError.Network(400), ApiErrors.of(400, ApiCall.AUTHENTICATED))
    }

    @Test
    fun browserPasskeyErrorsBecomeTypedErrors() {
        assertEquals(LoadError.PasskeyCancelled, ApiErrors.ofPasskey("NotAllowedError"))
        assertEquals(LoadError.PasskeyCancelled, ApiErrors.ofPasskey("AbortError"))
        assertEquals(LoadError.NoPasskeySupport, ApiErrors.ofPasskey("NotSupportedError"))
        assertEquals(LoadError.PasskeyRejected, ApiErrors.ofPasskey("InvalidStateError"))
    }
}
