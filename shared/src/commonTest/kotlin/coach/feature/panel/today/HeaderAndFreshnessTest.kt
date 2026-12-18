package coach.feature.panel.today

import coach.core.ui.FakeDateLabels
import coach.data.panel.Estado
import kotlin.test.Test
import kotlin.test.assertEquals

class HeaderAndFreshnessTest {
    @Test
    fun headerSaysTheDayTheWeekAndEachSource() {
        val header = TodayPresenter.header(
            "2026-11-26",
            "2026-W08",
            mapOf("garmin" to Estado(ok = true, ultimaOk = "2026-11-26T07:30"), "hevy" to Estado(ok = false, ultimaOk = null)),
            FakeDateLabels,
        )
        assertEquals("día 2026-11-26 · S08", header.subtitle)
        assertEquals("8", header.weekNumber)
        assertEquals(
            listOf(
                SyncSource("Garmin", true, "Garmin sincronizado", "Garmin: última sincronización 2026-11-26T07:30"),
                SyncSource("Hevy", false, "Hevy sin sincronizar", "Hevy: falló (último OK nunca)"),
            ),
            header.sources,
        )
    }

    @Test
    fun aSourceWithoutStatusSaysSo() {
        val header = TodayPresenter.header("2026-11-26", "2026-W48", emptyMap(), FakeDateLabels)
        assertEquals("Garmin: sin datos", header.sources.first().title)
    }

    @Test
    fun freshnessNamesEachSourceAndItsDate() {
        val rows = TodayPresenter.freshness(mapOf("garmin_ultimo_hrv" to "2026-11-25", "otra_fuente" to null), FakeDateLabels)
        assertEquals(listOf(FreshnessRow("Último HRV", "día 2026-11-25"), FreshnessRow("otra_fuente", "—")), rows)
    }
}
