package coach.data.panel

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Carrera(
    val semanas: List<SemanaCarrera> = emptyList(),
    @SerialName("ultimas_2_semanas") val recientes: List<Salida> = emptyList(),
    @SerialName("dias_pista") val diasPista: DiasPista? = null,
    val picos: Picos = Picos(),
)

/** Picos de distancia (Frandsen 2025): cada carrera frente a la más larga de sus 30 días previos. */
@Serializable
data class Picos(
    @SerialName("referencia_km") val referenciaKm: Double? = null,
    @SerialName("limite_km") val limiteKm: Double? = null,
    val sesiones: List<Pico> = emptyList(),
)

@Serializable
data class Pico(
    val fecha: String,
    val km: Double,
    @SerialName("referencia_km") val referenciaKm: Double,
    @SerialName("exceso_pct") val excesoPct: Int,
    val nivel: String,
)

/** Patrón de las sesiones del entrenador en la pista (últimas 8 semanas). */
@Serializable
data class DiasPista(
    val dias: List<String> = emptyList(),
    @SerialName("hora_media") val horaMedia: String? = null,
    @SerialName("sesiones_8_sem") val sesiones: Int = 0,
    val ultima: String? = null,
)

@Serializable
data class SemanaCarrera(
    val semana: String,
    val salidas: Int = 0,
    val km: Double = 0.0,
    @SerialName("ritmo_medio") val ritmo: String? = null,
    @SerialName("tirada_larga_km") val larga: Double = 0.0,
    @SerialName("fc_media") val fc: Double? = null,
)

@Serializable
data class Salida(
    val fecha: String,
    val nombre: String? = null,
    val km: Double = 0.0,
    val ritmo: String? = null,
    @SerialName("fc_media") val fc: Double? = null,
)

// ---------- rendimiento de carrera (metricas.rendimiento) ----------

@Serializable
data class Rendimiento(
    @SerialName("fc_max") val fcMax: Double? = null,
    val intensidad: Intensidad = Intensidad(),
    val vo2max: Vo2max = Vo2max(),
    val eficiencia: Eficiencia = Eficiencia(),
    val predicciones: Predicciones = Predicciones(),
    @SerialName("ritmo_rodaje") val ritmoRodaje: RitmoRodaje = RitmoRodaje(),
)

/** Seiler en 3 zonas (baja z1-3, umbral z4, alta z5). */
@Serializable
data class Intensidad(
    val dias: Int = 28,
    val minutos: Int = 0,
    @SerialName("baja_pct") val bajaPct: Int? = null,
    @SerialName("umbral_pct") val umbralPct: Int? = null,
    @SerialName("alta_pct") val altaPct: Int? = null,
)

@Serializable
data class Vo2max(
    val actual: Double? = null,
    val fecha: String? = null,
    @SerialName("cambio_28d") val cambio28d: Double? = null,
    @SerialName("cambio_90d") val cambio90d: Double? = null,
    @SerialName("tendencia_mes") val tendenciaMes: Double? = null,
    val serie: List<PuntoValor> = emptyList(),
)

@Serializable
data class PuntoValor(val fecha: String, val valor: Double)

/** Factor de eficiencia en rodajes suaves (m/min por latido, ajustado por pendiente). */
@Serializable
data class Eficiencia(
    @SerialName("ef_28d") val ef28d: Double? = null,
    @SerialName("ef_28d_previos") val efPrevios: Double? = null,
    @SerialName("cambio_pct") val cambioPct: Double? = null,
    @SerialName("rodajes_28d") val rodajes: Int = 0,
    @SerialName("rodajes_28d_previos") val rodajesPrevios: Int = 0,
    @SerialName("cadencia_28d") val cadencia: Double? = null,
    @SerialName("ratio_vertical_28d") val ratioVertical: Double? = null,
    val serie: List<PuntoEf> = emptyList(),
)

@Serializable
data class PuntoEf(val fecha: String, val ef: Double)

/** Daniels-Gilbert con tu mejor tramo real de 5 o 10 km de los últimos 90 días. */
@Serializable
data class Predicciones(
    val vdot: Double? = null,
    val esfuerzo: Esfuerzo? = null,
    @SerialName("vdot_hace_90d") val vdotHace90d: Double? = null,
    val tiempos: List<Tiempo> = emptyList(),
    val nota: String? = null,
)

@Serializable
data class Esfuerzo(val fecha: String, val distancia: String, val segundos: Int)

@Serializable
data class Tiempo(val distancia: String, val segundos: Int, @SerialName("hace_90d_segundos") val hace90d: Int? = null)

/** Ritmo de rodaje de referencia: tu eficiencia a la FC tope de la zona suave, dentro del ritmo E de Daniels. */
@Serializable
data class RitmoRodaje(
    @SerialName("rango_s_km") val rango: List<Int>? = null,
    @SerialName("fc_techo") val fcTecho: Int? = null,
    @SerialName("ritmo_s_km") val ritmo: Int? = null,
    val nota: String? = null,
)
