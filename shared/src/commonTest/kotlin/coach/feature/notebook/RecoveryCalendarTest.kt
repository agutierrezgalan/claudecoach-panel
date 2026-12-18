package coach.feature.notebook

import coach.data.notebook.CuadernoCodec
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecoveryCalendarTest {
    private val cuaderno = CuadernoCodec.decode(ContractFixtures.CUADERNO).ok()

    @Test
    fun todayListsEachOptionWithItsDaysThisMonth() {
        val options = RecoveryCalendar.options(cuaderno, setOf("s-recuperacion-b1-e2"), "2026-11-26")
        assertEquals(listOf("Estiramientos", "Rodillo", "Calor"), options.map { it.name })
        assertEquals(listOf(false, true, false), options.map { it.isDoneToday })
        assertEquals(listOf(3, 2, 2), options.map { it.daysThisMonth })
        assertEquals("3 días este mes", options[0].daysLabel)
        assertEquals("1 día este mes", options[0].copy(daysThisMonth = 1).daysLabel)
        assertEquals("Ningún día este mes", options[0].copy(daysThisMonth = 0).daysLabel)
    }

    @Test
    fun theMonthIsAMondayFirstGrid() {
        val month = RecoveryCalendar.month(cuaderno, "2026-11-26")
        assertEquals("Noviembre 2026", month.title)
        assertEquals(listOf("Estiramientos", "Rodillo", "Calor"), month.legend)
        assertEquals(6, month.leadingBlanks) // el 1 de noviembre de 2026 es domingo
        assertEquals(30, month.cells.size)
        val day25 = month.cells[24]
        assertEquals(25, day25.day)
        assertEquals(listOf(true, true, true), day25.done)
        assertEquals(listOf(true, false, false), month.cells[19].done)
        assertTrue(month.cells[25].isToday)
        assertTrue(month.cells[26].isFuture)
        assertEquals("25 de noviembre: Estiramientos, Rodillo, Calor", day25.label)
        assertEquals("21 de noviembre: nada", month.cells[20].label)
    }

    @Test
    fun theMoreIsDoneTheFullerTheDay() {
        val month = RecoveryCalendar.month(cuaderno, "2026-11-26")
        val all = month.cells[24]
        assertEquals(0.18 + 0.82 * 1.0, all.fill)
        assertTrue(all.isDense)
        val one = month.cells[19]
        assertEquals(0.18 + 0.82 * (1.0 / 3), one.fill)
        assertFalse(one.isDense)
        assertNull(month.cells[20].fill)
    }

    @Test
    fun weekdaysAreRight() {
        assertEquals(0, RecoveryCalendar.weekday("2026-12-14")) // lunes
        assertEquals(3, RecoveryCalendar.weekday("2026-12-17")) // jueves
        assertEquals(5, RecoveryCalendar.weekday("2024-02-24"))
        assertEquals(29, RecoveryCalendar.daysInMonth(2024, 2))
        assertEquals(28, RecoveryCalendar.daysInMonth(2026, 2))
    }
}
