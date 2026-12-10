package coach.presentation

import coach.data.CargaCarrera
import coach.data.Componente
import coach.data.Intensidad
import coach.data.PayloadCodec
import coach.data.Predicciones
import coach.data.PrediccionGarmin
import coach.data.Preparacion
import coach.data.Progresion
import coach.data.Tiempo
import coach.data.Voto
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RunningPresentersTest {
    private val m = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().metricas
    private val r = requireNotNull(m.rendimiento)

    // ---------- presupuesto de 100 puntos ----------

    @Test
    fun budgetSplitsTheHundredPointsBySignal() {
        val b = requireNotNull(Presenters.budget(m.preparacion))
        assertEquals(listOf("HRV", "Sueño", "FC en reposo", "Carga", "Body battery", "Piernas"), b.parts.map { it.label })
        assertEquals(100, b.parts.sumOf { it.max })
        assertEquals(27, b.parts.sumOf { it.kept })          // la barra suma exactamente la nota
        val hrv = b.parts.first()
        assertEquals(0, hrv.kept)
        assertEquals("−25", hrv.value)
        assertEquals(Tone.BAD, hrv.tone)
        val bb = b.parts.first { it.key == "body_battery" }
        assertEquals("10/10", bb.value)
        assertEquals(Tone.GOOD, bb.tone)
    }

    @Test
    fun missingSignalsAppearAsPointsThatDoNotSubtract() {
        val prep = Preparacion(
            puntuacion = 95, componentes = listOf(
                Componente("hrv", 5, 25, "HRV"), Componente("sueno", 0, 20, "Sueño"),
            ),
        )
        val b = requireNotNull(Presenters.budget(prep))
        assertEquals("sin_dato", b.parts.last().key)
        assertEquals(55, b.parts.last().max)
        assertEquals(95, b.parts.sumOf { it.kept })
        assertEquals(Tone.WARN, b.parts.first().tone)        // resta parcial
    }

    @Test
    fun oldPayloadsWithoutComponentsHaveNoBudget() {
        assertNull(Presenters.budget(Preparacion(puntuacion = 80)))
    }

    // ---------- progresión (suma de votos) ----------

    @Test
    fun progressionExplainsTheVerdictAndWhatIsMissing() {
        val p = Presenters.progression(r)
        assertEquals("Estable", p.title)
        assertEquals(Tone.MUTED, p.tone)
        assertEquals("1 sube · 1 baja", p.summary)
        assertEquals(listOf("VO2max", "Eficiencia en rodaje"), p.votes.map { it.label })
        assertEquals(listOf(Trend.UP, Trend.DOWN), p.votes.map { it.trend })
        assertTrue(p.missing.single().contains("70 días"))   // forma física: historial corto (35 días)
    }

    @Test
    fun progressionVerdicts() {
        fun v(veredicto: String, votos: List<Int>) = Presenters.progression(
            r.copy(progresion = Progresion(veredicto, votos.sum(), votos.mapIndexed { i, x -> Voto(listOf("vo2max", "eficiencia", "forma_fisica")[i], x, "d") })),
        )
        assertEquals("Progresión clara" to Tone.GOOD, v("clara", listOf(1, 1, 0)).let { it.title to it.tone })
        assertEquals("Progresión ligera" to Tone.GOOD, v("ligera", listOf(1, 0, 0)).let { it.title to it.tone })
        assertEquals("A vigilar" to Tone.WARN, v("a_vigilar", listOf(-1, 0, 0)).let { it.title to it.tone })
        assertEquals("3 se mantienen", v("estable", listOf(0, 0, 0)).summary)
        val none = Presenters.progression(r.copy(progresion = Progresion()))
        assertEquals("Aún sin datos", none.title)
    }

    @Test
    fun noPerformanceBlockMeansNoData() {
        assertEquals("Aún sin datos", Presenters.progression(null).title)
    }

    // ---------- predicciones ----------

    @Test
    fun predictionsShowTimeAndGainVsNinetyDaysAgo() {
        val p = Presenters.predictions(r.predicciones)
        assertEquals(listOf("5 km", "10 km", "Media"), p.rows.map { it.distance })
        assertEquals("18:58", p.rows[0].time)            // 1138 s
        assertEquals("−0:44", p.rows[0].change)          // 1182 → 1138
        assertEquals(Tone.GOOD, p.rows[0].tone)
        assertEquals("1:27:01", p.rows[2].time)          // 5221 s
        assertTrue(p.note!!.contains("40 km"))
        assertNull(p.rows[0].garmin)
    }

    @Test
    fun garminPredictionsWhenAvailableAndSlowerIsWarn() {
        val p = Presenters.predictions(Predicciones(
            vdot = 50.0,
            tiempos = listOf(Tiempo("5K", 1250, 1200), Tiempo("42K", 12000, null)),
            garmin = PrediccionGarmin(fecha = "2026-12-06", t5k = 1230.0),
        ))
        assertEquals("+0:50", p.rows[0].change)
        assertEquals(Tone.WARN, p.rows[0].tone)
        assertEquals("20:30", p.rows[0].garmin)
        assertEquals("Maratón", p.rows[1].distance)
        assertEquals("3:20:00", p.rows[1].time)
        assertEquals("", p.rows[1].change)
        assertEquals("—", p.rows[1].garmin)
    }

    @Test
    fun clockFormat() {
        assertEquals("0:59", clock(59))
        assertEquals("1:00:00", clock(3600))
        assertEquals("59:59", clock(3599))
    }

    // ---------- carga ----------

    @Test
    fun loadStateFiguresAndReasons() {
        val l = Presenters.load(r.carga)
        assertEquals("Carga alta", l.title)
        assertEquals(Tone.WARN, l.tone)
        assertEquals(listOf("Forma física", "Fatiga", "Frescura"), l.figures.map { it.label })
        assertEquals(listOf("28,9", "55", "-15,1"), l.figures.map { it.value })
        assertEquals("1,29", l.acwr)
        assertEquals(1, l.reasons.size)
        assertEquals(42, l.series.size)
    }

    @Test
    fun loadStates() {
        val c = CargaCarrera()
        assertEquals("Sin datos" to Tone.MUTED, Presenters.load(c).let { it.title to it.tone })
        assertEquals("Carga en su punto" to Tone.GOOD, Presenters.load(c.copy(estado = "bien")).let { it.title to it.tone })
        assertEquals("Pico de carga" to Tone.BAD, Presenters.load(c.copy(estado = "pico")).let { it.title to it.tone })
        assertEquals("Semana de descarga" to Tone.MUTED, Presenters.load(c.copy(estado = "baja")).let { it.title to it.tone })
    }

    // ---------- intensidad ----------

    @Test
    fun intensitySplitAndModel() {
        val i = requireNotNull(Presenters.intensity(r.intensidad))
        assertEquals(listOf(90, 8, 2), i.parts.map { it.pct })
        assertEquals(listOf("Baja", "Umbral", "Alta"), i.parts.map { it.label })
        assertEquals("Piramidal", i.model)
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
        assertEquals("1,49", e.value)
        assertEquals("-16 % vs 4 semanas previas", e.change)
        assertEquals(Tone.WARN, e.tone)
        assertEquals("9 rodajes suaves · cadencia 162 ppm · ratio vertical 8,5 %", e.detail)
    }
}
