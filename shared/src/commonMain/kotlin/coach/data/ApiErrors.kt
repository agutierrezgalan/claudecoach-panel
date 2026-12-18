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

private const val BAD_REQUEST = 400
private const val UNAUTHORIZED = 401
private const val NOT_FOUND = 404
private const val PAYLOAD_TOO_LARGE = 413
private const val TOO_MANY_REQUESTS = 429

/** Códigos HTTP y errores del navegador -> errores tipados. */
object ApiErrors {
    /** [status] null = no hubo respuesta (sin red o petición cortada). */
    fun of(status: Int?, call: ApiCall): LoadError = when {
        status == null -> LoadError.Network(null)
        status == TOO_MANY_REQUESTS -> LoadError.TooManyAttempts
        status == UNAUTHORIZED && call == ApiCall.REGISTER -> LoadError.WrongPassword
        status == UNAUTHORIZED -> LoadError.Unauthorized
        status == NOT_FOUND && call == ApiCall.LOGIN_OPTIONS -> LoadError.NoPasskey
        status == BAD_REQUEST && call == ApiCall.REGISTER_VERIFY -> LoadError.PasskeyRejected
        (status == BAD_REQUEST || status == PAYLOAD_TOO_LARGE) && call == ApiCall.CUADERNO_WRITE -> LoadError.Rejected
        else -> LoadError.Network(status)
    }

    /** Error de la passkey por su nombre (el de la especificación WebAuthn, que usan todas las plataformas). */
    fun ofPasskey(name: String): LoadError = when (name) {
        "NotAllowedError", "AbortError" -> LoadError.PasskeyCancelled
        "NotSupportedError", "SecurityError" -> LoadError.NoPasskeySupport
        else -> LoadError.PasskeyRejected
    }
}
