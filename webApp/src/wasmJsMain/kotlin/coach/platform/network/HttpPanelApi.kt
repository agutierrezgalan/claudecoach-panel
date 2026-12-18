package coach.platform.network

import coach.core.Outcome
import coach.data.ApiCall
import coach.data.DataLocation
import coach.data.LoadError
import coach.data.SessionToken
import coach.data.panel.PanelApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Cliente de la API del backend (Cloudflare): passkeys, sesión y datos del panel. */
internal class HttpPanelApi(private val url: (String) -> String = DataLocation::url) : PanelApi {
    override suspend fun registrationOptions(password: String): Outcome<String, LoadError> =
        call(ApiCall.REGISTER, "POST", "/auth/register/options", jsonBody("password" to JsonPrimitive(password)))

    override suspend fun register(credentialJson: String): Outcome<Unit, LoadError> =
        when (val result = call(ApiCall.REGISTER_VERIFY, "POST", "/auth/register/verify", wrapWebAuthnResponse(credentialJson))) {
            is Outcome.Ok -> Outcome.Ok(Unit)
            is Outcome.Err -> result
        }

    override suspend fun loginOptions(): Outcome<String, LoadError> = call(ApiCall.LOGIN_OPTIONS, "POST", "/auth/login/options", null)

    override suspend fun login(assertionJson: String): Outcome<SessionToken, LoadError> =
        when (val result = call(ApiCall.LOGIN, "POST", "/auth/login/verify", wrapWebAuthnResponse(assertionJson))) {
            is Outcome.Err -> result
            is Outcome.Ok -> tokenFrom(result.value)
        }

    override suspend fun panel(token: SessionToken): Outcome<String, LoadError> =
        call(ApiCall.AUTHENTICATED, "GET", "/v1/panel", null, token)

    override suspend fun logout(token: SessionToken) {
        call(ApiCall.AUTHENTICATED, "POST", "/auth/logout", null, token)
    }

    private suspend fun call(kind: ApiCall, method: String, path: String, body: String?, token: SessionToken? = null) =
        apiCall(url(path), kind, method, body, token)

    /** {"token": "..."} de /auth/login/verify. */
    private fun tokenFrom(json: String): Outcome<SessionToken, LoadError> = try {
        val token = Json.parseToJsonElement(json).jsonObject["token"]?.jsonPrimitive?.contentOrNull
        if (token.isNullOrBlank()) Outcome.Err(LoadError.Corrupt("sin token")) else Outcome.Ok(SessionToken(token))
    } catch (e: IllegalArgumentException) {
        Outcome.Err(LoadError.Corrupt("respuesta de login"))
    }

    private fun jsonBody(vararg fields: Pair<String, JsonPrimitive>): String = JsonObject(fields.toMap()).toString()

    /** {"response": <respuesta de WebAuthn tal cual>} */
    private fun wrapWebAuthnResponse(json: String): String = buildJsonObject { put("response", Json.parseToJsonElement(json)) }.toString()
}
