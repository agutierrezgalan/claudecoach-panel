package coach.data.panel

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Composicion(
    @SerialName("sin_datos") val sinDatos: Boolean = false,
    val ultimo: Pesaje? = null,
    @SerialName("peso_medio_7d") val peso7: Double? = null,
    @SerialName("kg_por_semana") val kgSemana: Double? = null,
    val inbody: Inbody? = null,
    @SerialName("ritmo_peso") val ritmo: RitmoPeso? = null,
)

@Serializable
data class Inbody(
    val ultimo: Medicion? = null,
    val anterior: Medicion? = null,
    @SerialName("mismo_equipo") val mismoEquipo: Boolean? = null,
    @SerialName("dias_entre") val diasEntre: Int? = null,
    /** Diferencias con la medición anterior: peso_kg, masa_muscular_kg, magro_piernas_kg… */
    val cambios: Map<String, Double?>? = null,
    val serie: List<Medicion> = emptyList(),
)

@Serializable
data class Medicion(
    val fecha: String = "",
    val equipo: String? = null,
    @SerialName("peso_kg") val peso: Double? = null,
    @SerialName("masa_muscular_kg") val musculo: Double? = null,
    @SerialName("masa_grasa_kg") val grasa: Double? = null,
    @SerialName("grasa_pct") val grasaPct: Double? = null,
)

/** Ritmo de peso frente al esperado para la fase (Garmin si hay pesajes; si no, InBody). */
@Serializable
data class RitmoPeso(
    @SerialName("kg_semana") val kgSemana: Double? = null,
    @SerialName("pct_semana") val pctSemana: Double? = null,
    val fuente: String? = null,
    val fase: String? = null,
    @SerialName("objetivo_pct_semana") val objetivo: List<Double> = emptyList(),
    @SerialName("en_rango") val enRango: Boolean? = null,
)

/** Plan de dieta del mes: kcal y macros ESTIMADAS a partir de las raciones (±15 %). */
@Serializable
data class Nutricion(
    val plan: String? = null,
    val estimado: Boolean = true,
    val tipos: Map<String, TipoDia> = emptyMap(),
    @SerialName("peso_ref") val pesoRef: PesoRef? = null,
    @SerialName("proteina_g_kg") val proteina: Map<String, Double?> = emptyMap(),
    @SerialName("carbohidratos_g_kg") val hidratos: Map<String, Double?> = emptyMap(),
    @SerialName("dias_7d") val dias: Map<String, Int> = emptyMap(),
    @SerialName("kcal_media_7d") val kcalMedia: Double? = null,
)

@Serializable
data class TipoDia(
    val kcal: Double? = null,
    @SerialName("proteina_g") val proteina: Double? = null,
    @SerialName("carbohidratos_g") val hidratos: Double? = null,
    @SerialName("grasa_g") val grasa: Double? = null,
)

@Serializable
data class PesoRef(val kg: Double? = null, val fecha: String? = null, val fuente: String? = null)

@Serializable
data class Pesaje(
    val fecha: String = "",
    @SerialName("peso_kg") val peso: Double? = null,
    @SerialName("grasa_pct") val grasa: Double? = null,
)

/** Gasto de energía diario (estimación): Garmin (reposo + activas) + gimnasio sin reloj, frente al plan de dieta. */
@Serializable
data class Energia(
    val hoy: DiaEnergia? = null,
    val ayer: DiaEnergia? = null,
    @SerialName("media_7d") val media7d: MediaEnergia = MediaEnergia(),
    val dias: List<DiaEnergia> = emptyList(),
    val sesiones: List<SesionEnergia> = emptyList(),
    @SerialName("met_fuerza") val met: Double? = null,
    val peso: PesoRef? = null,
)

@Serializable
data class DiaEnergia(
    val fecha: String,
    val garmin: Double? = null,
    val activas: Double? = null,
    val reposo: Double? = null,
    val gym: Double? = null,
    val total: Double? = null,
    val plan: Double? = null,
    val parcial: Boolean = false,
)

@Serializable
data class MediaEnergia(val dias: Int = 0, val gasto: Double? = null, val plan: Double? = null, val balance: Double? = null)

@Serializable
data class SesionEnergia(
    val fecha: String,
    val titulo: String? = null,
    val minutos: Double? = null,
    val kcal: Double? = null,
    val reloj: Boolean = false,
)
