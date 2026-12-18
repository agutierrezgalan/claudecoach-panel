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
import kotlin.math.abs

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

    private val SEGMENTS = listOf("magro_brazos_kg" to "Brazos", "magro_piernas_kg" to "Piernas", "magro_tronco_kg" to "Tronco")

    private val DAY_TYPES = mapOf("gym_o_descanso" to "Gym/descanso", "carrera" to "Carrera")

    private const val MUSCLE_LOSS_KG = -0.5 // misma regla que la alerta de ClaudeCoach

    private const val MUSCLE_STABLE_KG = -0.2 // por debajo de esto es ruido de medida

    private const val PROTEIN_MIN_G_KG = 1.6

    fun phaseName(fase: String): String = PHASES[fase] ?: fase

    /** Última medición InBody frente a la anterior; tonos según la fase (en definición: conservar músculo). */
    fun composition(c: Composicion, fase: String?, dates: DateLabels): CompositionModel? {
        val ib = c.inbody ?: return null
        val u = ib.ultimo ?: return null
        val prev = ib.anterior
        val comparable = prev != null && ib.mismoEquipo != false
        fun d(key: String) = ib.cambios?.get(key)
        fun tone(delta: Double?, rule: (Double) -> Tone) = if (comparable && delta != null) rule(delta) else Tone.MUTED
        val muscle = d("masa_muscular_kg")
        val fat = d("masa_grasa_kg")
        val stats = listOf(
            StatDelta("Peso", u.peso.es(1, " kg"), signed(d("peso_kg")), Tone.MUTED),
            StatDelta("Masa muscular", u.musculo.es(1, " kg"), signed(muscle), tone(muscle, ::muscleTone)),
            StatDelta(
                "Grasa" + u.grasaPct?.let {
                    " · ${it.es(1, " %")}"
                }.orEmpty(),
                u.grasa.es(1, " kg"),
                signed(fat),
                tone(fat) { fatTone(it, fase) },
            ),
        )
        val segments = SEGMENTS.mapNotNull { (key, label) ->
            d(key)?.let { StatDelta(label, "", signed(it, 2) + " kg", tone(it, ::muscleTone)) }
        }
        val same = ib.serie.filter { it.equipo == u.equipo }
        val title = buildString {
            append("InBody ").append(shortDate(u.fecha))
            u.equipo?.let { append(" · ").append(it) }
            prev?.let { append(" · vs ").append(shortDate(it.fecha)) }
            ib.diasEntre?.takeIf { prev != null }?.let { append(" ($it días)") }
        }
        return CompositionModel(
            title = title,
            phase = fase?.let { "Fase: ${phaseName(it)}" },
            stats = stats,
            segments = segments,
            rate = weightRate(c),
            muscleChart = scanChart(same, "Masa muscular por medición", Medicion::musculo, dates),
            fatChart = scanChart(same, "Masa grasa por medición", Medicion::grasa, dates),
            note = when {
                prev == null -> "Primera medición: aún no hay con qué comparar."
                ib.mismoEquipo == false -> "Equipo distinto al de la medición anterior: compara con cautela."
                else -> null
            },
            seriesNote = if (same.size < ib.serie.size &&
                u.equipo != null
            ) {
                "Gráficas: solo mediciones del ${u.equipo} (mismo equipo)"
            } else {
                null
            },
        )
    }

    /** Una cifra del InBody por medición, en kg. */
    private fun scanChart(scans: List<Medicion>, label: String, value: (Medicion) -> Double?, dates: DateLabels) =
        TrendCharts.points(scans.mapNotNull { scan -> value(scan)?.let { scan.fecha to it } }, ChartColor.BODY, label, " kg", dates)

    private fun muscleTone(delta: Double): Tone = when {
        delta <= MUSCLE_LOSS_KG -> Tone.WARN
        delta >= MUSCLE_STABLE_KG -> Tone.GOOD
        else -> Tone.MUTED
    }

    private fun fatTone(delta: Double, fase: String?): Tone = when (fase) {
        "definicion", "recomposicion" -> when {
            delta < 0 -> Tone.GOOD
            delta > 0.3 -> Tone.WARN
            else -> Tone.MUTED
        }

        "volumen" -> if (delta > 1.0) Tone.WARN else Tone.MUTED

        else -> if (abs(delta) > 1.0) Tone.WARN else Tone.MUTED
    }

    private fun weightRate(c: Composicion): String? {
        val r = c.ritmo ?: return null
        val kg = r.kgSemana ?: return null
        val source = listOfNotNull(r.pctSemana?.let { signed(it, 2) + " %/sem" }, r.fuente).joinToString(", ")
        val target = r.objetivo.takeIf { it.size == 2 && r.fase != null }
            ?.let { " · objetivo en ${phaseName(r.fase.orEmpty())}: ${it[0].es(2)} a ${it[1].es(2)} %/sem" }.orEmpty()
        return "Ritmo de peso ${signed(kg, 2)} kg/sem" + (if (source.isEmpty()) "" else " ($source)") + target
    }

    /** Tarjeta de peso: media de 7 días si hay pesajes recientes; si no, el último peso (Garmin o InBody). */
    fun weightTile(c: Composicion): TileModel {
        val r = c.ritmo
        val rate = r?.kgSemana?.let { "${signed(it, 2)} kg/sem" + (r.fuente?.let { f -> " ($f)" }.orEmpty()) }
            ?: c.kgSemana?.let { "${signed(it, 2)} kg/sem" }
        val range = when (r?.enRango) {
            true -> "en rango"
            false -> "fuera de rango"
            null -> null
        }
        val sub = listOfNotNull(rate, range).joinToString(" · ").ifEmpty { null }
        val tone = when (r?.enRango) {
            true -> Tone.GOOD
            false -> Tone.WARN
            null -> null
        }
        if (c.peso7 != null) return TileModel("Peso medio 7 días", c.peso7.es(), " kg", sub, tone)
        val garmin = c.ultimo?.takeIf { it.peso != null }?.let { Triple(it.fecha, it.peso, "Último peso") }
        val inbody = c.inbody?.ultimo?.takeIf { it.peso != null }?.let { Triple(it.fecha, it.peso, "Peso InBody") }
        val latest = listOfNotNull(garmin, inbody).maxByOrNull { it.first }
            ?: return TileModel("Peso", "—", "", "Sin pesajes en Garmin ni InBody", null)
        return TileModel("${latest.third} · ${shortDate(latest.first)}", latest.second.es(), " kg", sub, tone)
    }

    /** Plan de dieta del mes por tipo de día. Valores ESTIMADOS: se muestran como tales. */
    fun nutrition(n: Nutricion): NutritionModel? {
        if (n.tipos.isEmpty()) return null
        val keys = DAY_TYPES.keys.filter { it in n.tipos } + n.tipos.keys.filterNot { it in DAY_TYPES }
        val rows = keys.map { k ->
            val t = n.tipos.getValue(k)
            val protein = n.proteina[k]
            NutritionRow(
                type = DAY_TYPES[k] ?: k.replace('_', ' '),
                kcal = t.kcal.es(0),
                proteinPerKg = protein.es(2),
                carbsPerKg = n.hidratos[k].es(2),
                fat = t.grasa.es(0),
                proteinTone = when {
                    protein == null -> Tone.MUTED
                    protein >= PROTEIN_MIN_G_KG -> Tone.GOOD
                    else -> Tone.WARN
                },
            )
        }
        val week = if (n.dias.isEmpty()) {
            null
        } else {
            "Últimos 7 días: ${n.dias["carrera"] ?: 0} de carrera y ${n.dias["gym_o_descanso"] ?: 0} de gym o descanso" +
                n.kcalMedia?.let { " · ~${it.es(0)} kcal/día según el plan" }.orEmpty()
        }
        val note = listOfNotNull(
            "Plan ${n.plan ?: "del mes"}",
            "valores estimados a partir de las raciones (±15 %)".takeIf { n.estimado },
            n.pesoRef?.kg?.let { "g/kg sobre ${it.es()} kg" },
        ).joinToString(" · ")
        return NutritionModel(rows, week, note)
    }

    private fun signed(v: Double?, decimals: Int = 1): String {
        if (v == null) return ""
        val s = v.es(decimals)
        return if (v > 0 && s != "0") "+$s" else s
    }
}
