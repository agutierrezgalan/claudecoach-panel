package coach.data

/** Llamadas a la API, para interpretar cada código HTTP en su contexto. */
enum class ApiCall {
    REGISTER,
    REGISTER_VERIFY,
    LOGIN_OPTIONS,
    LOGIN,

    /** Lectura o cierre con sesión (panel, cuaderno, logout): sus códigos no tienen significado propio. */
    AUTHENTICATED,
    CUADERNO_WRITE,
}

/** Códigos HTTP y errores del navegador -> errores tipados. */
object ApiErrors {
    fun of(status: Int?, call: ApiCall): LoadError = when {
        status == null -> LoadError.Network(null)
        status == 429 -> LoadError.TooManyAttempts
        status == 401 && call == ApiCall.REGISTER -> LoadError.WrongPassword
        status == 401 -> LoadError.Unauthorized
        status == 404 && call == ApiCall.LOGIN_OPTIONS -> LoadError.NoPasskey
        status == 400 && call == ApiCall.REGISTER_VERIFY -> LoadError.PasskeyRejected
        (status == 400 || status == 413) && call == ApiCall.CUADERNO_WRITE -> LoadError.Rejected
        else -> LoadError.Network(status)
    }

    /** Error de la passkey por su nombre (el de la especificación WebAuthn, que usan todas las plataformas). */
    fun ofPasskey(name: String): LoadError = when (name) {
        "NotAllowedError", "AbortError" -> LoadError.PasskeyCancelled
        "NotSupportedError", "SecurityError" -> LoadError.NoPasskeySupport
        else -> LoadError.PasskeyRejected
    }
}
