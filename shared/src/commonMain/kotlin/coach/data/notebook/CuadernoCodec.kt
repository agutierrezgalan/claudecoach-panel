package coach.data.notebook

import coach.core.Outcome
import coach.data.LoadError
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** JSON del cuaderno: respuesta del backend, copia local, cola pendiente y cuerpos de PUT/POST. */
object CuadernoCodec {
    /** Versiones del cuaderno (`schema_version`) que esta app sabe leer. */
    val SUPPORTED_SCHEMA: IntRange = 1..1

    private val json = Json {
        ignoreUnknownKeys = true
        classDiscriminator = "tipo"
        encodeDefaults = true
    }

    fun decode(text: String): Outcome<Cuaderno, LoadError> = try {
        val root = json.parseToJsonElement(text).jsonObject
        val version = root["schema_version"]?.jsonPrimitive?.int ?: 0
        if (version !in SUPPORTED_SCHEMA) {
            Outcome.Err(LoadError.UnsupportedVersion(found = version, supported = SUPPORTED_SCHEMA))
        } else {
            Outcome.Ok(json.decodeFromJsonElement(Cuaderno.serializer(), root))
        }
    } catch (e: SerializationException) {
        Outcome.Err(LoadError.Corrupt(e.message.orEmpty().take(LoadError.Corrupt.MAX_REASON)))
    } catch (e: IllegalArgumentException) {
        Outcome.Err(LoadError.Corrupt(e.message.orEmpty().take(LoadError.Corrupt.MAX_REASON)))
    }

    fun encode(cuaderno: Cuaderno): String = json.encodeToString(Cuaderno.serializer(), cuaderno)

    /** Cuerpo de PUT /v1/cuaderno. */
    fun changesBody(cambios: List<Edicion>): String =
        JsonObject(mapOf("cambios" to json.encodeToJsonElement(ListSerializer(Edicion.serializer()), cambios))).toString()

    /** Cuerpo de POST /v1/recuperacion. */
    fun marksBody(marcas: List<Marca>): String =
        JsonObject(mapOf("marcas" to json.encodeToJsonElement(ListSerializer(Marca.serializer()), marcas))).toString()

    fun encodeQueue(queue: Pendientes): String = json.encodeToString(Pendientes.serializer(), queue)

    /** Cola guardada; si no hay o no se puede leer, vacía (nunca rompe la app). */
    fun decodeQueue(text: String?): Pendientes = decodeOr(text, Pendientes()) { json.decodeFromString(Pendientes.serializer(), it) }

    fun encodeDone(done: Hechos): String = json.encodeToString(Hechos.serializer(), done)

    fun decodeDone(text: String?): Hechos? = decodeOr(text, null) { json.decodeFromString(Hechos.serializer(), it) }

    private inline fun <T> decodeOr(text: String?, fallback: T, decode: (String) -> T): T {
        if (text == null) return fallback
        return try {
            decode(text)
        } catch (e: SerializationException) {
            fallback
        } catch (e: IllegalArgumentException) {
            fallback
        }
    }
}
