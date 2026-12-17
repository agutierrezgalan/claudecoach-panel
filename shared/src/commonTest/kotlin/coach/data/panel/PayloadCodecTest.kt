package coach.data.panel

import coach.data.LoadError
import coach.err
import coach.fixtures.ContractFixtures
import coach.ok
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PayloadCodecTest {
    @Test
    fun decodesThePythonContractFixture() {
        val p = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok()
        assertEquals(3, p.schemaVersion)
        assertEquals("2026-11-26", p.metricas.fecha)
        assertEquals(56, p.diario.size)
        val prep = p.metricas.preparacion
        assertEquals(Nivel.ROJO, prep.nivel)
        assertEquals(3, prep.version)
        assertEquals(listOf("hrv", "sueno", "fc_reposo"), prep.senales.map { it.senal })
        assertEquals(listOf("hrv", "sueno", "fc_reposo"), prep.motivos.map { it.senal })
        assertEquals(listOf("piernas"), prep.avisos.map { it.senal })
        assertTrue(prep.consejo.orEmpty().contains("entrenador"))
        assertEquals(7.0, p.metricas.umbrales.suenoObjetivo)
        assertTrue(p.metricas.fuerza.e1rm.isNotEmpty())
        assertEquals(false, p.estado.getValue("hevy").ok)
    }

    @Test
    fun decodesDistanceSpikes() {
        val picos = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().metricas.carrera.picos
        assertEquals(13.0, picos.referenciaKm)
        assertEquals(14.3, picos.limiteKm)
        assertEquals(listOf(16), picos.sesiones.map { it.excesoPct })
        assertEquals("pequeno", picos.sesiones.single().nivel)
    }

    @Test
    fun decodesRunningPerformance() {
        val r = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().metricas.rendimiento
        requireNotNull(r)
        assertEquals(90, r.intensidad.bajaPct)
        assertEquals(53.0, r.vo2max.actual)
        assertTrue(r.vo2max.serie.isNotEmpty())
        assertEquals(-11.2, r.eficiencia.cambioPct)
        assertEquals(listOf("5K", "10K", "21K"), r.predicciones.tiempos.map { it.distancia })
        assertEquals(1380, r.predicciones.tiempos[0].segundos)
        assertEquals(Esfuerzo("2026-11-26", "5K", 1380), r.predicciones.esfuerzo)
        assertEquals(42.3, r.predicciones.vdot)
        assertEquals(listOf(336, 402), r.ritmoRodaje.rango)
        assertEquals(134, r.ritmoRodaje.fcTecho)
        assertEquals(340, r.ritmoRodaje.ritmo)
    }

    @Test
    fun payloadsWithoutPerformanceStillDecode() {
        val m = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().metricas
        assertEquals(null, m.copy(rendimiento = null).rendimiento)
    }

    @Test
    fun rejectsUnknownSchemaVersions() {
        for (v in listOf(2, 4)) {
            val json = ContractFixtures.PLAIN.replaceFirst("\"schema_version\": 3", "\"schema_version\": $v")
            val err = PayloadCodec.decodePayload(json).err()
            assertEquals(LoadError.UnsupportedVersion(found = v, supported = PayloadCodec.SUPPORTED_SCHEMA), err)
        }
    }

    @Test
    fun missingVersionIsTreatedAsV1AndRejected() {
        val err = PayloadCodec.decodePayload("""{"metricas": {}}""").err()
        assertEquals(LoadError.UnsupportedVersion(found = 1, supported = PayloadCodec.SUPPORTED_SCHEMA), err)
    }

    @Test
    fun garbageIsCorruptNotACrash() {
        assertIs<LoadError.Corrupt>(PayloadCodec.decodePayload("no es json").err())
    }

    @Test
    fun nullReadinessLevelWhenNotEnoughData() {
        val json = ContractFixtures.PLAIN.replaceFirst("\"nivel\": \"rojo\"", "\"nivel\": null")
        val p = PayloadCodec.decodePayload(json).ok()
        assertEquals(null, p.metricas.preparacion.nivel)
    }

    @Test
    fun statusEntriesThatAreNotSourcesDoNotBreakTheLoad() {
        // status.json guarda también apuntes sin "ok" (p. ej. la cuota de Hevy): no deben dar Corrupt
        val json = ContractFixtures.PLAIN.replaceFirst(
            "\"estado\": {",
            "\"estado\": {\"hevy_cuota\": {\"fecha\": \"2026-11-26\", \"intentos\": 1, \"ultimo_ok\": null},",
        )
        val p = PayloadCodec.decodePayload(json).ok()
        assertEquals(true, p.estado["garmin"]?.ok)
        assertEquals(false, p.estado["hevy_cuota"]?.ok)
    }
}
