package coach.core.ui.chart

import coach.core.format.hoursClock
import coach.core.format.hoursMinutes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ChartMathTest {
    @Test
    fun ticksAreRoundNumbersThatCoverTheData() {
        val t = ChartMath.ticks(47.2, 52.6)
        assertEquals(listOf(46.0, 48.0, 50.0, 52.0, 54.0), t.values)
        assertEquals(46.0, t.lo)
        assertEquals(54.0, t.hi)
        assertEquals(0, t.decimals)
    }

    @Test
    fun smallRangesGetDecimalTicks() {
        val t = ChartMath.ticks(78.04, 78.6)
        assertEquals(listOf(78.0, 78.2, 78.4, 78.6), t.values)
        assertEquals(1, t.decimals)
    }

    @Test
    fun aFlatSeriesStillHasARange() {
        val t = ChartMath.ticks(50.0, 50.0)
        assertEquals(true, t.lo < 50.0 && t.hi > 50.0)
    }

    @Test
    fun barsStartAtZero() {
        val t = ChartMath.ticks(21.0, 40.4, zero = true)
        assertEquals(0.0, t.lo)
        assertEquals(listOf(0.0, 10.0, 20.0, 30.0, 40.0, 50.0), t.values)
    }

    @Test
    fun rollingMeanIsTrailingAndSkipsGaps() {
        val v = listOf(1.0, null, 3.0, 5.0, null, null, null, 7.0)
        val m = ChartMath.rollingMean(v, window = 3, minPoints = 2)
        assertNull(m[0]) // un solo dato
        assertNull(m[1])
        assertEquals(2.0, m[2]) // (1 + 3) / 2
        assertEquals(4.0, m[3]) // (3 + 5) / 2 en la ventana [null, 3, 5]
        assertNull(m[5]) // ventana [5, null, null]: un dato
        assertNull(m[7])
    }

    @Test
    fun nearestIndexFindsTheClosestPosition() {
        val xs = listOf(0.0, 10.0, 20.0, 30.0)
        assertEquals(0, ChartMath.nearestIndex(xs, -5.0))
        assertEquals(1, ChartMath.nearestIndex(xs, 14.9))
        assertEquals(2, ChartMath.nearestIndex(xs, 15.1))
        assertEquals(3, ChartMath.nearestIndex(xs, 99.0))
    }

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
}
