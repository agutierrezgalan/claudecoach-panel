package coach.data.panel

import coach.core.Outcome
import coach.data.LoadError
import coach.data.SessionToken
/** API del backend (Cloudflare). Las opciones y respuestas de WebAuthn viajan como JSON sin tocar. */
interface PanelApi {
    suspend fun registrationOptions(password: String): Outcome<String, LoadError>
    suspend fun register(credentialJson: String): Outcome<Unit, LoadError>
    suspend fun loginOptions(): Outcome<String, LoadError>
    suspend fun login(assertionJson: String): Outcome<SessionToken, LoadError>
    suspend fun panel(token: SessionToken): Outcome<String, LoadError>
    suspend fun logout(token: SessionToken)
}
