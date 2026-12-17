package coach.feature.panel.running

import coach.core.format.clock
import coach.core.ui.Tone
import coach.data.panel.Intensidad
import coach.data.panel.PayloadCodec
import coach.data.panel.Pico
import coach.data.panel.Picos
import coach.data.panel.Predicciones
import coach.data.panel.RitmoRodaje
import coach.data.panel.Tiempo
import coach.feature.panel.Presenters
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RunningPresentersTest {
    private val m = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().metricas
    private val r = requireNotNull(m.rendimiento)

    // ---------- ritmo de rodaje ----------

    @Test
    fun easyPaceShowsPaceHeartRateCapAndDanielsRange() {
        val v = requireNotNull(Presenters.easyPace(r.ritmoRodaje))
        assertEquals("5:40", v.pace) // 340 s/km
        assertEquals("FC media hasta 134 ppm, ritmo constante", v.hrCap)
        assertEquals("Zona suave de Daniels: 5:36-6:42 /km", v.range) // 336-402 s/km
        assertTrue(v.note.orEmpty().contains("entrenador"))
    }

    @Test
    fun easyPaceWithoutDataIsAbsent() {
        assertNull(Presenters.easyPace(RitmoRodaje()))
        val noRange = requireNotNull(Presenters.easyPace(RitmoRodaje(ritmo = 385, fcTecho = 148)))
        assertNull(noRange.range)
    }

    // ---------- picos de distancia ----------

    @Test
    fun spikesListEachLongRunAgainstTheLongestOfThirtyDays() {
        val s = Presenters.spikes(m.carrera.picos)
        assertEquals("Pico pequeño", s.title)
        assertEquals(Tone.WARN, s.tone)
        assertEquals("Tu carrera más larga de 30 días: 13 km. Hasta 14,3 km no es pico.", s.summary)
        val row = s.rows.single()
        assertEquals("24/11", row.date)
        assertEquals("13", row.km)
        assertEquals("+16 %", row.excess)
        assertEquals("Pico pequeño · tu más larga de 30 días era 11,2 km", row.label)
    }

    @Test
    fun theWorstSpikeSetsTheTitle() {
        val s = Presenters.spikes(
            Picos(
                20.0,
                22.0,
                listOf(
                    Pico("2026-12-01T07:00", 12.0, 10.0, 20, "pequeno"),
                    Pico("2026-12-03T07:00", 20.0, 12.0, 67, "moderado"),
                ),
            ),
        )
        assertEquals("Pico moderado" to Tone.BAD, s.title to s.tone)
    }

    @Test
    fun noSpikesIsGoodAndNoRunsIsExplained() {
        val calm = Presenters.spikes(Picos(10.0, 11.0, emptyList()))
        assertEquals("Sin picos esta semana" to Tone.GOOD, calm.title to calm.tone)
        assertEquals("Sin carreras en los últimos 30 días", Presenters.spikes(Picos()).summary)
    }

    // ---------- predicciones ----------

    @Test
    fun predictionsComeFromYourBestRealEffort() {
        val p = Presenters.predictions(r.predicciones)
        assertEquals(listOf("5 km", "10 km", "Media"), p.rows.map { it.distance })
        assertEquals(listOf("23:00", "47:42", "1:45:46"), p.rows.map { it.time })
        assertEquals("", p.rows[0].change) // sin esfuerzo hace 90 días
        assertEquals("Salen de tu tramo de 5 km en 23:00 del 26/11 (VDOT 42,3)", p.source)
        assertTrue(p.note.orEmpty().contains("Sin maratón"))
    }

    @Test
    fun predictionChangeVsNinetyDaysAgo() {
        val p = Presenters.predictions(Predicciones(vdot = 50.0, tiempos = listOf(Tiempo("5K", 1250, 1200), Tiempo("10K", 2500, 2600))))
        assertEquals("+0:50" to Tone.WARN, p.rows[0].change to p.rows[0].tone)
        assertEquals("−1:40" to Tone.GOOD, p.rows[1].change to p.rows[1].tone)
        assertNull(p.source)
    }

    @Test
    fun clockFormat() {
        assertEquals("0:59", clock(59))
        assertEquals("1:00:00", clock(3600))
        assertEquals("59:59", clock(3599))
    }

    // ---------- intensidad ----------

    @Test
    fun intensitySplit() {
        val i = requireNotNull(Presenters.intensity(r.intensidad))
        assertEquals(listOf(90, 8, 2), i.parts.map { it.pct })
        assertEquals(listOf("Baja", "Umbral", "Alta"), i.parts.map { it.label })
        assertEquals("90 % suave", i.headline)
        assertTrue(i.detail.contains("618 min"))
        assertNull(Presenters.intensity(Intensidad()))
    }

    // ---------- VO2max y eficiencia ----------

    @Test
    fun vo2maxFigures() {
        val v = Presenters.vo2(r.vo2max)
        assertEquals("53", v.value)
        assertEquals("+0,7 en 4 semanas · +2,3 en 90 días", v.detail)
        assertEquals(Tone.GOOD, v.tone)
    }

    @Test
    fun efficiencyFigures() {
        val e = Presenters.efficiency(r.eficiencia)
        assertEquals("1,58", e.value)
        assertEquals("-11,2 % vs 4 semanas previas", e.change)
        assertEquals(Tone.WARN, e.tone)
        assertEquals("9 rodajes suaves · cadencia 162 ppm · ratio vertical 8,5 %", e.detail)
    }
}
