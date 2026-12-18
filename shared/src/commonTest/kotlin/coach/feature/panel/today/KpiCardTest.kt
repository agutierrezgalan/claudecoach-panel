package coach.feature.panel.today

import coach.core.ui.Tone
import kotlin.test.Test
import kotlin.test.assertEquals

class KpiCardTest {
    private val card = KpiCard("hrv", "HRV", "52", "ms", "Normal", Tone.GOOD, "Media de 7 días", spark = emptyList())

    @Test
    fun aScreenReaderHearsLabelFigureStateAndCaption() {
        assertEquals("HRV. 52 ms. Normal. Media de 7 días", card.ariaLabel)
    }

    @Test
    fun withoutAStateItIsSkipped() {
        assertEquals("HRV. 52 ms. Media de 7 días", card.copy(state = null).ariaLabel)
    }
}
