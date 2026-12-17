package coach.data.notebook

import coach.core.Outcome
import coach.data.DeviceClock
import coach.data.LoadError
import coach.data.SessionToken
import coach.err
import coach.fixtures.ContractFixtures
import coach.ok
import coach.presentation.FakeSessionStore
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Backend de mentira: aplica lo que recibe sobre el fixture, como el de verdad. */
class FakeCuadernoApi : CuadernoApi {
    var online = true
    var status: LoadError? = null
    var server: Cuaderno = CuadernoCodec.decode(ContractFixtures.CUADERNO).ok()
    val calls = mutableListOf<String>()
    val bodies = mutableListOf<String>()

    private fun reply(): Outcome<String, LoadError> {
        val failure = if (online) status else LoadError.Network(null)
        return if (failure != null) Outcome.Err(failure) else Outcome.Ok(CuadernoCodec.encode(server))
    }

    override suspend fun cuaderno(token: SessionToken): Outcome<String, LoadError> {
        calls += "GET"
        if (token.value != "tok-ok") return Outcome.Err(LoadError.Unauthorized)
        val failure = if (online) status?.takeIf { it != LoadError.Rejected } else LoadError.Network(null)
        return if (failure != null) Outcome.Err(failure) else Outcome.Ok(CuadernoCodec.encode(server))
    }

    override suspend fun guardar(token: SessionToken, body: String): Outcome<String, LoadError> {
        calls += "PUT"
        bodies += body
        if (online && status == null) {
            val q = CuadernoCodec.decodeQueue("""{"cambios":${Json.parseToJsonElement(body).jsonObject.getValue("cambios")}}""")
            server = q.cambios.fold(server) { acc, x -> CuadernoOps.apply(acc, x) }
        }
        return reply()
    }

    override suspend fun recuperacion(token: SessionToken, body: String): Outcome<String, LoadError> {
        calls += "POST"
        bodies += body
        if (online && status == null) {
            val q = CuadernoCodec.decodeQueue("""{"marcas":${Json.parseToJsonElement(body).jsonObject.getValue("marcas")}}""")
            server = q.marcas.fold(server) { acc, x -> CuadernoOps.apply(acc, x) }
        }
        return reply()
    }
}

class FakeCuadernoStore : CuadernoStore {
    val data = mutableMapOf<LocalKey, String>()
    override suspend fun read(key: LocalKey): String? = data[key]
    override suspend fun write(key: LocalKey, value: String) {
        data[key] = value
    }
    override suspend fun clear() = data.clear()
}

class FakeClock(var now: Long = 1_000, var today: String = "2026-11-26") : DeviceClock {
    override fun now(): Long = now
    override fun today(): String = today
}

class CuadernoRepositoryTest {
    private val api = FakeCuadernoApi()
    private val store = FakeCuadernoStore()
    private val clock = FakeClock()
    private val repo = CuadernoRepository(api, store, FakeSessionStore(SessionToken("tok-ok")), clock)
    private val rename = EdicionBloque("s-tecnica-b1", Apartado.TECNICA, 1, "Drills", 500)

    @Test
    fun withNetworkReadsTheBackendAndKeepsALocalCopy() = runTest {
        val s = repo.sync().ok()
        assertFalse(s.sinConexion)
        assertEquals(0, s.pendientes)
        assertEquals(listOf("GET"), api.calls)
        assertTrue(store.data.containsKey(LocalKey.COPIA))
    }

    @Test
    fun withoutNetworkUsesTheLocalCopyOnly() = runTest {
        repo.sync().ok()
        api.server = api.server.copy(hoy = "2026-11-27")
        api.online = false
        val fresh = CuadernoRepository(api, store, FakeSessionStore(SessionToken("tok-ok")), clock)
        val s = fresh.sync().ok()
        assertTrue(s.sinConexion)
        assertEquals("2026-11-26", s.cuaderno.hoy)
        // sin copia y sin red: no hay nada que enseñar
        val empty = CuadernoRepository(api, FakeCuadernoStore(), FakeSessionStore(SessionToken("tok-ok")), clock)
        assertEquals(LoadError.Network(null), empty.sync().err())
    }

    @Test
    fun withNetworkTheCopyIsNeverUsed() = runTest {
        store.data[LocalKey.COPIA] = CuadernoCodec.encode(api.server.copy(hoy = "2000-01-01"))
        assertEquals("2026-11-26", repo.sync().ok().cuaderno.hoy)
    }

    @Test
    fun offlineEditsAreQueuedShownAndSentWhenBack() = runTest {
        repo.sync().ok()
        api.online = false
        val local = assertNotNull(repo.edit(listOf(rename)))
        assertEquals("Drills", local.cuaderno.apartados[Apartado.TECNICA][0].titulo)
        assertEquals(1, local.pendientes)
        val offline = repo.sync().ok()
        assertTrue(offline.sinConexion)
        assertEquals(1, offline.pendientes)
        assertEquals("Drills", offline.cuaderno.apartados[Apartado.TECNICA][0].titulo)
        // la cola sobrevive a cerrar la app
        val reopened = CuadernoRepository(api, store, FakeSessionStore(SessionToken("tok-ok")), clock)
        assertEquals(1, reopened.sync().ok().pendientes)
        api.online = true
        val back = reopened.sync().ok()
        assertEquals(0, back.pendientes)
        assertFalse(back.sinConexion)
        assertEquals("Drills", api.server.apartados[Apartado.TECNICA][0].titulo)
        assertEquals(1, Json.parseToJsonElement(api.bodies.last()).jsonObject.getValue("cambios").jsonArray.size)
    }

    @Test
    fun anExpiredSessionKeepsTheQueue() = runTest {
        repo.sync().ok()
        api.status = LoadError.Unauthorized
        repo.edit(listOf(rename))
        assertEquals(LoadError.Unauthorized, repo.sync().err())
        assertEquals(1, CuadernoCodec.decodeQueue(store.data[LocalKey.COLA]).size)
    }

    @Test
    fun changesTheBackendRejectsAreDroppedAndReported() = runTest {
        repo.sync().ok()
        api.status = LoadError.Rejected
        repo.edit(listOf(rename))
        api.status = null
        val s = repo.sync().ok()
        assertEquals(0, s.pendientes)
        assertEquals(0, s.descartados) // el segundo intento ya fue bien: nada perdido
        api.status = LoadError.Rejected
        repo.edit(listOf(rename.copy(editadoEn = 600)))
        val dropped = repo.sync().ok()
        assertEquals(1, dropped.descartados)
        assertEquals(0, dropped.pendientes)
    }

    @Test
    fun aServerErrorKeepsTheQueueForLater() = runTest {
        repo.sync().ok()
        api.status = LoadError.Network(503)
        repo.edit(listOf(rename))
        val s = repo.sync().ok()
        assertEquals(1, s.pendientes)
        assertTrue(s.sinConexion)
    }

    @Test
    fun recoveryMarksGoToTheBackendWithTheDay() = runTest {
        repo.sync().ok()
        val id = api.server.apartados[Apartado.RECUPERACION][0].ejercicios[0].id
        clock.today = "2026-11-27"
        val local = assertNotNull(repo.mark(id, true))
        assertEquals(setOf(id), local.recuperacionHoy)
        val s = repo.sync().ok()
        assertEquals(listOf("POST"), api.calls.drop(1))
        assertEquals(DiaRecuperacion("2026-11-27", listOf(id)), s.cuaderno.recuperacion.last())
        assertEquals(setOf(id), s.recuperacionHoy)
    }

    @Test
    fun doneTicksAreLocalAndResetTheNextDay() = runTest {
        repo.sync().ok()
        val id = api.server.apartados[Apartado.CALENTAMIENTO][0].ejercicios[0].id
        assertEquals(setOf(id), repo.toggleDone(id)?.hechos)
        assertEquals(setOf(id), repo.sync().ok().hechos)
        assertEquals(listOf("GET", "GET"), api.calls) // nunca van al backend
        clock.today = "2026-11-27"
        assertEquals(emptySet(), repo.sync().ok().hechos)
        repo.toggleDone(id)
        assertEquals(emptySet(), repo.toggleDone(id)?.hechos)
    }

    @Test
    fun withoutSessionThereIsNothingToRead() = runTest {
        val noSession = CuadernoRepository(api, store, FakeSessionStore(null), clock)
        assertEquals(LoadError.Unauthorized, noSession.sync().err())
        assertNull(store.data[LocalKey.COPIA])
    }

    @Test
    fun forgettingTheDeviceWipesTheLocalCopy() = runTest {
        repo.sync().ok()
        repo.toggleDone("x-1234")
        repo.clear()
        assertTrue(store.data.isEmpty())
    }
}
