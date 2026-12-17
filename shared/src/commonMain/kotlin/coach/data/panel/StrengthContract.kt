package coach.data.panel

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Resumen de la revisión semanal: números calculados por el código y texto del coach (de más nueva a más vieja). */
@Serializable
data class Revision(
    val semana: String,
    val desde: String,
    val hasta: String,
    val sesiones: SesionesSemana,
    val series: Int = 0,
    @SerialName("tonelaje_kg") val tonelajeKg: Int = 0,
    @SerialName("tonelaje_prev_kg") val tonelajePrevKg: Int? = null,
    val records: List<String> = emptyList(),
    val titulo: String,
    val tono: String = "bien",
    val bien: List<String> = emptyList(),
    val cambios: List<Cambio> = emptyList(),
    val foco: List<String> = emptyList(),
    val descarga: Boolean = false,
)

@Serializable
data class SesionesSemana(val hechas: Int, val plan: Int)

/** Un cambio de la rutina para la semana siguiente: antes -> después y por qué. */
@Serializable
data class Cambio(val ejercicio: String, val antes: String, val despues: String, val motivo: String)

@Serializable
data class Fuerza(
    val semanas: List<SemanaFuerza>,
    @SerialName("semana_completa") val semanaCompleta: String,
    @SerialName("volumen_vs_objetivo") val volumen: Map<String, Volumen> = emptyMap(),
    @SerialName("ejercicios_sin_mapear") val sinMapear: Map<String, Int> = emptyMap(),
    val e1rm: List<E1rm> = emptyList(),
)

@Serializable
data class SemanaFuerza(
    val semana: String,
    val sesiones: Int = 0,
    @SerialName("series_totales") val series: Int = 0,
    @SerialName("tonelaje_kg") val tonelaje: Double = 0.0,
    @SerialName("rpe_medio") val rpe: Double? = null,
    @SerialName("series_por_musculo") val porMusculo: Map<String, Double> = emptyMap(),
)

@Serializable
data class Volumen(val series: Double = 0.0, val objetivo: List<Double> = emptyList(), val estado: String = "ok")

@Serializable
data class E1rm(
    val ejercicio: String,
    @SerialName("series_8sem") val series: Int = 0,
    @SerialName("e1rm_ult_14d") val reciente: Double? = null,
    @SerialName("e1rm_dias_15_42") val previo: Double? = null,
    @SerialName("cambio_pct") val cambio: Double? = null,
    @SerialName("ultima_sesion") val ultima: Sesion? = null,
    @SerialName("mejor_por_semana") val porSemana: Map<String, Double> = emptyMap(),
)

@Serializable
data class Sesion(val fecha: String = "", val kg: Double? = null, val reps: Int? = null)
