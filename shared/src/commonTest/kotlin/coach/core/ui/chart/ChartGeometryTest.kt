package coach.core.ui.chart

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChartGeometryTest {
    private val nothing = Readout("", emptyList())

    private fun chart(vararg series: ChartSeries, size: Int = 3, xTicks: Int = ChartModel.DEFAULT_X_TICKS) = ChartModel(
        label = "",
        xLabels = (1..size).map { "d$it" },
        series = series.toList(),
        summary = nothing,
        readouts = List(size) { nothing },
        xTicks = xTicks,
    )

    private fun line(vararg values: Double?) = ChartSeries("línea", ChartColor.BODY, values.toList(), Mark.LINE)

    private fun bars(vararg values: Double?) = ChartSeries("barras", ChartColor.RUN, values.toList(), Mark.BARS)

    @Test
    fun aLineNeedsTwoPointsWithData() {
        assertFalse(chart(line(1.0, null, null)).hasEnoughData)
        assertTrue(chart(line(1.0, null, 2.0)).hasEnoughData)
        assertFalse(chart(line(1.0), size = 1).hasEnoughData)
    }

    @Test
    fun oneBarIsEnough() {
        assertTrue(chart(bars(null, 5.0, null)).hasEnoughData)
        assertFalse(chart(bars(null, null, null)).hasEnoughData)
    }

    @Test
    fun theYAxisCoversEverythingDrawnAndBarsStartAtZero() {
        val lineTicks = chart(line(50.0, 52.0, 54.0)).copy(reference = ChartReference(60.0, "objetivo")).yTicks()
        assertTrue(lineTicks.lo <= 50.0 && lineTicks.hi >= 60.0)
        assertTrue(lineTicks.lo > 0.0)
        assertEquals(0.0, chart(bars(5.0, 6.0, 7.0)).yTicks().lo)
    }

    @Test
    fun stackedBarsAreScaledByTheirSum() {
        val stacked = chart(bars(5.0, 5.0, 5.0), bars(5.0, 5.0, 5.0)).copy(isStacked = true)
        assertTrue(stacked.yTicks().hi >= 10.0)
        assertTrue(chart(bars(5.0, 5.0, 5.0), bars(5.0, 5.0, 5.0)).yTicks().hi < 10.0)
    }

    @Test
    fun xLabelsAreAllShownWhenTheyFitOrSpreadFromFirstToLast() {
        assertEquals(listOf(0, 1, 2), chart(line(1.0, 2.0, 3.0)).xTickIndexes())
        assertEquals(listOf(0, 3, 6, 9), chart(line(1.0, 2.0), size = 10, xTicks = 4).xTickIndexes())
    }

    @Test
    fun linesGoFromEdgeToEdgeAndBarsSitInTheMiddleOfTheirColumn() {
        val width = 2.0 + 90.0 + 34.0 // margen izquierdo + zona de dibujo + eje Y
        val lineGeometry = ChartGeometry(chart(line(0.0, 5.0, 10.0)), width)
        assertEquals(listOf(2.0, 47.0, 92.0), lineGeometry.xs)
        val barGeometry = ChartGeometry(chart(bars(1.0, 2.0, 3.0)), width)
        assertEquals(30.0, barGeometry.slot)
        assertEquals(listOf(17.0, 47.0, 77.0), barGeometry.xs)
    }

    @Test
    fun theTopTickIsAtTheTopOfThePlotAndTheBottomTickAtItsBottom() {
        val geometry = ChartGeometry(chart(bars(5.0, 10.0, 20.0)), 200.0)
        assertEquals(ChartGeometry.TOP, geometry.y(geometry.ticks.hi))
        assertEquals(geometry.plotBottom, geometry.y(geometry.ticks.lo))
        assertEquals(176.0 - 22.0, geometry.plotBottom)
    }
}
