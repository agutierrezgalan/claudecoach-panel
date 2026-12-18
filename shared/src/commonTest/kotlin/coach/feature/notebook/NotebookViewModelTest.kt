package coach.feature.notebook

import coach.data.FakeSessionStore
import coach.data.LoadError
import coach.data.SessionToken
import coach.data.notebook.Apartado
import coach.data.notebook.CuadernoRepository
import coach.data.notebook.ExerciseForm
import coach.data.notebook.FakeClock
import coach.data.notebook.FakeCuadernoApi
import coach.data.notebook.FakeCuadernoStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class) // runCurrent, UnconfinedTestDispatcher
class NotebookViewModelTest {
    private val api = FakeCuadernoApi()
    private val store = FakeCuadernoStore()
    private val clock = FakeClock()
    private val sessions = FakeSessionStore(SessionToken("tok-ok"))
    private var ids = 0

    /**
     * La pestaña suscrita al ViewModel (como la UI). El ViewModel trabaja en `backgroundScope`, que
     * `advanceUntilIdle` no espera: `runCurrent` procesa cada gesto entero antes de mirar el estado.
     */
    private class Screen(private val viewModel: NotebookViewModel, private val test: TestScope) {
        val state: NotebookUiState get() = viewModel.uiState.value
        val ready: NotebookContent.Ready get() = assertIs<NotebookContent.Ready>(state.content)

        fun act(action: NotebookAction) {
            viewModel.onAction(action)
            test.runCurrent()
        }

        fun clear() {
            test.backgroundScope.launch { viewModel.clear() }
            test.runCurrent()
        }
    }

    private fun TestScope.opened(): Screen {
        val repository = CuadernoRepository(api, store, sessions, clock)
        val viewModel = NotebookViewModel(repository, backgroundScope, clock) { "nuevo-${++ids}" }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return Screen(viewModel, this).also { it.act(NotebookAction.Shown) }
    }

    private val firstTechniqueBlock get() = api.server.apartados[Apartado.TECNICA][0]

    @Test
    fun opensFromTheBackend() = runTest {
        val ready = opened().ready
        assertEquals(false, ready.snapshot.sinConexion)
        assertNull(ready.warning)
        assertNull(ready.status)
    }

    @Test
    fun withoutNetworkOrCopyItFailsAndCanBeRetried() = runTest {
        api.online = false
        val screen = opened()
        val failed = assertIs<NotebookContent.Failed>(screen.state.content)
        assertEquals(LoadError.Network(null), failed.error)
        api.online = true
        screen.act(NotebookAction.Retry)
        assertIs<NotebookContent.Ready>(screen.state.content)
    }

    @Test
    fun preloadOnlyLoadsTheFirstTime() = runTest {
        val screen = opened()
        screen.act(NotebookAction.Preload)
        assertEquals(listOf("GET"), api.calls)
    }

    @Test
    fun showingTheTabAgainSyncsWithoutHidingTheNotebook() = runTest {
        val screen = opened()
        screen.act(NotebookAction.Shown)
        assertEquals(listOf("GET", "GET"), api.calls)
        assertIs<NotebookContent.Ready>(screen.state.content)
    }

    @Test
    fun sectionAndEditingAreChosenByTheUser() = runTest {
        val screen = opened()
        screen.act(NotebookAction.SelectSection(Apartado.TECNICA))
        screen.act(NotebookAction.ToggleEditing)
        assertEquals(Apartado.TECNICA, screen.state.section)
        assertTrue(screen.state.isEditing)
    }

    @Test
    fun anInvalidFormStaysOpenWithItsProblemAndIsNotSaved() = runTest {
        val screen = opened()
        screen.act(NotebookAction.SelectSection(Apartado.TECNICA))
        screen.act(NotebookAction.EditExercise(null, firstTechniqueBlock.id))
        screen.act(NotebookAction.SaveExercise(ExerciseForm(" ", "", "", "", firstTechniqueBlock.id)))
        assertEquals("Ponle un nombre.", screen.state.editor?.error)
        assertEquals(listOf("GET"), api.calls)
        screen.act(NotebookAction.CloseEditor)
        assertNull(screen.state.editor)
    }

    @Test
    fun anExistingExerciseOpensWithItsDataAndBlock() = runTest {
        val screen = opened()
        screen.act(NotebookAction.SelectSection(Apartado.TECNICA))
        val exercise = firstTechniqueBlock.ejercicios[0]
        screen.act(NotebookAction.EditExercise(exercise.id, null))
        val editor = assertIs<Editor.Exercise>(screen.state.editor)
        assertEquals(exercise.id, editor.id)
        assertEquals(exercise.nombre, editor.draft.nombre)
        assertEquals(firstTechniqueBlock.id, editor.draft.bloqueId)
    }

    @Test
    fun savingClosesTheFormAndSendsToTheBackend() = runTest {
        val screen = opened()
        screen.act(NotebookAction.SelectSection(Apartado.TECNICA))
        screen.act(NotebookAction.EditExercise(null, firstTechniqueBlock.id))
        screen.act(NotebookAction.SaveExercise(ExerciseForm("Multisaltos", "3 × 20 m", "", "", firstTechniqueBlock.id)))
        assertNull(screen.state.editor)
        assertEquals("Multisaltos", screen.ready.snapshot.cuaderno.apartados[Apartado.TECNICA][0].ejercicios.last().nombre)
        assertEquals(listOf("GET", "PUT"), api.calls)
        assertEquals("nuevo-1", firstTechniqueBlock.ejercicios.last().id)
        assertEquals(0, screen.ready.snapshot.pendientes)
    }

    @Test
    fun aBlockIsSavedInTheChosenSection() = runTest {
        val screen = opened()
        screen.act(NotebookAction.SelectSection(Apartado.TECNICA))
        screen.act(NotebookAction.EditBlock(null))
        screen.act(NotebookAction.SaveBlock(""))
        assertEquals("Ponle un título.", screen.state.editor?.error)
        screen.act(NotebookAction.SaveBlock("Velocidad"))
        assertNull(screen.state.editor)
        assertEquals("Velocidad", api.server.apartados[Apartado.TECNICA].last().titulo)
    }

    @Test
    fun deletingFromTheFormRemovesWhatItShows() = runTest {
        val screen = opened()
        screen.act(NotebookAction.SelectSection(Apartado.TECNICA))
        val exercise = firstTechniqueBlock.ejercicios[0]
        screen.act(NotebookAction.EditExercise(exercise.id, null))
        screen.act(NotebookAction.DeleteEdited)
        assertNull(screen.state.editor)
        assertTrue(api.server.apartados[Apartado.TECNICA][0].ejercicios.none { it.id == exercise.id })
    }

    @Test
    fun offlineEditsWaitAndGoWhenTheNetworkComesBack() = runTest {
        val screen = opened()
        api.online = false
        screen.act(NotebookAction.MoveBlock(api.server.apartados[Apartado.CALENTAMIENTO][1].id, -1))
        val offline = screen.ready.snapshot
        assertTrue(offline.sinConexion)
        assertEquals(2, offline.pendientes)
        assertTrue(screen.ready.status.orEmpty().startsWith("Sin conexión"))
        api.online = true
        screen.act(NotebookAction.Reconnected)
        assertEquals(0, screen.ready.snapshot.pendientes)
        assertEquals("Movilidad de ejemplo", api.server.apartados[Apartado.CALENTAMIENTO][0].titulo)
    }

    @Test
    fun anExpiredSessionKeepsTheNotebookAndWarns() = runTest {
        val screen = opened()
        api.status = LoadError.Unauthorized
        screen.act(NotebookAction.SelectSection(Apartado.TECNICA))
        screen.act(NotebookAction.EditExercise(firstTechniqueBlock.ejercicios[0].id, null))
        screen.act(NotebookAction.DeleteEdited)
        val ready = screen.ready
        assertEquals(2, ready.snapshot.pendientes) // la lápida y el hermano que se renumera
        assertTrue(ready.snapshot.cuaderno.apartados[Apartado.TECNICA][0].ejercicios.none { it.nombre == "Skipping de ejemplo" })
        assertTrue(ready.warning.orEmpty().contains("Face ID"))
        assertTrue(ready.status.orEmpty().contains("Face ID"))
    }

    @Test
    fun recoveryIsMarkedForTodayAndCanBeUndone() = runTest {
        val screen = opened()
        val id = api.server.apartados[Apartado.RECUPERACION][0].ejercicios[2].id
        screen.act(NotebookAction.ToggleRecovery(id))
        assertEquals(setOf(id), screen.ready.snapshot.recuperacionHoy)
        assertEquals(listOf(id), api.server.recuperacion.last().hechos)
        screen.act(NotebookAction.ToggleRecovery(id))
        assertEquals(emptySet(), screen.ready.snapshot.recuperacionHoy)
    }

    @Test
    fun doneTicksStayOnTheDevice() = runTest {
        val screen = opened()
        val id = api.server.apartados[Apartado.CALENTAMIENTO][0].ejercicios[0].id
        screen.act(NotebookAction.ToggleDone(id))
        assertEquals(setOf(id), screen.ready.snapshot.hechos)
        assertEquals(listOf("GET"), api.calls)
    }

    @Test
    fun forgettingTheDeviceEmptiesTheNotebook() = runTest {
        val screen = opened()
        screen.clear()
        assertEquals(NotebookContent.Idle, screen.state.content)
    }
}
