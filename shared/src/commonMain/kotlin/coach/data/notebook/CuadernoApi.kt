package coach.data.notebook

import coach.core.Outcome
import coach.data.LoadError
import coach.data.SessionToken
/** API del cuaderno en el backend: los cuerpos y respuestas viajan como JSON (ver CuadernoCodec). */
interface CuadernoApi {
    suspend fun cuaderno(token: SessionToken): Outcome<String, LoadError>
    suspend fun guardar(token: SessionToken, body: String): Outcome<String, LoadError>
    suspend fun recuperacion(token: SessionToken, body: String): Outcome<String, LoadError>
}
