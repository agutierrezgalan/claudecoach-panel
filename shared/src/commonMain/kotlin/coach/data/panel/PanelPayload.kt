package coach.data.panel

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Contrato v3 (ClaudeCoach/contract/panel-v2.schema.json), servido por GET /v1/panel del backend.
// Campos opcionales con valor por defecto:
// lo que la app no conoce se ignora; lo que falta y es obligatorio da LoadError.Corrupt.

@Serializable
data class Payload(
    @SerialName("schema_version") val schemaVersion: Int,
    val metricas: Metricas,
    val diario: List<Dia>,
    val estado: Map<String, Estado> = emptyMap(),
    val opiniones: List<Opinion> = emptyList(),
    val revisiones: List<Revision> = emptyList(),
)

/** Opinión del coach tras un entreno (la escribe Claude; de más nueva a más vieja). */
@Serializable
data class Opinion(
    val id: String,
    val tipo: String,
    val fecha: String,
    val titulo: String,
    val veredicto: String,
    val tono: String = "bien",
    val puntos: List<String> = emptyList(),
    val ojo: List<String> = emptyList(),
)

/** Estado de una fuente. status.json guarda también apuntes sin "ok" (p. ej. hevy_cuota): se leen como no OK. */
@Serializable
data class Estado(
    val ok: Boolean = false,
    @SerialName("ultimo_intento") val ultimoIntento: String? = null,
    @SerialName("ultima_ok") val ultimaOk: String? = null,
)

@Serializable
data class Metricas(
    val fecha: String,
    @SerialName("semana_actual") val semanaActual: String,
    @SerialName("frescura_datos") val frescura: Map<String, String?> = emptyMap(),
    val fuerza: Fuerza,
    val carrera: Carrera,
    val recuperacion: Recuperacion,
    val composicion: Composicion = Composicion(),
    val nutricion: Nutricion? = null,
    val objetivo: Objetivo = Objetivo(),
    val umbrales: Umbrales = Umbrales(),
    val preparacion: Preparacion = Preparacion(),
    val alertas: List<String> = emptyList(),
    /** Rendimiento de carrera. */
    val rendimiento: Rendimiento? = null,
    /** Gasto diario: Garmin + sesiones de Hevy que el reloj no grabó. */
    val energia: Energia? = null,
)

@Serializable
data class Umbrales(@SerialName("sueno_objetivo_h") val suenoObjetivo: Double = 7.0)

@Serializable
data class Objetivo(val fase: String? = null)
