package coach.feature.panel.running

import coach.core.format.clock
import coach.core.format.es
import coach.core.format.shortDate
import coach.core.format.signedEs
import coach.core.ui.DateLabels
import coach.core.ui.Tone
import coach.data.panel.DiasPista
import coach.data.panel.Eficiencia
import coach.data.panel.Intensidad
import coach.data.panel.Picos
import coach.data.panel.Predicciones
import coach.data.panel.RitmoRodaje
import coach.data.panel.Salida
import coach.data.panel.Vo2max
import kotlin.math.abs

/** «+0:12», «−0:12» o «0:00»: el signo menos es el tipográfico. */
private fun signedClock(delta: Int): String {
    val sign = when {
        delta > 0 -> "+"
        delta < 0 -> "−"
        else -> ""
    }
    return sign + clock(abs(delta))
}

private val DISTANCES = mapOf("5K" to "5 km", "10K" to "10 km", "21K" to "Media")

private val SPIKE_LEVELS = mapOf(
    "pequeno" to ("Pico pequeño" to Tone.WARN),
    "moderado" to ("Pico moderado" to Tone.BAD),
    "grande" to ("Pico grande" to Tone.BAD),
)

/**
 * Pestaña Carrera: predicciones, ritmo de rodaje, picos, intensidad, VO2max, eficiencia y días de pista.
 *
 * Funciones puras: datos del contrato -> modelos de vista.
 */
object RunningPresenter {
    /** Días habituales de pista con el entrenador; null si no hay sesiones recientes. */
    fun trackDays(track: DiasPista?): String? {
        if (track == null || track.sesiones == 0 || track.dias.isEmpty()) return null
        val days = if (track.dias.size == 1) track.dias[0] else track.dias.dropLast(1).joinToString(", ") + " y " + track.dias.last()
        return "Pista con tu entrenador: $days" + track.horaMedia?.let { " (~$it)" }.orEmpty() +
            track.ultima?.let { " · última ${shortDate(it)}" }.orEmpty()
    }

    fun predictions(predictions: Predicciones): PredictionsModel {
        val rows = predictions.tiempos.map { prediction ->
            val delta = prediction.hace90d?.let { prediction.segundos - it }
            PredictionRow(
                distance = DISTANCES[prediction.distancia] ?: prediction.distancia,
                time = clock(prediction.segundos),
                change = delta?.let(::signedClock).orEmpty(),
                tone = when {
                    delta == null || delta == 0 -> Tone.MUTED
                    delta < 0 -> Tone.GOOD
                    else -> Tone.WARN
                },
            )
        }
        val source = predictions.esfuerzo?.let { effort ->
            "Salen de tu tramo de ${DISTANCES[effort.distancia] ?: effort.distancia} en ${clock(effort.segundos)} " +
                "del ${shortDate(effort.fecha)}" + (predictions.vdot?.let { " (VDOT ${it.es(1)})" }.orEmpty())
        }
        return PredictionsModel(rows, source, predictions.nota)
    }

    fun easyPace(easy: RitmoRodaje): EasyPaceModel? {
        val pace = easy.ritmo ?: return null
        val range = easy.rango?.takeIf { it.size == 2 }?.let { (fast, slow) -> "Zona suave de Daniels: ${clock(fast)}-${clock(slow)} /km" }
        return EasyPaceModel(
            pace = clock(pace),
            hrCap = easy.fcTecho?.let { "FC media hasta $it ppm, ritmo constante" },
            range = range,
            note = easy.nota,
        )
    }

    fun spikes(spikes: Picos): SpikesModel {
        val rows = spikes.sesiones.map { session ->
            val (label, tone) = SPIKE_LEVELS[session.nivel] ?: ("Pico" to Tone.WARN)
            SpikeRow(
                shortDate(session.fecha),
                session.km.es(1),
                "+${session.excesoPct} %",
                "$label · tu más larga de 30 días era ${session.referenciaKm.es(1)} km",
                tone,
            )
        }
        val worst = rows.firstOrNull { it.tone == Tone.BAD } ?: rows.firstOrNull()
        val summary = when {
            spikes.referenciaKm == null -> "Sin carreras en los últimos 30 días"
            else -> "Tu carrera más larga de 30 días: ${spikes.referenciaKm.es(1)} km. Hasta ${spikes.limiteKm.es(1)} km no es pico."
        }
        return SpikesModel(
            title = worst?.label?.substringBefore(" ·") ?: "Sin picos esta semana",
            tone = worst?.tone ?: Tone.GOOD,
            summary = summary,
            rows = rows,
        )
    }

    fun intensity(intensity: Intensidad): IntensityModel? {
        val low = intensity.bajaPct ?: return null
        val parts = listOf(
            IntensityPart("Baja", "Z1-Z3", low),
            IntensityPart("Umbral", "Z4", intensity.umbralPct ?: 0),
            IntensityPart("Alta", "Z5", intensity.altaPct ?: 0),
        )
        return IntensityModel(parts, "$low % suave", "${intensity.minutos} min de carrera en ${intensity.dias} días")
    }

    fun vo2(vo2: Vo2max): MetricModel {
        val parts = listOfNotNull(
            vo2.cambio28d?.let { "${signedEs(it)} en 4 semanas" },
            vo2.cambio90d?.let { "${signedEs(it)} en 90 días" },
        )
        val change = vo2.cambio28d
        return MetricModel(
            value = vo2.actual.es(),
            detail = parts.joinToString(" · ").ifEmpty { if (vo2.actual == null) "Sin lecturas de Garmin" else "Primeras lecturas" },
            tone = when {
                change == null -> Tone.MUTED
                change >= 0.5 -> Tone.GOOD
                change <= -0.5 -> Tone.WARN
                else -> Tone.MUTED
            },
        )
    }

    fun efficiency(efficiency: Eficiencia): EfficiencyModel {
        val change = efficiency.cambioPct
        val detail = listOfNotNull(
            "${efficiency.rodajes} rodajes suaves",
            efficiency.cadencia?.let { "cadencia ${it.es(0)} ppm" },
            efficiency.ratioVertical?.let { "ratio vertical ${it.es(1)} %" },
        ).joinToString(" · ")
        return EfficiencyModel(
            value = efficiency.ef28d.es(2),
            change = change?.let { "${signedEs(it)} % vs 4 semanas previas" } ?: "Sin 4 semanas previas con que comparar",
            tone = when {
                change == null -> Tone.MUTED
                change >= 2 -> Tone.GOOD
                change <= -2 -> Tone.WARN
                else -> Tone.MUTED
            },
            detail = detail,
        )
    }

    /** Hoy enlaza a Carrera con el ritmo de rodaje y el pico más serio (rojo antes que ámbar). */
    fun runLink(pace: EasyPaceModel?, spikes: SpikesModel): RunLinkModel {
        val spike = spikes.rows.firstOrNull { it.tone == Tone.BAD } ?: spikes.rows.firstOrNull()
        return RunLinkModel(
            pace = pace?.pace,
            sub = pace?.hrCap ?: "Ritmos, picos y predicciones",
            flag = spike?.let { RunFlag("${spikes.title} el ${it.date} (${it.excess})", it.tone) },
            ariaLabel = "Rodaje suave a ${pace?.pace ?: "sin dato"} por km. Abrir Carrera",
        )
    }

    /** Salidas de las 2 últimas semanas, de la más nueva a la más vieja. */
    fun recentRuns(runs: List<Salida>, dates: DateLabels): List<RecentRunRow> {
        val longest = runs.maxOfOrNull { it.km }?.takeIf { it > 0 } ?: 1.0
        return runs.reversed().map { run ->
            RecentRunRow(
                date = dates.day(run.fecha),
                km = run.km.es(1),
                barPercent = (run.km / longest * FULL_BAR).coerceIn(MIN_BAR, FULL_BAR),
                pace = run.ritmo?.let { "$it /km" } ?: "—",
                heartRate = run.fc?.let { "${it.es(0)} ppm" } ?: "—",
            )
        }
    }

    private const val FULL_BAR = 100.0
    private const val MIN_BAR = 4.0
}
