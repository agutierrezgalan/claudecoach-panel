package coach.feature.panel.strength

import coach.core.format.grouped
import coach.core.ui.Tone
import coach.data.panel.PayloadCodec
import coach.feature.panel.Presenters
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReviewPresentersTest {
    private val revs = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().revisiones

    @Test
    fun decodesReviewsFromTheContract() {
        assertEquals(listOf("2026-W47", "2026-W46"), revs.map { it.semana })
        assertEquals(3, revs[0].sesiones.hechas)
        assertEquals(2, revs[0].cambios.size)
        assertEquals(19850, revs[0].tonelajePrevKg)
        assertNull(revs[1].tonelajePrevKg)
        assertEquals(true, revs[1].descarga)
    }

    @Test
    fun mapsTheLatestReviewToItsView() {
        val v = Presenters.latestReview(revs.reversed()) ?: error("sin revisión")
        assertEquals("S47 · 16/11–22/11", v.week)
        assertEquals("Buena semana pese a faltar la pierna", v.title)
        assertEquals(Tone.WARN, v.tone)
        assertEquals("Ojo", v.toneLabel)
        assertEquals(listOf("Sesiones" to "3/4", "Series" to "68", "Tonelaje (kg)" to "18.240"), v.figures)
        assertEquals("−8 % de tonelaje frente a la semana anterior", v.tonnageChange)
        assertEquals(2, v.records.size)
        assertEquals(2, v.good.size)
        assertEquals(
            ChangeView(
                "Jalón de ejemplo",
                "3×59 → 66 + 2×59",
                "Llegas al tope del rango en todas las series: serie top con el escalón nuevo",
            ),
            v.changes[0],
        )
        assertEquals(listOf("Recupera la sesión de pierna sin juntarla con la pista"), v.focus)
        assertNull(v.nextWeek)
    }

    @Test
    fun aDeloadReviewSaysSoAndAFirstWeekHasNoComparison() {
        val v = Presenters.review(revs[1])
        assertEquals(Tone.GOOD, v.tone)
        assertEquals("La semana que viene es de descarga", v.nextWeek)
        assertNull(v.tonnageChange)
        assertEquals(emptyList(), v.changes)
    }

    @Test
    fun tonnageChangeIsSignedAndRounded() {
        val base = revs[0]
        assertEquals(
            "+5 % de tonelaje frente a la semana anterior",
            Presenters.review(base.copy(tonelajeKg = 21000, tonelajePrevKg = 20000)).tonnageChange,
        )
        assertEquals(
            "Mismo tonelaje que la semana anterior",
            Presenters.review(base.copy(tonelajeKg = 20040, tonelajePrevKg = 20000)).tonnageChange,
        )
        assertNull(Presenters.review(base.copy(tonelajePrevKg = 0)).tonnageChange)
    }

    @Test
    fun noReviewsMeansNoCard() {
        assertNull(Presenters.latestReview(emptyList()))
    }

    @Test
    fun groupsThousandsFromFiveDigits() {
        assertEquals("9500", 9500.grouped())
        assertEquals("24.457", 24457.grouped())
        assertEquals("1.234.567", 1234567.grouped())
        assertEquals("0", 0.grouped())
    }
}
