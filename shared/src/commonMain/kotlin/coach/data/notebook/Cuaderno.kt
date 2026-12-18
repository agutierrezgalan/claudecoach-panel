package coach.data.notebook

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Contrato cuaderno v1 (ClaudeCoach/contract/cuaderno-v1.schema.json): GET /v1/cuaderno.
// El backend (D1) es la única fuente de verdad; la copia local solo se usa sin conexión.

@Serializable
enum class Apartado {
    @SerialName("calentamiento")
    CALENTAMIENTO,

    @SerialName("tecnica")
    TECNICA,

    @SerialName("recuperacion")
    RECUPERACION,
}

@Serializable
data class Ejercicio(
    val id: String,
    val orden: Int,
    val nombre: String,
    val descripcion: String = "",
    val dosis: String? = null,
    val notas: String = "",
    @SerialName("editado_en") val editadoEn: Long = 0,
)

/** Bloque numerado: sus ejercicios se hacen de seguido (como una superserie). */
@Serializable
data class Bloque(
    val id: String,
    val orden: Int,
    val titulo: String,
    @SerialName("editado_en") val editadoEn: Long = 0,
    val ejercicios: List<Ejercicio> = emptyList(),
)

@Serializable
data class Apartados(
    val calentamiento: List<Bloque> = emptyList(),
    val tecnica: List<Bloque> = emptyList(),
    val recuperacion: List<Bloque> = emptyList(),
) {
    operator fun get(apartado: Apartado): List<Bloque> = when (apartado) {
        Apartado.CALENTAMIENTO -> calentamiento
        Apartado.TECNICA -> tecnica
        Apartado.RECUPERACION -> recuperacion
    }

    fun with(apartado: Apartado, bloques: List<Bloque>): Apartados = when (apartado) {
        Apartado.CALENTAMIENTO -> copy(calentamiento = bloques)
        Apartado.TECNICA -> copy(tecnica = bloques)
        Apartado.RECUPERACION -> copy(recuperacion = bloques)
    }
}

/** Recuperación hecha un día (ids de ejercicios del apartado recuperación). */
@Serializable
data class DiaRecuperacion(val fecha: String, val hechos: List<String>)

@Serializable
data class Cuaderno(
    @SerialName("schema_version") val schemaVersion: Int,
    val hoy: String,
    val apartados: Apartados,
    val recuperacion: List<DiaRecuperacion> = emptyList(),
)
