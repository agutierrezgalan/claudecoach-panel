package coach.data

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

/** Semáforo: verde (todo en tu normalidad), amarillo (una señal fuera) o rojo (HRV baja y otra señal). */
@Serializable
enum class Nivel {
    @SerialName("verde") VERDE,
    @SerialName("amarillo") AMARILLO,
    @SerialName("rojo") ROJO,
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
data class Umbrales(@SerialName("sueno_objetivo_h") val suenoObjetivo: Double = 7.0)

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

@Serializable
data class Recuperacion(
    val sueno: Sueno,
    val hrv: Hrv,
    @SerialName("fc_reposo") val fcReposo: Medias,
)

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
data class Composicion(
    @SerialName("sin_datos") val sinDatos: Boolean = false,
    val ultimo: Pesaje? = null,
    @SerialName("peso_medio_7d") val peso7: Double? = null,
    @SerialName("kg_por_semana") val kgSemana: Double? = null,
    val inbody: Inbody? = null,
    @SerialName("ritmo_peso") val ritmo: RitmoPeso? = null,
)

@Serializable
data class Objetivo(val fase: String? = null)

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
data class Tiempo(
    val distancia: String,
    val segundos: Int,
    @SerialName("hace_90d_segundos") val hace90d: Int? = null,
)

/** Ritmo de rodaje de referencia: tu eficiencia a la FC tope de la zona suave, dentro del ritmo E de Daniels. */
@Serializable
data class RitmoRodaje(
    @SerialName("rango_s_km") val rango: List<Int>? = null,
    @SerialName("fc_techo") val fcTecho: Int? = null,
    @SerialName("ritmo_s_km") val ritmo: Int? = null,
    val nota: String? = null,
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
