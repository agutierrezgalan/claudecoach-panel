package coach.data.panel

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Semáforo: verde (todo en tu normalidad), amarillo (una señal fuera) o rojo (HRV baja y otra señal). */
@Serializable
enum class Nivel {
    @SerialName("verde")
    VERDE,

    @SerialName("amarillo")
    AMARILLO,

    @SerialName("rojo")
    ROJO,
}

/** Preparación v3: HRV, sueño y FC en reposo frente a tu normalidad; las piernas solo avisan. */
@Serializable
data class Preparacion(
    val nivel: Nivel? = null,
    @SerialName("datos_suficientes") val datosSuficientes: Boolean = false,
    /** Señales con dato (las que faltan no vienen). */
    val senales: List<Senal> = emptyList(),
    val motivos: List<Motivo> = emptyList(),
    val avisos: List<Motivo> = emptyList(),
    val consejo: String? = null,
    val version: Int = 3,
)

@Serializable
data class Senal(val senal: String, val estado: String, val detalle: String) {
    val alerta: Boolean get() = estado == "alerta"
}

@Serializable
data class Motivo(val senal: String, val detalle: String)

@Serializable
data class Recuperacion(val sueno: Sueno, val hrv: Hrv, @SerialName("fc_reposo") val fcReposo: Medias)

@Serializable
data class Sueno(
    @SerialName("horas_media_7d") val h7: Double? = null,
    @SerialName("horas_media_28d") val h28: Double? = null,
    @SerialName("noches_menos_7h_7d") val nochesCortas: Int = 0,
)

@Serializable
data class Hrv(
    @SerialName("media_7d") val m7: Double? = null,
    @SerialName("media_28d") val m28: Double? = null,
    @SerialName("rango_base") val base: List<Double?>? = null,
    @SerialName("estado_garmin") val estado: String? = null,
)

@Serializable
data class Medias(@SerialName("media_7d") val m7: Double? = null, @SerialName("media_28d") val m28: Double? = null)

@Serializable
data class Dia(
    val d: String,
    @SerialName("sueno_h") val sueno: Double? = null,
    val hrv: Double? = null,
    @SerialName("hrv_lo") val hrvLo: Double? = null,
    @SerialName("hrv_hi") val hrvHi: Double? = null,
    val fcr: Double? = null,
    val peso: Double? = null,
    val km: Double? = null,
    val gym: Int? = null,
)
