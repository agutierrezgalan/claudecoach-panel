package coach.feature.panel

import coach.core.ui.Tone
import coach.data.panel.Nivel
import coach.data.panel.PayloadCodec
import coach.feature.panel.strength.MuscleStatus
import coach.feature.panel.today.SignalState
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PresentersTest {
    private val m = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().metricas

    @Test
    fun readinessIsATrafficLightWithEachSignal() {
        val r = Presenters.readiness(m.preparacion)
        assertEquals(Nivel.ROJO, r.nivel)
        assertEquals("Rojo", r.word)
        assertEquals("Toca recuperar", r.title)
        assertTrue(r.advice.startsWith("HRV baja y otra señal lo confirma"))
        assertEquals(listOf("HRV", "Sueño", "FC en reposo"), r.signals.map { it.label })
        assertTrue(r.signals.all { it.state == SignalState.ALERT })
        assertTrue(r.signals[1].detail.startsWith("Sueño 3 últimas noches"))
        assertTrue(r.notices.single().startsWith("Pierna en las últimas 48 h"))
    }

    @Test
    fun missingSignalsAreShownAsWithoutData() {
        val p = m.preparacion
        val r = Presenters.readiness(p.copy(nivel = Nivel.VERDE, senales = p.senales.take(1).map { it.copy(estado = "ok") }))
        assertEquals(listOf(SignalState.OK, SignalState.MISSING, SignalState.MISSING), r.signals.map { it.state })
        assertEquals("Verde", r.word)
    }

    @Test
    fun readinessWithoutDataIsNeutral() {
        val r = Presenters.readiness(m.preparacion.copy(nivel = null, motivos = emptyList(), datosSuficientes = false, consejo = null))
        assertEquals(null, r.nivel)
        assertEquals("—", r.word)
        assertEquals("Sin datos suficientes", r.title)
        assertTrue(r.advice.contains("al menos dos"))
    }

    @Test
    fun everyLevelHasWordAndTitle() {
        for (n in Nivel.entries) {
            val r = Presenters.readiness(m.preparacion.copy(nivel = n))
            assertTrue(r.word.isNotBlank() && r.title.isNotBlank() && r.advice.isNotBlank(), "$n")
        }
    }

    @Test
    fun volumeAlertsAreGroupedPerStatus() {
        val alerts = Presenters.alerts(m)
        val volume = alerts.filter { it.text.startsWith("Volumen") }
        assertEquals(1, volume.size)
        assertEquals(
            "Volumen bajo en S47: Pecho, Espalda, Hombro lat., Hombro post., Bíceps, Tríceps, Cuádriceps, Glúteos, Core",
            volume.single().text,
        )
        assertTrue(alerts.none { it.text.contains(" series en 2026-W") })
        assertTrue(alerts.none { it.text.startsWith("Preparación") }) // ya están en el semáforo
        assertEquals(Tone.WARN, alerts.first { it.text.startsWith("Pico de distancia") }.tone)
    }

    @Test
    fun muscleRowsComparedWithTargets() {
        val rows = Presenters.muscles(m, week = "2026-W47")
        val pecho = rows.first { it.key == "pecho" }
        assertEquals(6.0, pecho.sets)
        assertEquals(MuscleStatus.LOW, pecho.status)
        assertEquals(MuscleStatus.LOW, rows.first { it.key == "biceps" }.status) // 9 frente a 10-20
        assertEquals(MuscleStatus.OK, rows.first { it.key == "isquios" }.status)
        assertTrue(rows.none { it.sets == 0.0 && (it.targetLow ?: 0.0) == 0.0 })
    }

    @Test
    fun e1rmChangeTones() {
        assertEquals(Tone.GOOD, Presenters.changeTone(3.7))
        assertEquals(Tone.WARN, Presenters.changeTone(-2.0))
        assertEquals(Tone.BAD, Presenters.changeTone(-5.0))
        assertEquals(Tone.MUTED, Presenters.changeTone(null))
    }
}
