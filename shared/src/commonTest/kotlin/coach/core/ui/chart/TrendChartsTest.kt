package coach.core.ui.chart

import coach.core.ui.FakeDateLabels
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TrendChartsTest {
    private val dates = listOf("2026-11-01", "2026-11-02", "2026-11-03")

    @Test
    fun dailyReadsEachDayAndSummarisesTheDaysWithData() {
        val chart = TrendCharts.daily(dates, listOf(50.0, null, 54.0), "HRV", " ms", FakeDateLabels)
        assertEquals("HRV, últimos 3 días", chart.label)
        assertEquals(listOf("11-01", "11-02", "11-03"), chart.xLabels)
        assertEquals(Readout("3 días · 2 con dato", listOf(ReadoutItem(ChartColor.BODY, "media 52 ms"))), chart.summary)
        assertEquals("día 2026-11-02", chart.readout(1).title)
        assertEquals(ReadoutItem(ChartColor.BODY, "sin dato"), chart.readout(1).items.first())
        assertEquals(listOf(Mark.DOTS, Mark.AREA), chart.series.map { it.mark })
        assertEquals("Aún no hay datos de hrv", chart.emptyText)
    }

    @Test
    fun aNormalRangeIsReadAndTheAverageBecomesALine() {
        val range = ChartBand(listOf(40.0, 40.0, 40.0), listOf(60.0, 60.0, null))
        val chart = TrendCharts.daily(dates, listOf(50.0, 52.0, 54.0), "HRV", " ms", FakeDateLabels, normalRange = range)
        assertEquals(Mark.LINE, chart.series[1].mark)
        assertEquals(ReadoutItem(null, "normal 40-60"), chart.readout(0).items.last())
        assertEquals(listOf("54 ms", "7 d 52 ms"), chart.readout(2).items.map { it.text })
    }

    @Test
    fun barsUseInkForTheAverage() {
        val chart = TrendCharts.daily(dates, listOf(7.0, 6.0, 8.0), "Sueño", " h", FakeDateLabels, isBars = true)
        assertEquals(listOf(ChartColor.BODY, ChartColor.INK), chart.series.map { it.color })
    }

    @Test
    fun pointsShowFirstToLastAndAreShorterWhenThereAreFew() {
        val chart = TrendCharts.points(listOf("2026-10-01" to 36.0, "2026-11-01" to 36.2), ChartColor.BODY, "Masa", " kg", FakeDateLabels)
        assertEquals(Readout("2 mediciones", listOf(ReadoutItem(ChartColor.BODY, "36 → 36,2 kg"))), chart.summary)
        assertEquals(Readout("día 2026-11-01", listOf(ReadoutItem(ChartColor.BODY, "36,2 kg"))), chart.readout(1))
        assertEquals(120, chart.height)
        assertEquals(3, chart.xTicks)
        assertEquals(true, chart.series.single().connectsGaps)
    }

    @Test
    fun noPointsMeansNoSummaryValue() {
        val chart = TrendCharts.points(emptyList(), ChartColor.RUN, "VO2max", "", FakeDateLabels)
        assertEquals(emptyList(), chart.summary.items)
        assertNull(chart.readouts.firstOrNull())
    }
}
