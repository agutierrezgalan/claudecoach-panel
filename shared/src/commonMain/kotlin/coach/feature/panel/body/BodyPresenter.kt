package coach.feature.panel.body

import coach.core.format.es
import coach.core.format.shortDate
import coach.core.ui.DateLabels
import coach.core.ui.Tone
import coach.core.ui.chart.ChartColor
import coach.core.ui.chart.TrendCharts
import coach.data.panel.Composicion
import coach.data.panel.Medicion
import coach.data.panel.Nutricion

/**
 * Pestaña Cuerpo: composición del InBody, tarjeta de peso y plan de dieta.
 *
 * Funciones puras: datos del contrato -> modelos de vista.
 */
object BodyPresenter {
    private val PHASES = mapOf(
        "definicion" to "definición",
        "recomposicion" to "recomposición",
        "volumen" to "volumen",
        "mantenimiento" to "mantenimiento",
    )

    private val DAY_TYPES = mapOf("gym_o_descanso" to "Gym/descanso", "carrera" to "Carrera")

    private const val PROTEIN_MIN_G_KG = 1.6

    fun phaseName(fase: String): String = PHASES[fase] ?: fase

    /** Última medición InBody frente a la anterior; tonos según la fase (en definición: conservar músculo). */
    fun composition(composicion: Composicion, fase: String?, dates: DateLabels): CompositionModel? {
        val inbody = composicion.inbody ?: return null
        return inbody.ultimo?.let { latest ->
            val comparison = InBodyComparison(inbody, latest, fase)
            CompositionModel(
                title = comparison.title,
                phase = fase?.let { "Fase: ${phaseName(it)}" },
                stats = comparison.stats,
                segments = comparison.segments,
                rate = weightRate(composicion),
                muscleChart = scanChart(comparison.sameDeviceScans, "Masa muscular por medición", Medicion::musculo, dates),
                fatChart = scanChart(comparison.sameDeviceScans, "Masa grasa por medición", Medicion::grasa, dates),
                note = comparison.note,
                seriesNote = comparison.seriesNote,
            )
        }
    }

    /** Tarjeta de peso: media de 7 días si hay pesajes recientes; si no, el último peso (Garmin o InBody). */
    fun weightTile(composicion: Composicion): TileModel {
        val trend = weightTrend(composicion)
        val average = composicion.peso7
        val latest = latestWeighing(composicion)
        return when {
            average != null -> TileModel("Peso medio 7 días", average.es(), " kg", trend.text, trend.tone)
            latest != null -> TileModel("${latest.label} · ${shortDate(latest.date)}", latest.kg.es(), " kg", trend.text, trend.tone)
            else -> TileModel("Peso", "—", "", "Sin pesajes en Garmin ni InBody", null)
        }
    }

    /** Plan de dieta del mes por tipo de día. Valores ESTIMADOS: se muestran como tales. */
    fun nutrition(nutrition: Nutricion): NutritionModel? {
        if (nutrition.tipos.isEmpty()) return null
        val dayTypes = DAY_TYPES.keys.filter { it in nutrition.tipos } + nutrition.tipos.keys.filterNot { it in DAY_TYPES }
        val rows = dayTypes.map { dayType ->
            val plan = nutrition.tipos.getValue(dayType)
            val protein = nutrition.proteina[dayType]
            NutritionRow(
                type = DAY_TYPES[dayType] ?: dayType.replace('_', ' '),
                kcal = plan.kcal.es(0),
                proteinPerKg = protein.es(2),
                carbsPerKg = nutrition.hidratos[dayType].es(2),
                fat = plan.grasa.es(0),
                proteinTone = when {
                    protein == null -> Tone.MUTED
                    protein >= PROTEIN_MIN_G_KG -> Tone.GOOD
                    else -> Tone.WARN
                },
            )
        }
        val week = if (nutrition.dias.isEmpty()) {
            null
        } else {
            "Últimos 7 días: ${nutrition.dias["carrera"] ?: 0} de carrera y ${nutrition.dias["gym_o_descanso"] ?: 0} de gym o descanso" +
                nutrition.kcalMedia?.let { " · ~${it.es(0)} kcal/día según el plan" }.orEmpty()
        }
        val note = listOfNotNull(
            "Plan ${nutrition.plan ?: "del mes"}",
            "valores estimados a partir de las raciones (±15 %)".takeIf { nutrition.estimado },
            nutrition.pesoRef?.kg?.let { "g/kg sobre ${it.es()} kg" },
        ).joinToString(" · ")
        return NutritionModel(rows, week, note)
    }

    /** Una cifra del InBody por medición, en kg. */
    private fun scanChart(scans: List<Medicion>, label: String, value: (Medicion) -> Double?, dates: DateLabels) =
        TrendCharts.points(scans.mapNotNull { scan -> value(scan)?.let { scan.fecha to it } }, ChartColor.BODY, label, " kg", dates)

    private fun weightRate(composicion: Composicion): String? {
        val rate = composicion.ritmo
        val kg = rate?.kgSemana ?: return null
        val source = listOfNotNull(rate.pctSemana?.let { signed(it, 2) + " %/sem" }, rate.fuente).joinToString(", ")
        val target = rate.objetivo.takeIf { it.size == 2 && rate.fase != null }
            ?.let { " · objetivo en ${phaseName(rate.fase.orEmpty())}: ${it[0].es(2)} a ${it[1].es(2)} %/sem" }.orEmpty()
        return "Ritmo de peso ${signed(kg, 2)} kg/sem" + (if (source.isEmpty()) "" else " ($source)") + target
    }

    /** Lo que se ve bajo el peso: kg por semana (con su fuente) y si está en el rango de la fase. */
    private fun weightTrend(composicion: Composicion): WeightTrend {
        val rate = composicion.ritmo
        val perWeek = rate?.kgSemana?.let { "${signed(it, 2)} kg/sem" + rate.fuente?.let { source -> " ($source)" }.orEmpty() }
            ?: composicion.kgSemana?.let { "${signed(it, 2)} kg/sem" }
        val (range, tone) = when (rate?.enRango) {
            true -> "en rango" to Tone.GOOD
            false -> "fuera de rango" to Tone.WARN
            null -> null to null
        }
        return WeightTrend(listOfNotNull(perWeek, range).joinToString(" · ").ifEmpty { null }, tone)
    }

    /** El pesaje más reciente con peso, de Garmin o del InBody. */
    private fun latestWeighing(composicion: Composicion): Weighing? {
        val garmin = composicion.ultimo?.takeIf { it.peso != null }?.let { Weighing(it.fecha, it.peso, "Último peso") }
        val inbody = composicion.inbody?.ultimo?.takeIf { it.peso != null }?.let { Weighing(it.fecha, it.peso, "Peso InBody") }
        return listOfNotNull(garmin, inbody).maxByOrNull { it.date }
    }

    private data class WeightTrend(val text: String?, val tone: Tone?)

    private data class Weighing(val date: String, val kg: Double?, val label: String)
}

/** Cambio con signo («+0,4», «−0,2»); vacío sin dato. Un cero redondeado no lleva signo. */
internal fun signed(value: Double?, decimals: Int = 1): String {
    if (value == null) return ""
    val text = value.es(decimals)
    return if (value > 0 && text != "0") "+$text" else text
}
