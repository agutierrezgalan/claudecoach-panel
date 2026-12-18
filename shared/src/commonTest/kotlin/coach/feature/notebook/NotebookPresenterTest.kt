package coach.feature.notebook

import coach.data.LoadError
import coach.data.notebook.Apartado
import coach.data.notebook.CuadernoCodec
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotebookPresenterTest {
    private val cuaderno = CuadernoCodec.decode(ContractFixtures.CUADERNO).ok()

    @Test
    fun blocksAreNumberedCardsAndSayWhenTheyGoBackToBack() {
        val first = cuaderno.apartados[Apartado.CALENTAMIENTO][0].ejercicios[0].id
        val cards = NotebookPresenter.blocks(cuaderno, Apartado.CALENTAMIENTO, setOf(first))
        assertEquals(listOf("1", "2"), cards.map { it.number })
        assertEquals(listOf(true, false), cards.map { it.isBackToBack }) // 2 ejercicios de seguido; 1 solo, no
        val (done, pending) = cards[0].exercises
        assertEquals("Saltitos de ejemplo", done.name)
        assertEquals("10 saltos", done.dose)
        assertEquals("Seguido del siguiente.", done.note)
        assertTrue(done.isDone)
        assertNull(pending.note) // nota vacía: no se pinta
        assertNull(pending.description)
        assertEquals(listOf(true, false), cards.map { it.isFirst })
        assertEquals(listOf(false, true), cards.map { it.isLast })
    }

    @Test
    fun progressCountsWhatIsDone() {
        val first = cuaderno.apartados[Apartado.CALENTAMIENTO][0].ejercicios[0].id
        val progress = NotebookPresenter.progress(NotebookPresenter.blocks(cuaderno, Apartado.CALENTAMIENTO, setOf(first)))
        assertEquals("1 de 3 hechos", progress.text)
        assertEquals(1.0 / 3, progress.fraction)
        assertFalse(progress.isComplete)
        assertNull(NotebookPresenter.progress(emptyList()).fraction)
    }

    @Test
    fun blockChoicesAreNumberedLikeTheCards() {
        val choices = NotebookPresenter.blockChoices(cuaderno.apartados[Apartado.CALENTAMIENTO])
        assertEquals("1 · ", choices[0].label.take(4))
        assertEquals(cuaderno.apartados[Apartado.CALENTAMIENTO].map { it.id }, choices.map { it.id })
    }

    @Test
    fun statusLineSaysWhatIsPending() {
        assertNull(NotebookPresenter.status(pending = 0, isOffline = false))
        assertEquals("Sin conexión · usando la copia de este móvil", NotebookPresenter.status(0, true))
        assertEquals("Sin conexión · 1 cambio pendiente", NotebookPresenter.status(1, true))
        assertEquals("Sin conexión · 3 cambios pendientes", NotebookPresenter.status(3, true))
        assertEquals("Guardando 2 cambios…", NotebookPresenter.status(2, false))
    }

    @Test
    fun rejectedChangesAndFailedSyncsAreExplained() {
        assertNull(NotebookPresenter.discarded(0))
        assertEquals("Un cambio no se pudo guardar: el servidor no lo aceptó.", NotebookPresenter.discarded(1))
        assertEquals("2 cambios no se pudieron guardar: el servidor no los aceptó.", NotebookPresenter.discarded(2))
        assertTrue(NotebookPresenter.syncWarning(LoadError.Unauthorized).endsWith("Face ID."))
    }
}
