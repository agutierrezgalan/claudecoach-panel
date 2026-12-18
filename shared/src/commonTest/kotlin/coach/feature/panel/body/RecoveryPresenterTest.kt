package coach.feature.panel.body

import coach.core.ui.FakeDateLabels
import coach.data.panel.Dia
import kotlin.test.Test
import kotlin.test.assertEquals

class RecoveryPresenterTest {
    private val days = (1..30).map { day ->
        Dia(
            d = "2026-11-" + day.toString().padStart(2, '0'),
            sueno = 7.5,
            hrv = 50.0,
            hrvLo = 45.0,
            hrvHi = 55.0,
            fcr = 48.0,
            peso = 80.25,
            km = if (day % 2 == 0) 8.0 else null,
            gym = if (day % 3 == 0) 1 else 0,
        )
    }

    @Test
    fun chartsShowTheChosenDaysAndTheTableAllOfThemNewestFirst() {
        val v = RecoveryPresenter.recovery(days, shownDays = 14, sleepTarget = 7.0, FakeDateLabels)
        assertEquals(14, v.hrv.size)
        assertEquals("11-17", v.weight.xLabels.first())
        assertEquals(30, v.table.size)
        assertEquals(DailyRow("11-30", "7 h 30 min", "50", "48", "80,25", "8", "sí"), v.table.first())
        assertEquals("", v.table[1].gym)
        assertEquals("—", v.table[1].km)
    }

    @Test
    fun sleepIsReadInHoursAndMinutesAgainstItsTarget() {
        val sleep = RecoveryPresenter.recovery(days, shownDays = 28, sleepTarget = 7.0, FakeDateLabels).sleep
        assertEquals("objetivo 7 h", sleep.reference?.label)
        assertEquals("7 h 30 min", sleep.readout(0).items.first().text)
    }
}
