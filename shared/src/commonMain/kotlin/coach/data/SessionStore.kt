package coach.data

/** Token de sesión opaco que entrega el backend tras Face ID (la app no lo interpreta). */
value class SessionToken(val value: String)

/** Dónde se guarda el token de sesión en este dispositivo. */
interface SessionStore {
    suspend fun load(): SessionToken?
    suspend fun save(token: SessionToken)
    suspend fun clear()
}
