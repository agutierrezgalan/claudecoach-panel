package coach.feature.panel.strength

import coach.core.ui.Tone
import coach.data.panel.E1rm
import coach.data.panel.Fuerza
import coach.data.panel.SemanaFuerza
import coach.data.panel.Sesion
import kotlin.test.Test
import kotlin.test.assertEquals

class E1rmAndWeeksTest {
    private val fuerza = Fuerza(
        semanas = listOf(SemanaFuerza("2026-W46"), SemanaFuerza("2026-W47"), SemanaFuerza("2026-W48")),
        semanaCompleta = "2026-W47",
        e1rm = listOf(
            E1rm(
                ejercicio = "Press de ejemplo",
                reciente = 80.0,
                cambio = -2.5,
                ultima = Sesion("2026-11-24", kg = 66.0, reps = 6),
                porSemana = mapOf("2026-W46" to 82.0, "2026-W48" to 80.0),
            ),
            E1rm(ejercicio = "Remo de ejemplo"),
        ),
    )

    @Test
    fun eachExerciseShowsItsE1rmLastSessionAndChange() {
        val press = StrengthPresenter.e1rmRows(fuerza).first()
        assertEquals("e1RM 80 kg · últ. 66 kg × 6", press.summary)
        assertEquals(listOf(82.0, null, 80.0), press.weekly)
        assertEquals(Trend.DOWN, press.trend)
        assertEquals("2,5 %", press.change)
        assertEquals("cambio -2,5 %", press.changeLabel)
        assertEquals(Tone.WARN, press.changeTone)
        assertEquals("Semana S47", press.chart.readout(1).title)
        assertEquals("sin series", press.chart.readout(1).items.single().text)
        assertEquals("ahora 80 kg", press.chart.summary.items.single().text)
    }

    @Test
    fun withoutChangeThereIsNoTrend() {
        val remo = StrengthPresenter.e1rmRows(fuerza).last()
        assertEquals(null, remo.trend)
        assertEquals("—", remo.change)
        assertEquals("sin cambio calculable", remo.changeLabel)
        assertEquals("e1RM —", remo.summary)
    }

    @Test
    fun weekOptionsGoNewestFirstAndMarkTheCurrentOne() {
        assertEquals(
            listOf(WeekOption("2026-W48", "S48 (en curso)"), WeekOption("2026-W47", "S47"), WeekOption("2026-W46", "S46")),
            StrengthPresenter.weekOptions(fuerza, currentWeek = "2026-W48"),
        )
    }

    @Test
    fun theShownWeekIsTheChosenOneOrTheLastCompleteOne() {
        assertEquals("2026-W47", StrengthPresenter.shownWeek(fuerza, null))
        assertEquals("2026-W46", StrengthPresenter.shownWeek(fuerza, "2026-W46"))
        assertEquals("", StrengthPresenter.shownWeek(fuerza, "2025-W01"))
    }
}
