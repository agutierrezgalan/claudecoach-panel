package coach.feature.notebook

import coach.core.format.clock
import coach.data.FakeSessionStore
import coach.data.LoadError
import coach.data.SessionToken
import coach.data.notebook.Apartado
import coach.data.notebook.CuadernoCodec
import coach.data.notebook.CuadernoRepository
import coach.data.notebook.ExerciseForm
import coach.data.notebook.FakeClock
import coach.data.notebook.FakeCuadernoApi
import coach.data.notebook.FakeCuadernoStore
import coach.fixtures.ContractFixtures
import coach.ok
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotebookPresentersTest {
    private val c = CuadernoCodec.decode(ContractFixtures.CUADERNO).ok()

    @Test
    fun blocksAreNumberedCardsAndSayWhenTheyGoBackToBack() {
        val first = c.apartados[Apartado.CALENTAMIENTO][0].ejercicios[0].id
        val cards = NotebookPresenters.blocks(c, Apartado.CALENTAMIENTO, setOf(first))
        assertEquals(listOf("1", "2"), cards.map { it.numero })
        assertEquals(listOf(true, false), cards.map { it.seguido }) // 2 ejercicios de seguido; 1 solo, no
        val (a, b) = cards[0].ejercicios
        assertEquals("Saltitos de ejemplo", a.nombre)
        assertEquals("10 saltos", a.dosis)
        assertEquals("Seguido del siguiente.", a.nota)
        assertTrue(a.hecho)
        assertNull(b.nota) // nota vacía: no se pinta
        assertNull(b.descripcion)
        assertEquals(listOf(true, false), cards.map { it.first })
        assertEquals(listOf(false, true), cards.map { it.last })
        assertEquals("1 de 3 hechos", NotebookPresenters.progress(cards))
    }

    @Test
    fun recoveryTodayAndThisMonth() {
        val opts = NotebookPresenters.recoveryToday(c, setOf("s-recuperacion-b1-e2"), "2026-11-26")
        assertEquals(listOf("Estiramientos", "Rodillo", "Calor"), opts.map { it.nombre })
        assertEquals(listOf(false, true, false), opts.map { it.hecho })
        assertEquals(listOf(3, 2, 2), opts.map { it.dias }) // días del mes con cada opción
        val m = NotebookPresenters.month(c, "2026-11-26")
        assertEquals("Noviembre 2026", m.titulo)
        assertEquals(6, m.offset) // el 1 de noviembre de 2026 es domingo
        assertEquals(30, m.cells.size)
        val d25 = m.cells[24]
        assertEquals(25, d25.dia)
        assertEquals(listOf(true, true, true), d25.hechos)
        assertEquals(listOf(true, false, false), m.cells[19].hechos)
        assertTrue(m.cells[25].hoy)
        assertTrue(m.cells[26].futuro)
        assertEquals("25 de noviembre: Estiramientos, Rodillo, Calor", d25.etiqueta)
        assertEquals("21 de noviembre: nada", m.cells[20].etiqueta)
    }

    @Test
    fun weekdaysAreRight() {
        assertEquals(0, NotebookPresenters.weekday("2026-12-14")) // lunes
        assertEquals(3, NotebookPresenters.weekday("2026-12-17")) // jueves
        assertEquals(5, NotebookPresenters.weekday("2024-02-24"))
        assertEquals(29, NotebookPresenters.daysInMonth(2024, 2))
        assertEquals(28, NotebookPresenters.daysInMonth(2026, 2))
    }

    @Test
    fun statusLineSaysWhatIsPending() {
        assertNull(NotebookPresenters.status(pendientes = 0, sinConexion = false))
        assertEquals("Sin conexión · usando la copia de este móvil", NotebookPresenters.status(0, true))
        assertEquals("Sin conexión · 1 cambio pendiente", NotebookPresenters.status(1, true))
        assertEquals("Sin conexión · 3 cambios pendientes", NotebookPresenters.status(3, true))
        assertEquals("Guardando 2 cambios…", NotebookPresenters.status(2, false))
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CuadernoControllerTest {
    private val api = FakeCuadernoApi()
    private val store = FakeCuadernoStore()
    private val clock = FakeClock()
    private val sessions = FakeSessionStore(SessionToken("tok-ok"))
    private var n = 0

    private fun TestScope.opened(): CuadernoController =
        CuadernoController(CuadernoRepository(api, store, sessions, clock), this, clock) { "nuevo-${++n}" }
            .also {
                it.open()
                advanceUntilIdle()
            }

    private fun CuadernoController.ready() = assertIs<CuadernoState.Ready>(state.value)

    @Test
    fun opensFromTheBackend() = runTest {
        val s = opened().ready()
        assertEquals(false, s.snapshot.sinConexion)
        assertNull(s.aviso)
    }

    @Test
    fun withoutNetworkOrCopyItFails() = runTest {
        api.online = false
        assertEquals(CuadernoState.Failed(LoadError.Network(null)), opened().state.value)
    }

    @Test
    fun invalidFormsAreNotSaved() = runTest {
        val c = opened()
        val bloque = api.server.apartados[Apartado.TECNICA][0].id
        assertEquals("Ponle un nombre.", c.saveExercise(null, ExerciseForm(" ", "", "", "", bloque)))
        advanceUntilIdle()
        assertEquals(listOf("GET"), api.calls)
    }

    @Test
    fun savingSendsToTheBackend() = runTest {
        val c = opened()
        val bloque = api.server.apartados[Apartado.TECNICA][0].id
        assertNull(c.saveExercise(null, ExerciseForm("Multisaltos", "3 × 20 m", "", "", bloque)))
        advanceUntilIdle()
        assertEquals("Multisaltos", c.ready().snapshot.cuaderno.apartados[Apartado.TECNICA][0].ejercicios.last().nombre)
        assertEquals(listOf("GET", "PUT"), api.calls)
        assertEquals("nuevo-1", api.server.apartados[Apartado.TECNICA][0].ejercicios.last().id)
        assertEquals(0, c.ready().snapshot.pendientes)
    }

    @Test
    fun offlineEditsWaitAndGoWhenTheNetworkComesBack() = runTest {
        val c = opened()
        api.online = false
        c.moveBlock(api.server.apartados[Apartado.CALENTAMIENTO][1].id, -1)
        advanceUntilIdle()
        val offline = c.ready().snapshot
        assertTrue(offline.sinConexion)
        assertEquals(2, offline.pendientes)
        api.online = true
        c.sync()
        advanceUntilIdle()
        assertEquals(0, c.ready().snapshot.pendientes)
        assertEquals("Movilidad de ejemplo", api.server.apartados[Apartado.CALENTAMIENTO][0].titulo)
    }

    @Test
    fun anExpiredSessionKeepsTheNotebookAndWarns() = runTest {
        val c = opened()
        api.status = LoadError.Unauthorized
        c.deleteExercise(api.server.apartados[Apartado.TECNICA][0].ejercicios[0].id)
        advanceUntilIdle()
        val s = c.ready()
        assertEquals(2, s.snapshot.pendientes) // la lápida y el hermano que se renumera
        assertTrue(s.snapshot.cuaderno.apartados[Apartado.TECNICA][0].ejercicios.none { it.nombre == "Skipping de ejemplo" })
        assertTrue(s.aviso.orEmpty().contains("Face ID"))
    }

    @Test
    fun recoveryIsMarkedForTodayAndCanBeUndone() = runTest {
        val c = opened()
        val id = api.server.apartados[Apartado.RECUPERACION][0].ejercicios[2].id
        c.toggleRecovery(id)
        advanceUntilIdle()
        assertEquals(setOf(id), c.ready().snapshot.recuperacionHoy)
        assertEquals(listOf(id), api.server.recuperacion.last().hechos)
        c.toggleRecovery(id)
        advanceUntilIdle()
        assertEquals(emptySet(), c.ready().snapshot.recuperacionHoy)
    }

    @Test
    fun doneTicksStayOnTheDevice() = runTest {
        val c = opened()
        val id = api.server.apartados[Apartado.CALENTAMIENTO][0].ejercicios[0].id
        c.toggleDone(id)
        advanceUntilIdle()
        assertEquals(setOf(id), c.ready().snapshot.hechos)
        assertEquals(listOf("GET"), api.calls)
    }
}
