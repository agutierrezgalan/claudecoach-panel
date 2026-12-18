package coach.data.panel

import coach.core.Outcome
import coach.data.LoadError
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Decodifica el payload del backend comprobando la versión del contrato. */
object PayloadCodec {
    /** Versiones del payload (`schema_version`) que esta app sabe leer. */
    @Suppress("MagicNumber") // la versión del contrato, que se cambia a mano con él
    val SUPPORTED_SCHEMA: IntRange = 3..3

    /** Sin `schema_version`: payload anterior al contrato v2, que ya no se lee. */
    private const val VERSION_WITHOUT_FIELD = 1

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun decodePayload(text: String): Outcome<Payload, LoadError> = try {
        val root = json.parseToJsonElement(text).jsonObject
        val version = root["schema_version"]?.jsonPrimitive?.int ?: VERSION_WITHOUT_FIELD
        if (version !in SUPPORTED_SCHEMA) {
            Outcome.Err(LoadError.UnsupportedVersion(found = version, supported = SUPPORTED_SCHEMA))
        } else {
            Outcome.Ok(json.decodeFromJsonElement(Payload.serializer(), root))
        }
    } catch (e: SerializationException) {
        Outcome.Err(LoadError.Corrupt(e.message.orEmpty().take(LoadError.Corrupt.MAX_REASON)))
    } catch (e: IllegalArgumentException) {
        Outcome.Err(LoadError.Corrupt(e.message.orEmpty().take(LoadError.Corrupt.MAX_REASON)))
    }
}
