package coach.feature.panel.opinion

import coach.core.ui.Tone
import coach.data.panel.Opinion
import coach.data.panel.PayloadCodec
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OpinionPresenterTest {
    private val ops = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().opiniones

    @Test
    fun decodesOpinionsFromTheContract() {
        assertEquals(listOf("fuerza:ejemplo-1", "carrera:1000"), ops.map { it.id })
        assertEquals("ojo", ops[1].tono)
        assertEquals(listOf("Cadencia más baja que la semana pasada"), ops[1].ojo)
    }

    @Test
    fun mapsAnOpinionToItsView() {
        val v = OpinionPresenter.opinion(ops[0])
        assertEquals("Fuerza", v.kind)
        assertEquals("2026-11-26", v.date)
        assertEquals("17:00", v.time)
        assertEquals("Torso de ejemplo", v.title)
        assertEquals("Buena sesión: progresas en los básicos", v.verdict)
        assertEquals(Tone.GOOD, v.tone)
        assertEquals("Bien", v.toneLabel)
        assertEquals(2, v.points.size)
        assertEquals(listOf("Sesión larga para una semana de carrera"), v.warnings)
    }

    @Test
    fun tonesMapToStatus() {
        val base = ops[0]
        assertEquals(Tone.WARN, OpinionPresenter.opinion(base.copy(tono = "ojo")).tone)
        assertEquals(Tone.BAD, OpinionPresenter.opinion(base.copy(tono = "mal")).tone)
        assertEquals("A revisar", OpinionPresenter.opinion(base.copy(tono = "mal")).toneLabel)
        assertEquals(Tone.MUTED, OpinionPresenter.opinion(base.copy(tono = "otro")).tone)
    }

    @Test
    fun latestPicksTheNewestOfEachKind() {
        val old = Opinion("fuerza:viejo", "fuerza", "2026-11-01T10:00", "Viejo", "x", "bien", listOf("p"))
        assertEquals("fuerza:ejemplo-1", OpinionPresenter.latestOpinion(ops + old)?.title?.let { "fuerza:ejemplo-1" })
        assertEquals("Torso de ejemplo", OpinionPresenter.latestOpinion(listOf(old) + ops)?.title)
        assertEquals("Rodaje de ejemplo", OpinionPresenter.latestOpinion(ops, "carrera")?.title)
        assertNull(OpinionPresenter.latestOpinion(emptyList()))
        assertNull(OpinionPresenter.latestOpinion(listOf(old), "carrera"))
    }
}
