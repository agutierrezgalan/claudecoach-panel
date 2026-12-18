package coach.feature.panel

import coach.core.ui.FakeDateLabels
import coach.data.panel.PayloadCodec
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DashboardPresenterTest {
    private val payload = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok()
    private val presenter = DashboardPresenter(FakeDateLabels)

    @Test
    fun theStrengthTabShowsTheLastCompleteWeekUntilAnotherIsChosen() {
        val fuerza = payload.metricas.fuerza
        assertEquals(fuerza.semanaCompleta, presenter.present(payload, null, 28).strength.shownWeek)
        val first = fuerza.semanas.first().semana
        assertEquals(first, presenter.present(payload, first, 28).strength.shownWeek)
    }

    @Test
    fun theRecoveryRangeOnlyChangesTheBodyCharts() {
        val month = presenter.present(payload, null, 28)
        val fortnight = presenter.present(payload, null, 14)
        assertTrue(fortnight.body.recovery.hrv.size <= 14)
        assertEquals(month.copy(body = fortnight.body), fortnight)
    }
}
