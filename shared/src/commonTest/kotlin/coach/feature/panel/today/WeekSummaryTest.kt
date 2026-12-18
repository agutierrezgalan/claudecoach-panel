package coach.feature.panel.today

import coach.core.ui.Tone
import coach.data.panel.PayloadCodec
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeekSummaryTest {
    private val payload = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok()

    @Test
    fun weekTilesSummariseTrainingBodyAndEnergy() {
        val tiles = WeekSummary.tiles(payload.metricas, payload.diario)
        assertEquals(listOf("km", "series", "peso", "kcal"), tiles.map { it.key })
        val km = tiles[0]
        assertEquals("21", km.value)
        assertEquals("km", km.unit)
        assertEquals("2 salidas · S47: 34,8 km", km.caption)
        assertEquals(8, km.spark.size)
        assertTrue(km.isBars)
        val series = tiles[1]
        assertEquals("48", series.value)
        assertEquals("3 sesiones · S47: 48", series.caption)
        val peso = tiles[2]
        assertEquals("78,5", peso.value)
        assertEquals("kg · media 7 días", peso.unit)
        assertEquals("+0,11 kg/sem · fuera de rango", peso.caption)
        assertEquals(Tone.WARN, peso.tone)
        val kcal = tiles[3]
        assertEquals("2445", kcal.value)
        assertEquals("kcal/día · 7 días", kcal.unit)
        assertEquals("Plan 1547", kcal.caption)
    }

    @Test
    fun noEnergyMeansNoEnergyTile() {
        assertNull(WeekSummary.tiles(payload.metricas.copy(energia = null), payload.diario).firstOrNull { it.key == "kcal" })
    }
}
