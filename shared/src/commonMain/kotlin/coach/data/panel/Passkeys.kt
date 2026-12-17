package coach.data.panel

import coach.core.Outcome
import coach.data.LoadError
/** Passkeys del dispositivo (Face ID / Touch ID): crear una y firmar un reto con ella. */
interface Passkeys {
    suspend fun create(optionsJson: String): Outcome<String, LoadError>
    suspend fun get(optionsJson: String): Outcome<String, LoadError>
}
