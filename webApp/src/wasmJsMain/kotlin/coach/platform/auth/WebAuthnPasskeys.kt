@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.auth

import coach.core.Outcome
import coach.data.ApiErrors
import coach.data.LoadError
import coach.data.panel.Passkeys
import kotlinx.coroutines.await
import kotlin.coroutines.cancellation.CancellationException
import kotlin.js.Promise

/** Passkeys del navegador (Face ID / Touch ID) con navigator.credentials. */
internal class WebAuthnPasskeys private constructor() : Passkeys {
    override suspend fun create(optionsJson: String): Outcome<String, LoadError> = awaitCredential(passkeyCreate(optionsJson))

    override suspend fun get(optionsJson: String): Outcome<String, LoadError> = awaitCredential(passkeyGet(optionsJson))

    @Suppress("TooGenericExceptionCaught", "SwallowedException") // frontera con JS: un fallo raro es «passkey rechazada»
    private suspend fun awaitCredential(promise: Promise<JsString>): Outcome<String, LoadError> {
        val result = try {
            promise.await<JsString>().toString()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return Outcome.Err(LoadError.PasskeyRejected)
        }
        return if (result.startsWith(PASSKEY_ERROR_PREFIX)) {
            Outcome.Err(ApiErrors.ofPasskey(result.removePrefix(PASSKEY_ERROR_PREFIX)))
        } else {
            Outcome.Ok(result)
        }
    }

    companion object {
        /** Passkeys si el navegador las admite; si no, el error que verá la pantalla de bloqueo. */
        fun create(): Outcome<Passkeys, LoadError> =
            if (passkeysSupported()) Outcome.Ok(WebAuthnPasskeys()) else Outcome.Err(LoadError.NoPasskeySupport)
    }
}
