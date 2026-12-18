package coach.platform.network

import coach.core.Outcome
import coach.data.ApiCall
import coach.data.DataLocation
import coach.data.LoadError
import coach.data.SessionToken
import coach.data.notebook.CuadernoApi

/** Cuaderno en el backend: GET y PUT /v1/cuaderno, POST /v1/recuperacion (siempre con sesión). */
internal class HttpCuadernoApi(private val url: (String) -> String = DataLocation::url) : CuadernoApi {
    override suspend fun cuaderno(token: SessionToken): Outcome<String, LoadError> =
        apiCall(url("/v1/cuaderno"), ApiCall.AUTHENTICATED, "GET", null, token)

    override suspend fun guardar(token: SessionToken, body: String): Outcome<String, LoadError> =
        apiCall(url("/v1/cuaderno"), ApiCall.CUADERNO_WRITE, "PUT", body, token)

    override suspend fun recuperacion(token: SessionToken, body: String): Outcome<String, LoadError> =
        apiCall(url("/v1/recuperacion"), ApiCall.CUADERNO_WRITE, "POST", body, token)
}
