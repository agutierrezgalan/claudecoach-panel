package coach.feature.panel.running

import coach.core.ui.FakeDateLabels
import coach.core.ui.Tone
import coach.core.ui.chart.ReadoutItem
import coach.data.panel.Salida
import coach.data.panel.SemanaCarrera
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RunningOverviewTest {
    private val spikes = SpikesModel(
        "Pico alto",
        Tone.BAD,
        "",
        listOf(SpikeRow("20/11", "12", "+40 %", "", Tone.WARN), SpikeRow("24/11", "15", "+60 %", "", Tone.BAD)),
    )

    @Test
    fun theRunLinkFlagsTheMostSeriousSpike() {
        val link = RunningPresenter.runLink(EasyPaceModel("5:40", "FC < 150", null, null), spikes)
        assertEquals(RunFlag("Pico alto el 24/11 (+60 %)", Tone.BAD), link.flag)
        assertEquals("FC < 150", link.sub)
        assertEquals("Rodaje suave a 5:40 por km. Abrir Carrera", link.ariaLabel)
    }

    @Test
    fun withoutPaceOrSpikesTheLinkInvitesToOpenRunning() {
        val link = RunningPresenter.runLink(null, spikes.copy(rows = emptyList()))
        assertNull(link.pace)
        assertNull(link.flag)
        assertEquals("Ritmos, picos y predicciones", link.sub)
        assertEquals("Rodaje suave a sin dato por km. Abrir Carrera", link.ariaLabel)
    }

    @Test
    fun recentRunsGoNewestFirstWithBarsRelativeToTheLongest() {
        val rows = RunningPresenter.recentRuns(
            listOf(Salida("2026-11-20", km = 10.0, ritmo = "5:30", fc = 148.0), Salida("2026-11-22", km = 0.2)),
            FakeDateLabels,
        )
        assertEquals(listOf("día 2026-11-22", "día 2026-11-20"), rows.map { it.date })
        assertEquals(listOf(4.0, 100.0), rows.map { it.barPercent })
        assertEquals(RecentRunRow("día 2026-11-20", "10", 100.0, "5:30 /km", "148 ppm"), rows[1])
        assertEquals("—", rows[0].pace)
    }

    @Test
    fun weeksChartMarksTheCurrentWeekAndAveragesTheFinishedOnes() {
        val weeks = listOf(
            SemanaCarrera("2026-W46", salidas = 5, km = 40.0, ritmo = "5:20", larga = 16.0),
            SemanaCarrera("2026-W47", salidas = 6, km = 50.0),
            SemanaCarrera("2026-W48", salidas = 2, km = 12.0),
        )
        val chart = RunningCharts.weeks(weeks, currentWeek = "2026-W48")
        assertEquals(setOf(2), chart.partial)
        assertEquals(listOf("S46", "S47", "S48"), chart.xLabels)
        assertEquals("3 semanas", chart.summary.title)
        assertEquals(listOf("media 45 km", "máx. 50"), chart.summary.items.map { it.text })
        assertEquals("S48 · en curso", chart.readout(2).title)
        assertEquals(
            listOf("40 km", "5 salidas", "5:20 /km", "larga 16"),
            chart.readout(0).items.map(ReadoutItem::text),
        )
    }
}
