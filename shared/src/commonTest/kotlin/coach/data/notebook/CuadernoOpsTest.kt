package coach.data.notebook

import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CuadernoOpsTest {
    private val c = CuadernoCodec.decode(ContractFixtures.CUADERNO).ok()
    private val cal get() = c.apartados[Apartado.CALENTAMIENTO]
    private fun Cuaderno.cal() = apartados[Apartado.CALENTAMIENTO]
    private fun Cuaderno.names(i: Int) = cal()[i].ejercicios.map { it.nombre }

    @Test
    fun newExerciseLandsInItsBlockByOrder() {
        val out = CuadernoOps.apply(c, EdicionEjercicio("e-nuevo1", cal[0].id, 1, "Nuevo", "", "5", "", 100))
        assertEquals(listOf("Saltitos de ejemplo", "Nuevo", "Rebotes de ejemplo"), out.names(0))
    }

    @Test
    fun lastEditWinsAndOldEditsAreIgnored() {
        val e = cal[0].ejercicios[0]
        val newer = CuadernoOps.apply(c, e.change(cal[0].id).copy(notas = "nueva", editadoEn = 200))
        val stale = CuadernoOps.apply(newer, e.change(cal[0].id).copy(notas = "vieja", editadoEn = 100))
        assertEquals("nueva", stale.cal()[0].ejercicios[0].notas)
    }

    @Test
    fun deletingRemovesExercisesAndBlocks() {
        val e = cal[0].ejercicios[0]
        val out = CuadernoOps.apply(c, e.change(cal[0].id).copy(borrado = true, editadoEn = 100))
        assertEquals(listOf("Rebotes de ejemplo"), out.names(0))
        val b = cal[1]
        val noBlock = CuadernoOps.apply(c, EdicionBloque(b.id, Apartado.CALENTAMIENTO, b.orden, b.titulo, 100, borrado = true))
        assertEquals(1, noBlock.cal().size)
    }

    @Test
    fun movingAnExerciseToAnotherBlock() {
        val e = cal[0].ejercicios[0]
        val out = CuadernoOps.apply(c, e.change(cal[1].id).copy(orden = 5, editadoEn = 100))
        assertEquals(listOf("Rebotes de ejemplo"), out.names(0))
        assertEquals("Saltitos de ejemplo", out.cal()[1].ejercicios.last().nombre)
    }

    @Test
    fun recoveryMarksPerDay() {
        val id = c.apartados[Apartado.RECUPERACION][0].ejercicios[1].id
        val on = CuadernoOps.apply(c, Marca("2026-11-26", id, true, 1))
        assertEquals(listOf(id), on.recuperacion.last().hechos)
        assertEquals("2026-11-26", on.recuperacion.last().fecha)
        val off = CuadernoOps.apply(on, Marca("2026-11-26", id, false, 2))
        assertEquals(c.recuperacion, off.recuperacion) // día vacío: desaparece
        assertEquals(c, CuadernoOps.apply(c, Marca("2026-11-25", c.recuperacion.last().hechos[0], true, 3)))
    }

    @Test
    fun pendingQueueKeepsTheLatestChangePerItem() {
        val b = EdicionBloque("b-1234", Apartado.TECNICA, 1, "A", 1)
        val q = Pendientes().plus(listOf(b)).plus(listOf(b.copy(titulo = "B", editadoEn = 2)))
            .plusMark(Marca("2026-11-26", "e-1", true, 3)).plusMark(Marca("2026-11-26", "e-1", false, 4))
        assertEquals(listOf("B"), q.cambios.map { (it as EdicionBloque).titulo })
        assertEquals(listOf(false), q.marcas.map { it.hecho })
        assertEquals(2, q.size)
    }

    private fun Ejercicio.change(bloqueId: String) = EdicionEjercicio(id, bloqueId, orden, nombre, descripcion, dosis, notas, editadoEn)
}

class CuadernoEditsTest {
    private val c = CuadernoCodec.decode(ContractFixtures.CUADERNO).ok()
    private val cal = c.apartados[Apartado.CALENTAMIENTO]
    private val now = 1_000L
    private fun Cuaderno.cal() = apartados[Apartado.CALENTAMIENTO]

    private fun applied(cambios: List<Edicion>) = cambios.fold(c) { acc, x -> CuadernoOps.apply(acc, x) }

    @Test
    fun movingAnExerciseRenumbersItsBlock() {
        val second = cal[0].ejercicios[1]
        val cambios = CuadernoEdits.moveExercise(c, second.id, -1, now)
        assertTrue(cambios.all { it.editadoEn == now })
        assertEquals(listOf("Rebotes de ejemplo", "Saltitos de ejemplo"), applied(cambios).cal()[0].ejercicios.map { it.nombre })
        assertEquals(emptyList(), CuadernoEdits.moveExercise(c, cal[0].ejercicios[0].id, -1, now)) // ya es el primero
    }

    @Test
    fun movingABlockSwapsTheNumbers() {
        val cambios = CuadernoEdits.moveBlock(c, cal[1].id, -1, now)
        val out = applied(cambios).cal()
        assertEquals(listOf("Movilidad de ejemplo", "Activación de ejemplo"), out.map { it.titulo })
        assertEquals(listOf(1, 2), out.map { it.orden })
        assertEquals(emptyList(), CuadernoEdits.moveBlock(c, cal[1].id, 1, now))
    }

    @Test
    fun addingAndEditingExercises() {
        val form = ExerciseForm("  Zancadas  ", " 6 por pierna ", "", "", cal[1].id)
        val add = CuadernoEdits.saveExercise(c, null, form, "e-nuevo1", now)
        val e = applied(add).cal()[1].ejercicios.last()
        assertEquals("Zancadas", e.nombre)
        assertEquals("6 por pierna", e.dosis)
        val noDose = CuadernoEdits.saveExercise(c, cal[0].ejercicios[0].id, form.copy(dosis = " ", bloqueId = cal[0].id), "x", now)
        assertNull((noDose.single() as EdicionEjercicio).dosis)
        assertEquals(cal[0].ejercicios[0].orden, (noDose.single() as EdicionEjercicio).orden) // mismo bloque: mismo sitio
        val moved = CuadernoEdits.saveExercise(c, cal[0].ejercicios[0].id, form, "x", now)
        assertEquals("Zancadas", applied(moved).cal()[1].ejercicios.last().nombre) // otro bloque: al final
    }

    @Test
    fun addingRenamingAndDeletingBlocks() {
        val add = CuadernoEdits.saveBlock(c, null, Apartado.CALENTAMIENTO, "Carrera continua", "b-nuevo1", now)
        assertEquals(listOf(1, 2, 3), applied(add).cal().map { it.orden })
        val rename = CuadernoEdits.saveBlock(c, cal[0].id, Apartado.CALENTAMIENTO, "Saltos", "x", now)
        assertEquals("Saltos", applied(rename).cal()[0].titulo)
        val del = CuadernoEdits.deleteBlock(c, cal[0].id, now)
        val out = applied(del).cal()
        assertEquals(listOf("Movilidad de ejemplo"), out.map { it.titulo })
        assertEquals(listOf(1), out.map { it.orden }) // se renumera
    }

    @Test
    fun validatesTheForm() {
        val ok = ExerciseForm("Saltos", "8", "", "", cal[0].id)
        assertNull(CuadernoRules.check(ok))
        assertEquals("Ponle un nombre.", CuadernoRules.check(ok.copy(nombre = "  ")))
        assertEquals("El nombre admite 80 caracteres como mucho.", CuadernoRules.check(ok.copy(nombre = "x".repeat(81))))
        assertEquals("La dosis admite 40 caracteres como mucho.", CuadernoRules.check(ok.copy(dosis = "x".repeat(41))))
        assertEquals("La nota admite 300 caracteres como mucho.", CuadernoRules.check(ok.copy(notas = "x".repeat(301))))
        assertEquals("La descripción admite 1000 caracteres como mucho.", CuadernoRules.check(ok.copy(descripcion = "x".repeat(1001))))
        assertEquals("Ponle un título.", CuadernoRules.checkTitle(""))
        assertNull(CuadernoRules.checkTitle("Saltos"))
    }
}
