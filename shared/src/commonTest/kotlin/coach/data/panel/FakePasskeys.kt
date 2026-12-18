package coach.data.panel

import coach.core.Outcome
import coach.data.LoadError

class FakePasskeys(var cancel: Boolean = false, override val isSupported: Boolean = true) : Passkeys {
    var creates = 0
    var gets = 0
    override suspend fun create(optionsJson: String): Outcome<String, LoadError> {
        creates++
        return if (cancel) Outcome.Err(LoadError.PasskeyCancelled) else Outcome.Ok("""{"id":"cred"}""")
    }
    override suspend fun get(optionsJson: String): Outcome<String, LoadError> {
        gets++
        return if (cancel) Outcome.Err(LoadError.PasskeyCancelled) else Outcome.Ok("""{"id":"cred"}""")
    }
}
