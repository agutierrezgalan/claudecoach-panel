package coach.presentation

import coach.data.PayloadCodec
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DashboardPresentersTest {
    private val p = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok()
    private val m = p.metricas

    @Test
    fun eachReadinessSignalIsACardWithItsTrend() {
        val cards = Presenters.signalCards(m, p.diario)
        assertEquals(listOf("hrv", "sueno", "fc_reposo"), cards.map { it.key })
        val hrv = cards[0]
        assertEquals("HRV", hrv.label)
        assertEquals("50", hrv.value)
        assertEquals("ms · media 7 noches", hrv.unit)
        assertEquals("Fuera de tu normalidad", hrv.state)
        assertEquals(Tone.WARN, hrv.tone)
        assertEquals("Tu rango base 56-70 ms", hrv.caption)
        assertEquals(14, hrv.spark.size)
        assertEquals(50.0, hrv.spark.last())
        assertEquals(56.0 to 70.0, hrv.band)
        val sleep = cards[1]
        assertEquals("6:37", sleep.value)
        assertEquals("h · media 7 noches", sleep.unit)
        assertEquals(7.0, sleep.reference)
        assertEquals("6 noches por debajo de 7 h · 28 días: 7 h 17 min", sleep.caption)
        val rhr = cards[2]
        assertEquals("52", rhr.value)
        assertEquals("ppm · media 7 días", rhr.unit)
        assertEquals("28 días: 48,3 ppm", rhr.caption)
    }

    @Test
    fun aSignalWithoutDataIsMuted() {
        val prep = m.preparacion.copy(senales = m.preparacion.senales.filter { it.senal != "sueno" })
        val cards = Presenters.signalCards(m.copy(preparacion = prep), p.diario)
        assertEquals("Sin datos", cards[1].state)
        assertEquals(Tone.MUTED, cards[1].tone)
    }

    @Test
    fun weekTilesSummariseTrainingBodyAndEnergy() {
        val tiles = Presenters.weekTiles(m, p.diario)
        assertEquals(listOf("km", "series", "peso", "kcal"), tiles.map { it.key })
        val km = tiles[0]
        assertEquals("21", km.value)
        assertEquals("km", km.unit)
        assertEquals("2 salidas · S47: 34,8 km", km.caption)
        assertEquals(8, km.spark.size)
        assertTrue(km.bars)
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
    fun recoveryWindowKeepsTheLastDays() {
        val w = Presenters.lastDays(p.diario, 14)
        assertEquals(14, w.size)
        assertEquals("2026-11-26", w.last().d)
        assertEquals(56, Presenters.lastDays(p.diario, 90).size)
    }

    @Test
    fun noEnergyMeansNoEnergyTile() {
        assertNull(Presenters.weekTiles(m.copy(energia = null), p.diario).firstOrNull { it.key == "kcal" })
    }
}
