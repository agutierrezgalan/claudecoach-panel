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

private fun signedClock(delta: Int): String = (
    if (delta > 0) {
        "+"
    } else if (delta < 0) {
        "−"
    } else {
        ""
    }
    ) + clock(abs(delta))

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
    fun trackDays(p: DiasPista?): String? {
        if (p == null || p.sesiones == 0 || p.dias.isEmpty()) return null
        val days = if (p.dias.size == 1) p.dias[0] else p.dias.dropLast(1).joinToString(", ") + " y " + p.dias.last()
        return "Pista con tu entrenador: $days" + p.horaMedia?.let { " (~$it)" }.orEmpty() +
            p.ultima?.let { " · última ${shortDate(it)}" }.orEmpty()
    }

    fun predictions(p: Predicciones): PredictionsModel {
        val rows = p.tiempos.map { t ->
            val delta = t.hace90d?.let { t.segundos - it }
            PredictionRow(
                distance = DISTANCES[t.distancia] ?: t.distancia,
                time = clock(t.segundos),
                change = delta?.let(::signedClock).orEmpty(),
                tone = when {
                    delta == null || delta == 0 -> Tone.MUTED
                    delta < 0 -> Tone.GOOD
                    else -> Tone.WARN
                },
            )
        }
        val source = p.esfuerzo?.let { e ->
            "Salen de tu tramo de ${DISTANCES[e.distancia] ?: e.distancia} en ${clock(e.segundos)} del ${shortDate(e.fecha)}" +
                (p.vdot?.let { " (VDOT ${it.es(1)})" }.orEmpty())
        }
        return PredictionsModel(rows, source, p.nota)
    }

    fun easyPace(r: RitmoRodaje): EasyPaceModel? {
        val pace = r.ritmo ?: return null
        val range = r.rango?.takeIf { it.size == 2 }?.let { (fast, slow) -> "Zona suave de Daniels: ${clock(fast)}-${clock(slow)} /km" }
        return EasyPaceModel(
            pace = clock(pace),
            hrCap = r.fcTecho?.let { "FC media hasta $it ppm, ritmo constante" },
            range = range,
            note = r.nota,
        )
    }

    fun spikes(p: Picos): SpikesModel {
        val rows = p.sesiones.map { s ->
            val (label, tone) = SPIKE_LEVELS[s.nivel] ?: ("Pico" to Tone.WARN)
            SpikeRow(
                shortDate(s.fecha),
                s.km.es(1),
                "+${s.excesoPct} %",
                "$label · tu más larga de 30 días era ${s.referenciaKm.es(1)} km",
                tone,
            )
        }
        val worst = rows.firstOrNull { it.tone == Tone.BAD } ?: rows.firstOrNull()
        val summary = when {
            p.referenciaKm == null -> "Sin carreras en los últimos 30 días"
            else -> "Tu carrera más larga de 30 días: ${p.referenciaKm.es(1)} km. Hasta ${p.limiteKm.es(1)} km no es pico."
        }
        return SpikesModel(
            title = worst?.label?.substringBefore(" ·") ?: "Sin picos esta semana",
            tone = worst?.tone ?: Tone.GOOD,
            summary = summary,
            rows = rows,
        )
    }

    fun intensity(i: Intensidad): IntensityModel? {
        val low = i.bajaPct ?: return null
        val parts = listOf(
            IntensityPart("Baja", "Z1-Z3", low),
            IntensityPart("Umbral", "Z4", i.umbralPct ?: 0),
            IntensityPart("Alta", "Z5", i.altaPct ?: 0),
        )
        return IntensityModel(parts, "$low % suave", "${i.minutos} min de carrera en ${i.dias} días")
    }

    fun vo2(v: Vo2max): MetricModel {
        val parts = listOfNotNull(
            v.cambio28d?.let { "${signedEs(it)} en 4 semanas" },
            v.cambio90d?.let { "${signedEs(it)} en 90 días" },
        )
        val c = v.cambio28d
        return MetricModel(
            value = v.actual.es(),
            detail = parts.joinToString(" · ").ifEmpty { if (v.actual == null) "Sin lecturas de Garmin" else "Primeras lecturas" },
            tone = when {
                c == null -> Tone.MUTED
                c >= 0.5 -> Tone.GOOD
                c <= -0.5 -> Tone.WARN
                else -> Tone.MUTED
            },
        )
    }

    fun efficiency(e: Eficiencia): EfficiencyModel {
        val c = e.cambioPct
        val detail = listOfNotNull(
            "${e.rodajes} rodajes suaves",
            e.cadencia?.let { "cadencia ${it.es(0)} ppm" },
            e.ratioVertical?.let { "ratio vertical ${it.es(1)} %" },
        ).joinToString(" · ")
        return EfficiencyModel(
            value = e.ef28d.es(2),
            change = c?.let { "${signedEs(it)} % vs 4 semanas previas" } ?: "Sin 4 semanas previas con que comparar",
            tone = when {
                c == null -> Tone.MUTED
                c >= 2 -> Tone.GOOD
                c <= -2 -> Tone.WARN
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
