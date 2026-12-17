package coach.data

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
    operator fun get(a: Apartado): List<Bloque> = when (a) {
        Apartado.CALENTAMIENTO -> calentamiento
        Apartado.TECNICA -> tecnica
        Apartado.RECUPERACION -> recuperacion
    }

    fun with(a: Apartado, bloques: List<Bloque>): Apartados = when (a) {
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

// ---------- Cambios (lo que se envía; registros completos: gana el editado_en más reciente) ----------

@Serializable
sealed interface Edicion {
    val id: String
    val editadoEn: Long
    val borrado: Boolean
}

@Serializable
@SerialName("bloque")
data class EdicionBloque(
    override val id: String,
    val apartado: Apartado,
    val orden: Int,
    val titulo: String,
    @SerialName("editado_en") override val editadoEn: Long,
    override val borrado: Boolean = false,
) : Edicion

@Serializable
@SerialName("ejercicio")
data class EdicionEjercicio(
    override val id: String,
    @SerialName("bloque_id") val bloqueId: String,
    val orden: Int,
    val nombre: String,
    val descripcion: String,
    val dosis: String?,
    val notas: String,
    @SerialName("editado_en") override val editadoEn: Long,
    override val borrado: Boolean = false,
) : Edicion

/** Recuperación hecha (o deshecha) un día. */
@Serializable
data class Marca(
    val fecha: String,
    @SerialName("ejercicio_id") val ejercicioId: String,
    val hecho: Boolean,
    @SerialName("editado_en") val editadoEn: Long,
)

/** Cola de lo que aún no ha llegado al backend (persistida en el dispositivo). Solo lo último de cada cosa. */
@Serializable
data class Pendientes(val cambios: List<Edicion> = emptyList(), val marcas: List<Marca> = emptyList()) {
    val size: Int get() = cambios.size + marcas.size

    fun plus(nuevos: List<Edicion>): Pendientes {
        val ids = nuevos.map { it.id }.toSet()
        return copy(cambios = cambios.filter { it.id !in ids } + nuevos)
    }

    fun plusMark(m: Marca): Pendientes = copy(marcas = marcas.filterNot { it.fecha == m.fecha && it.ejercicioId == m.ejercicioId } + m)
}

/** Casillas «hecho» de la sesión de hoy: solo en este dispositivo y se vacían al cambiar de día. */
@Serializable
data class Hechos(val fecha: String, val ids: Set<String> = emptySet())
