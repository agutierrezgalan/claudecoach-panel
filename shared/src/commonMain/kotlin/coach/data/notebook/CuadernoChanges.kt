package coach.data.notebook

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
