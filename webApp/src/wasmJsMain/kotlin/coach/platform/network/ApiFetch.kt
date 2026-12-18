@file:OptIn(ExperimentalWasmJsInterop::class)

package coach.platform.network

import coach.core.Outcome
import coach.data.ApiCall
import coach.data.ApiErrors
import coach.data.LoadError
import coach.data.SessionToken
import kotlinx.coroutines.await
import kotlin.coroutines.cancellation.CancellationException
import kotlin.js.Promise

private const val NO_RESPONSE = 0
private const val FIRST_SUCCESS = 200
private const val LAST_SUCCESS = 299

/** Una llamada a la API: 2xx -> cuerpo; sin respuesta -> Network(null); el resto, error tipado según [call]. */
@Suppress("TooGenericExceptionCaught", "SwallowedException") // frontera con JS: cualquier fallo es «sin conexión»
internal suspend fun apiCall(url: String, call: ApiCall, method: String, body: String?, token: SessionToken?): Outcome<String, LoadError> {
    val response = try {
        apiFetch(url, method, body, token?.value).await<ApiResponse>()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        return Outcome.Err(LoadError.Network(null))
    }
    return when (response.status) {
        NO_RESPONSE -> Outcome.Err(LoadError.Network(null))
        in FIRST_SUCCESS..LAST_SUCCESS -> Outcome.Ok(response.text)
        else -> Outcome.Err(ApiErrors.of(response.status, call))
    }
}

/** Respuesta reducida a lo que usa la app: código HTTP (0 = sin conexión) y cuerpo. */
private external interface ApiResponse : JsAny {
    val status: Int
    val text: String
}

/** fetch sin caché, sin cookies y sin referer; el token va en la cabecera Authorization. */
@Suppress("UnusedParameter") // los parámetros se usan dentro de js("...")
private fun apiFetch(url: String, method: String, body: String?, token: String?): Promise<ApiResponse> = js(
    """globalThis.fetch(url, {
        method, cache: 'no-store', credentials: 'omit', referrerPolicy: 'no-referrer',
        headers: Object.assign({}, body != null ? { 'content-type': 'application/json' } : {},
                               token != null ? { authorization: 'Bearer ' + token } : {}),
        body: body ?? undefined,
    }).then((r) => r.text().then((t) => ({ status: r.status, text: t })), () => ({ status: 0, text: '' }))""",
)
