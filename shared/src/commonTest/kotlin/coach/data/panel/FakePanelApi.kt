package coach.data.panel

import coach.core.Outcome
import coach.data.LoadError
import coach.data.SessionToken
import coach.fixtures.ContractFixtures

/** API de mentira: «buena» es la contraseña de registro y «tok-ok» el único token válido. */
class FakePanelApi : PanelApi {
    var hasPasskey = true
    var panelResult: Outcome<String, LoadError> = Outcome.Ok(ContractFixtures.PLAIN)
    var tooManyAttempts = false
    var offline = false
    val calls = mutableListOf<String>()

    override suspend fun registrationOptions(password: String): Outcome<String, LoadError> {
        calls += "registrationOptions"
        return when {
            tooManyAttempts -> Outcome.Err(LoadError.TooManyAttempts)
            password != "buena" -> Outcome.Err(LoadError.WrongPassword)
            else -> Outcome.Ok("""{"challenge":"reg"}""")
        }
    }

    override suspend fun register(credentialJson: String): Outcome<Unit, LoadError> {
        calls += "register"
        hasPasskey = true
        return Outcome.Ok(Unit)
    }

    override suspend fun loginOptions(): Outcome<String, LoadError> {
        calls += "loginOptions"
        if (offline) return Outcome.Err(LoadError.Network(null))
        return if (hasPasskey) Outcome.Ok("""{"challenge":"login"}""") else Outcome.Err(LoadError.NoPasskey)
    }

    override suspend fun login(assertionJson: String): Outcome<SessionToken, LoadError> {
        calls += "login"
        return Outcome.Ok(SessionToken("tok-ok"))
    }

    override suspend fun panel(token: SessionToken): Outcome<String, LoadError> {
        calls += "panel"
        return if (token.value == "tok-ok") panelResult else Outcome.Err(LoadError.Unauthorized)
    }

    override suspend fun logout(token: SessionToken) {
        calls += "logout"
    }
}
