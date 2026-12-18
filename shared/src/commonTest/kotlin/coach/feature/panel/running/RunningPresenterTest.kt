package coach.feature.panel.running

import coach.core.ui.Tone
import coach.data.panel.Intensidad
import coach.data.panel.PayloadCodec
import coach.data.panel.Pico
import coach.data.panel.Picos
import coach.data.panel.Predicciones
import coach.data.panel.RitmoRodaje
import coach.data.panel.Tiempo
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RunningPresenterTest {
    private val m = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().metricas

    private val r = requireNotNull(m.rendimiento)

    @Test
    fun easyPaceShowsPaceHeartRateCapAndDanielsRange() {
        val v = requireNotNull(RunningPresenter.easyPace(r.ritmoRodaje))
        assertEquals("5:40", v.pace) // 340 s/km
        assertEquals("FC media hasta 134 ppm, ritmo constante", v.hrCap)
        assertEquals("Zona suave de Daniels: 5:36-6:42 /km", v.range) // 336-402 s/km
        assertTrue(v.note.orEmpty().contains("entrenador"))
    }

    @Test
    fun easyPaceWithoutDataIsAbsent() {
        assertNull(RunningPresenter.easyPace(RitmoRodaje()))
        val noRange = requireNotNull(RunningPresenter.easyPace(RitmoRodaje(ritmo = 385, fcTecho = 148)))
        assertNull(noRange.range)
    }

    @Test
    fun spikesListEachLongRunAgainstTheLongestOfThirtyDays() {
        val s = RunningPresenter.spikes(m.carrera.picos)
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
        val s = RunningPresenter.spikes(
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
        val calm = RunningPresenter.spikes(Picos(10.0, 11.0, emptyList()))
        assertEquals("Sin picos esta semana" to Tone.GOOD, calm.title to calm.tone)
        assertEquals("Sin carreras en los últimos 30 días", RunningPresenter.spikes(Picos()).summary)
    }

    @Test
    fun predictionsComeFromYourBestRealEffort() {
        val p = RunningPresenter.predictions(r.predicciones)
        assertEquals(listOf("5 km", "10 km", "Media"), p.rows.map { it.distance })
        assertEquals(listOf("23:00", "47:42", "1:45:46"), p.rows.map { it.time })
        assertEquals("", p.rows[0].change) // sin esfuerzo hace 90 días
        assertEquals("Salen de tu tramo de 5 km en 23:00 del 26/11 (VDOT 42,3)", p.source)
        assertTrue(p.note.orEmpty().contains("Sin maratón"))
    }

    @Test
    fun predictionChangeVsNinetyDaysAgo() {
        val p = RunningPresenter.predictions(
            Predicciones(vdot = 50.0, tiempos = listOf(Tiempo("5K", 1250, 1200), Tiempo("10K", 2500, 2600))),
        )
        assertEquals("+0:50" to Tone.WARN, p.rows[0].change to p.rows[0].tone)
        assertEquals("−1:40" to Tone.GOOD, p.rows[1].change to p.rows[1].tone)
        assertNull(p.source)
    }

    @Test
    fun intensitySplit() {
        val i = requireNotNull(RunningPresenter.intensity(r.intensidad))
        assertEquals(listOf(90, 8, 2), i.parts.map { it.pct })
        assertEquals(listOf("Baja", "Umbral", "Alta"), i.parts.map { it.label })
        assertEquals("90 % suave", i.headline)
        assertTrue(i.detail.contains("618 min"))
        assertNull(RunningPresenter.intensity(Intensidad()))
    }

    @Test
    fun vo2maxFigures() {
        val v = RunningPresenter.vo2(r.vo2max)
        assertEquals("53", v.value)
        assertEquals("+0,7 en 4 semanas · +2,3 en 90 días", v.detail)
        assertEquals(Tone.GOOD, v.tone)
    }

    @Test
    fun efficiencyFigures() {
        val e = RunningPresenter.efficiency(r.eficiencia)
        assertEquals("1,58", e.value)
        assertEquals("-11,2 % vs 4 semanas previas", e.change)
        assertEquals(Tone.WARN, e.tone)
        assertEquals("9 rodajes suaves · cadencia 162 ppm · ratio vertical 8,5 %", e.detail)
    }

    @Test
    fun trackDaysOnlyWhenThereAreSessions() {
        assertNull(RunningPresenter.trackDays(m.carrera.diasPista))
        val p = coach.data.panel.DiasPista(dias = listOf("mar", "jue"), horaMedia = "18:55", sesiones = 6, ultima = "2026-10-27")
        assertEquals("Pista con tu entrenador: mar y jue (~18:55) · última 27/10", RunningPresenter.trackDays(p))
    }
}
