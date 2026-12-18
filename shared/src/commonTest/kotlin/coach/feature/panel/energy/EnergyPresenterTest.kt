package coach.feature.panel.energy

import coach.core.ui.FakeDateLabels
import coach.data.panel.DiaEnergia
import coach.data.panel.Energia
import coach.data.panel.MediaEnergia
import coach.data.panel.PayloadCodec
import coach.data.panel.SesionEnergia
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EnergyPresenterTest {
    private val e = assertNotNull(PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().metricas.energia)

    @Test
    fun decodesTheDailyEnergyFromTheContract() {
        assertEquals(14, e.dias.size)
        assertEquals(2554.0, e.ayer?.total)
        assertEquals(229.0, e.ayer?.gym)
        assertTrue(e.hoy?.parcial == true)
        assertEquals(7, e.media7d.dias)
        assertEquals(78.6, e.peso?.kg)
    }

    @Test
    fun todayIsSoFarWithItsBreakdown() {
        val v = assertNotNull(EnergyPresenter.energy(e, FakeDateLabels))
        assertEquals("2300", v.today)
        assertEquals("Hasta ahora · Garmin 2300", v.todaySub)
        val ayer = v.rows[0]
        assertEquals("Ayer", ayer.label)
        assertEquals("2554", ayer.value)
        assertEquals("Garmin 2325 + gimnasio 229 · plan 1400", ayer.sub)
        val media = v.rows[1]
        assertEquals("Media 7 días", media.label)
        assertEquals("2445", media.value)
        assertEquals("Plan 1547 · si comes lo del plan, déficit de ~897 kcal/día", media.sub)
        assertTrue(v.note.contains("MET 3,5 × 78,6 kg"))
        assertTrue(v.note.contains("nutricionista"))
    }

    @Test
    fun theChartStacksGarminAndTheGymAndMarksToday() {
        val days = EnergyPresenter.days(e)
        assertEquals(14, days.size)
        val ayer = days[12]
        assertEquals(listOf(2325.0, 229.0), ayer.parts)
        assertEquals(1400.0, ayer.plan)
        assertEquals("2026-11-25", ayer.date)
        assertEquals(false, ayer.isPartial)
        assertEquals(
            listOf(
                "Total 2554 kcal",
                "Garmin 2325 (reposo 1700 + activas 625)",
                "Gimnasio sin reloj +229",
                "Plan 1400",
            ),
            ayer.tip,
        )
        assertTrue(days.last().isPartial)
        val chart = assertNotNull(EnergyPresenter.energy(e, FakeDateLabels)).chart
        assertEquals(setOf(13), chart.partial)
        assertEquals("día 2026-11-25", chart.readouts[12].title)
        assertEquals(ayer.tip, chart.readouts[12].items.map { it.text })
    }

    @Test
    fun sessionsSayWhetherTheWatchAlreadyCountedThem() {
        val e2 = Energia(
            hoy = DiaEnergia("2026-12-07", garmin = 1500.0, gym = 307.0, total = 1807.0, parcial = true),
            sesiones = listOf(
                SesionEnergia("2026-12-05T10:48", "Torso C", 68.0, 0.0, reloj = true),
                SesionEnergia("2026-12-07T16:46", "Torso A", 92.0, 307.0, reloj = false),
            ),
        )
        val v = assertNotNull(EnergyPresenter.energy(e2, FakeDateLabels))
        assertEquals("Hasta ahora · Garmin 1500 + gimnasio 307", v.todaySub)
        assertEquals(listOf("Torso A", "Torso C"), v.sessions.map { it.title })
        assertEquals("07/12 · 92 min", v.sessions[0].sub)
        assertEquals("+307", v.sessions[0].value)
        assertEquals("Ya en Garmin", v.sessions[1].value)
    }

    @Test
    fun balanceWordingAndMissingData() {
        fun sub(b: Double?) = assertNotNull(
            EnergyPresenter.energy(
                Energia(hoy = DiaEnergia("d", total = 1.0), media7d = MediaEnergia(3, 2000.0, 2100.0, b)),
                FakeDateLabels,
            ),
        ).rows[1].sub
        assertEquals("Plan 2100 · si comes lo del plan, superávit de ~100 kcal/día", sub(-100.0))
        assertEquals("Plan 2100 · en línea con el plan", sub(-30.0))
        assertNull(EnergyPresenter.energy(Energia(), FakeDateLabels))
        assertNull(EnergyPresenter.energy(Energia(dias = listOf(DiaEnergia("2026-12-07"))), FakeDateLabels))
    }
}
