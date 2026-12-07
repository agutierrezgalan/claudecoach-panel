package coach.data

import coach.err
import coach.ok
import coach.fixtures.ContractFixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PayloadCodecTest {
    @Test
    fun decodesThePythonContractFixture() {
        val p = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok()
        assertEquals(2, p.schemaVersion)
        assertEquals("2026-11-26", p.metricas.fecha)
        assertEquals(56, p.diario.size)
        val prep = p.metricas.preparacion
        assertEquals(25, prep.puntuacion)
        assertEquals(Nivel.ROJO, prep.nivel)
        assertEquals(listOf("hrv", "fc_reposo", "carga", "sueno", "piernas"), prep.motivos.map { it.senal })
        assertEquals(2, prep.version)
        assertEquals(listOf("hrv", "sueno", "fc_reposo", "carga", "body_battery", "piernas"), prep.componentes.map { it.senal })
        assertEquals(100, prep.componentes.sumOf { it.max })
        assertEquals(1.5, p.metricas.umbrales.acwr.pico)
        assertTrue(p.metricas.fuerza.e1rm.isNotEmpty())
        assertEquals(false, p.estado.getValue("hevy").ok)
    }

    @Test
    fun decodesRunningPerformance() {
        val r = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().metricas.rendimiento
        requireNotNull(r)
        assertEquals(28.9, r.carga.formaFisica)
        assertEquals("alta", r.carga.estado)
        assertEquals(42, r.carga.serie.size)
        assertEquals(90, r.intensidad.bajaPct)
        assertEquals("piramidal", r.intensidad.modelo)
        assertEquals(53.0, r.vo2max.actual)
        assertTrue(r.vo2max.serie.isNotEmpty())
        assertEquals(-16.0, r.eficiencia.cambioPct)
        assertEquals(listOf("5K", "10K", "21K"), r.predicciones.tiempos.map { it.distancia })
        assertEquals(1138, r.predicciones.tiempos[0].segundos)
        assertEquals(null, r.predicciones.garmin)
        assertEquals("estable", r.progresion.veredicto)
        assertEquals(listOf(1, -1), r.progresion.senales.map { it.voto })
    }

    @Test
    fun payloadsWithoutPerformanceStillDecode() {
        val m = PayloadCodec.decodePayload(ContractFixtures.PLAIN).ok().metricas
        assertEquals(null, m.copy(rendimiento = null).rendimiento)
    }

    @Test
    fun rejectsUnknownSchemaVersions() {
        for (v in listOf(1, 3)) {
            val json = ContractFixtures.PLAIN.replaceFirst("\"schema_version\": 2", "\"schema_version\": $v")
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
        val json = ContractFixtures.PLAIN
            .replaceFirst("\"puntuacion\": 25", "\"puntuacion\": null")
            .replaceFirst("\"nivel\": \"rojo\"", "\"nivel\": null")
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
