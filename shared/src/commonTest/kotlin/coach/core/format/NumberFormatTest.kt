package coach.core.format

import kotlin.test.Test
import kotlin.test.assertEquals

class NumberFormatTest {
    @Test
    fun numberFormatIsSpanishAndStable() {
        assertEquals("1,38", 1.38.es(2))
        assertEquals("6", 6.0.es())
        assertEquals("-2,5", (-2.5).es())
        assertEquals("0", (-0.04).es())
        assertEquals("—", (null as Double?).es())
        assertEquals("119,5 kg", 119.5.es(1, " kg"))
        assertEquals("S47", weekLabel("2026-W47"))
    }

    @Test
    fun groupsThousandsFromFiveDigits() {
        assertEquals("9500", 9500.grouped())
        assertEquals("24.457", 24457.grouped())
        assertEquals("1.234.567", 1234567.grouped())
        assertEquals("0", 0.grouped())
    }
}
