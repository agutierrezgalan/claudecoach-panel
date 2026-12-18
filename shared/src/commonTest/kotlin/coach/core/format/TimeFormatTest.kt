package coach.core.format

import kotlin.test.Test
import kotlin.test.assertEquals

class TimeFormatTest {
    @Test
    fun hoursAndMinutes() {
        assertEquals("6 h 37 min", hoursMinutes(6.61))
        assertEquals("7 h", hoursMinutes(7.0))
        assertEquals("8 h", hoursMinutes(7.999))
        assertEquals("—", hoursMinutes(null))
    }

    @Test
    fun sleepAsAClock() {
        assertEquals("6:37", hoursClock(6.61))
        assertEquals("7:05", hoursClock(7.0833))
        assertEquals("—", hoursClock(null))
    }

    @Test
    fun clockFormat() {
        assertEquals("0:59", clock(59))
        assertEquals("1:00:00", clock(3600))
        assertEquals("59:59", clock(3599))
    }
}
