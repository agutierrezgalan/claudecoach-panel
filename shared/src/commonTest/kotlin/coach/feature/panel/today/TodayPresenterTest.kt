package coach.feature.panel.today

import coach.core.ui.Tone
import coach.data.panel.Nivel
import coach.data.panel.PayloadCodec
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TodayPresenterTest {
    private val p = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok()

    private val m = p.metricas

    @Test
    fun readinessIsATrafficLightWithEachSignal() {
        val r = TodayPresenter.readiness(m.preparacion)
        assertEquals(Nivel.ROJO, r.nivel)
        assertEquals("Rojo", r.word)
        assertEquals("Toca recuperar", r.title)
        assertTrue(r.advice.startsWith("HRV baja y otra señal lo confirma"))
        assertEquals(listOf("HRV", "Sueño", "FC en reposo"), r.signals.map { it.label })
        assertTrue(r.signals.all { it.state == SignalState.ALERT })
        assertTrue(r.signals[1].detail.startsWith("Sueño 3 últimas noches"))
        assertTrue(r.notices.single().startsWith("Pierna en las últimas 48 h"))
    }

    @Test
    fun missingSignalsAreShownAsWithoutData() {
        val p = m.preparacion
        val r = TodayPresenter.readiness(p.copy(nivel = Nivel.VERDE, senales = p.senales.take(1).map { it.copy(estado = "ok") }))
        assertEquals(listOf(SignalState.OK, SignalState.MISSING, SignalState.MISSING), r.signals.map { it.state })
        assertEquals("Verde", r.word)
    }

    @Test
    fun readinessWithoutDataIsNeutral() {
        val r = TodayPresenter.readiness(m.preparacion.copy(nivel = null, motivos = emptyList(), datosSuficientes = false, consejo = null))
        assertEquals(null, r.nivel)
        assertEquals("—", r.word)
        assertEquals("Sin datos suficientes", r.title)
        assertTrue(r.advice.contains("al menos dos"))
    }

    @Test
    fun everyLevelHasWordAndTitle() {
        for (n in Nivel.entries) {
            val r = TodayPresenter.readiness(m.preparacion.copy(nivel = n))
            assertTrue(r.word.isNotBlank() && r.title.isNotBlank() && r.advice.isNotBlank(), "$n")
        }
    }

    @Test
    fun volumeAlertsAreGroupedPerStatus() {
        val alerts = TodayPresenter.alerts(m)
        val volume = alerts.filter { it.text.startsWith("Volumen") }
        assertEquals(1, volume.size)
        assertEquals(
            "Volumen bajo en S47: Pecho, Espalda, Hombro lat., Hombro post., Bíceps, Tríceps, Cuádriceps, Glúteos, Core",
            volume.single().text,
        )
        assertTrue(alerts.none { it.text.contains(" series en 2026-W") })
        assertTrue(alerts.none { it.text.startsWith("Preparación") }) // ya están en el semáforo
        assertEquals(Tone.WARN, alerts.first { it.text.startsWith("Pico de distancia") }.tone)
    }

    @Test
    fun eachReadinessSignalIsACardWithItsTrend() {
        val cards = TodayPresenter.signalCards(m, p.diario)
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
        val cards = TodayPresenter.signalCards(m.copy(preparacion = prep), p.diario)
        assertEquals("Sin datos", cards[1].state)
        assertEquals(Tone.MUTED, cards[1].tone)
    }

    @Test
    fun weekTilesSummariseTrainingBodyAndEnergy() {
        val tiles = TodayPresenter.weekTiles(m, p.diario)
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
        assertNull(TodayPresenter.weekTiles(m.copy(energia = null), p.diario).firstOrNull { it.key == "kcal" })
    }
}
