package coach.data.notebook

import coach.data.LoadError
import coach.err
import coach.fixtures.ContractFixtures
import coach.ok
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CuadernoCodecTest {
    private val c = CuadernoCodec.decode(ContractFixtures.CUADERNO).ok()

    @Test
    fun decodesTheSyntheticContractFixture() {
        assertEquals(1, c.schemaVersion)
        assertEquals("2026-11-26", c.hoy)
        val cal = c.apartados[Apartado.CALENTAMIENTO]
        assertEquals(listOf(1, 2), cal.map { it.orden })
        assertEquals("Activación de ejemplo", cal[0].titulo)
        assertEquals("s-calentamiento-b1-e2", cal[0].ejercicios[1].id)
        assertNull(c.apartados[Apartado.TECNICA][0].ejercicios[1].dosis)
        assertEquals(listOf("Estiramientos", "Rodillo", "Calor"), c.apartados[Apartado.RECUPERACION][0].ejercicios.map { it.nombre })
        assertEquals(4, c.recuperacion.size)
    }

    @Test
    fun rejectsUnknownVersionsAndBrokenJson() {
        val v2 = ContractFixtures.CUADERNO.replace("\"schema_version\": 1", "\"schema_version\": 2")
        assertIs<LoadError.UnsupportedVersion>(CuadernoCodec.decode(v2).err())
        assertIs<LoadError.Corrupt>(CuadernoCodec.decode("{\"schema_version\": 1}").err())
        assertIs<LoadError.Corrupt>(CuadernoCodec.decode("no es json").err())
    }

    @Test
    fun localCopyRoundTrips() {
        assertEquals(c, CuadernoCodec.decode(CuadernoCodec.encode(c)).ok())
    }

    @Test
    fun changesGoOutInTheBackendShape() {
        val body = Json.parseToJsonElement(
            CuadernoCodec.changesBody(
                listOf(
                    EdicionBloque("b-1234", Apartado.TECNICA, 3, "Cuestas", 10),
                    EdicionEjercicio("e-1234", "b-1234", 0, "Skipping", "", null, "", 11, borrado = true),
                ),
            ),
        ).jsonObject
        val (b, e) = body.getValue("cambios").jsonArray.map { it.jsonObject }
        assertEquals("bloque", b.str("tipo"))
        assertEquals("tecnica", b.str("apartado"))
        assertEquals("ejercicio", e.str("tipo"))
        assertEquals("b-1234", e.str("bloque_id"))
        assertEquals("11", e.str("editado_en"))
        assertEquals("true", e.str("borrado"))
        assertTrue("dosis" in e && e.getValue("dosis").toString() == "null") // null explícito: el backend lo exige
        val marks = Json.parseToJsonElement(CuadernoCodec.marksBody(listOf(Marca("2026-11-26", "e-1234", true, 12)))).jsonObject
        val m = marks.getValue("marcas").jsonArray[0].jsonObject
        assertEquals(listOf("fecha", "ejercicio_id", "hecho", "editado_en"), m.keys.toList())
    }

    @Test
    fun pendingQueueRoundTrips() {
        val q = Pendientes(
            cambios = listOf(EdicionBloque("b-1234", Apartado.TECNICA, 3, "Cuestas", 10)),
            marcas = listOf(Marca("2026-11-26", "e-1234", false, 12)),
        )
        assertEquals(q, CuadernoCodec.decodeQueue(CuadernoCodec.encodeQueue(q)))
        assertEquals(Pendientes(), CuadernoCodec.decodeQueue("roto"))
        assertEquals(Pendientes(), CuadernoCodec.decodeQueue(null))
    }

    private fun JsonObject.str(k: String) = getValue(k).jsonPrimitive.content
}
