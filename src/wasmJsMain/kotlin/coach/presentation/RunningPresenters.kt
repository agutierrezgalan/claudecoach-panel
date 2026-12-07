package coach.presentation

import coach.data.CargaCarrera
import coach.data.Eficiencia
import coach.data.Intensidad
import coach.data.Predicciones
import coach.data.Preparacion
import coach.data.PuntoCarga
import coach.data.Rendimiento
import coach.data.Vo2max
import kotlin.math.abs

// Preparación (presupuesto de 100) y rendimiento de carrera -> modelos de vista. Funciones puras.

enum class Trend { UP, FLAT, DOWN }

/** Una señal de la nota: `max` puntos posibles, `kept` los que conserva hoy (la nota es la suma de `kept`). */
data class BudgetPart(
    val key: String,
    val label: String,
    val max: Int,
    val kept: Int,
    val value: String,
    val tone: Tone,
    val detail: String,
)

data class BudgetView(val parts: List<BudgetPart>)

data class VoteRow(val key: String, val label: String, val trend: Trend, val detail: String)

data class ProgressionView(
    val title: String,
    val tone: Tone,
    val summary: String,
    val votes: List<VoteRow>,
    val missing: List<String>,
)

data class PredictionRow(
    val distance: String,
    val time: String,
    val change: String,
    val tone: Tone,
    val garmin: String?,
)

data class PredictionsView(val rows: List<PredictionRow>, val hasGarmin: Boolean, val note: String?)

data class Figure(val label: String, val value: String, val unit: String = "")

data class LoadView(
    val title: String,
    val tone: Tone,
    val figures: List<Figure>,
    val acwr: String,
    val monotony: String,
    val reasons: List<String>,
    val series: List<PuntoCarga>,
)

data class IntensityPart(val label: String, val zones: String, val pct: Int)

data class IntensityView(val parts: List<IntensityPart>, val model: String, val detail: String)

data class MetricView(val value: String, val detail: String, val tone: Tone)

data class EfficiencyView(val value: String, val change: String, val tone: Tone, val detail: String)

/** Segundos -> "m:ss" o "h:mm:ss". */
fun clock(seconds: Int): String {
    val h = seconds / 3600
    val m = seconds % 3600 / 60
    val s = (seconds % 60).toString().padStart(2, '0')
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:$s" else "$m:$s"
}

private fun signedClock(delta: Int): String = (if (delta > 0) "+" else if (delta < 0) "−" else "") + clock(abs(delta))

private fun signedEs(v: Double, decimals: Int = 1): String {
    val s = v.es(decimals)
    return if (v > 0 && s != "0") "+$s" else s
}

private val SIGNALS = mapOf(
    "hrv" to "HRV", "sueno" to "Sueño", "fc_reposo" to "FC en reposo", "carga" to "Carga",
    "body_battery" to "Body battery", "piernas" to "Piernas",
)
private val VOTES = mapOf("vo2max" to "VO2max", "eficiencia" to "Eficiencia en rodaje", "forma_fisica" to "Forma física")
private val VERDICTS = mapOf(
    "clara" to ("Progresión clara" to Tone.GOOD),
    "ligera" to ("Progresión ligera" to Tone.GOOD),
    "estable" to ("Estable" to Tone.MUTED),
    "a_vigilar" to ("A vigilar" to Tone.WARN),
)
private val LOAD_STATES = mapOf(
    "bien" to ("Carga en su punto" to Tone.GOOD),
    "alta" to ("Carga alta" to Tone.WARN),
    "pico" to ("Pico de carga" to Tone.BAD),
    "baja" to ("Semana de descarga" to Tone.MUTED),
)
private val DISTANCES = mapOf("5K" to "5 km", "10K" to "10 km", "21K" to "Media", "42K" to "Maratón")
private val MODELS = mapOf("polarizado" to "Polarizado", "piramidal" to "Piramidal", "umbral" to "Umbral", "mixto" to "Mixto")
private const val MIN_HISTORY_DAYS = 70

/** La nota como presupuesto: cada señal es un bloque de sus puntos máximos; lo que no resta se conserva. */
fun Presenters.budget(p: Preparacion): BudgetView? {
    if (p.componentes.isEmpty()) return null
    val parts = p.componentes.map { c ->
        val kept = (c.max - c.resta).coerceIn(0, c.max)
        BudgetPart(
            key = c.senal,
            label = SIGNALS[c.senal] ?: c.senal,
            max = c.max,
            kept = kept,
            value = if (c.resta > 0) "−${c.resta}" else "${c.max}/${c.max}",
            tone = when { c.resta == 0 -> Tone.GOOD; kept == 0 -> Tone.BAD; else -> Tone.WARN },
            detail = c.detalle,
        )
    }.toMutableList()
    val rest = 100 - parts.sumOf { it.max }
    if (rest > 0) parts += BudgetPart("sin_dato", "Sin dato", rest, rest, "no resta", Tone.MUTED, "Señales sin datos: no restan")
    return BudgetView(parts)
}

fun Presenters.progression(r: Rendimiento?): ProgressionView {
    val p = r?.progresion
    val votes = p?.senales.orEmpty().map { s ->
        VoteRow(s.senal, VOTES[s.senal] ?: s.senal,
            when { s.voto > 0 -> Trend.UP; s.voto < 0 -> Trend.DOWN; else -> Trend.FLAT }, s.detalle)
    }
    val (title, tone) = p?.let { VERDICTS[it.veredicto] } ?: ("Aún sin datos" to Tone.MUTED)
    val up = votes.count { it.trend == Trend.UP }
    val down = votes.count { it.trend == Trend.DOWN }
    val flat = votes.size - up - down
    val summary = listOfNotNull(
        up.takeIf { it > 0 }?.let { "$it sube" + if (it > 1) "n" else "" },
        down.takeIf { it > 0 }?.let { "$it baja" + if (it > 1) "n" else "" },
        flat.takeIf { it > 0 }?.let { "$it se mantiene" + if (it > 1) "n" else "" },
    ).joinToString(" · ").ifEmpty { "Hacen falta unas semanas de datos del reloj" }
    val present = votes.map { it.key }.toSet()
    val missing = buildList {
        if (r == null) return@buildList
        if ("vo2max" !in present) add("VO2max: aún no hay 4 semanas de lecturas de Garmin")
        if ("eficiencia" !in present) add("Eficiencia: hacen falta 2 rodajes suaves en cada bloque de 4 semanas")
        if ("forma_fisica" !in present) add(
            if (r.carga.historiaDias < MIN_HISTORY_DAYS) "Forma física: hacen falta $MIN_HISTORY_DAYS días de historial (llevas ${r.carga.historiaDias})"
            else "Forma física: sin carga suficiente hace 4 semanas",
        )
    }
    return ProgressionView(title, tone, summary, votes, missing)
}

fun Presenters.predictions(p: Predicciones): PredictionsView {
    val g = p.garmin
    val garminOf = mapOf("5K" to g?.t5k, "10K" to g?.t10k, "21K" to g?.t21k, "42K" to g?.t42k)
    val hasGarmin = garminOf.values.any { it != null }
    val rows = p.tiempos.map { t ->
        val delta = t.hace90d?.let { t.segundos - it }
        PredictionRow(
            distance = DISTANCES[t.distancia] ?: t.distancia,
            time = clock(t.segundos),
            change = delta?.let(::signedClock).orEmpty(),
            tone = when { delta == null || delta == 0 -> Tone.MUTED; delta < 0 -> Tone.GOOD; else -> Tone.WARN },
            garmin = if (hasGarmin) garminOf[t.distancia]?.let { clock(it.toInt()) } ?: "—" else null,
        )
    }
    return PredictionsView(rows, hasGarmin, p.nota)
}

fun Presenters.load(c: CargaCarrera): LoadView {
    val (title, tone) = LOAD_STATES[c.estado] ?: ("Sin datos" to Tone.MUTED)
    return LoadView(
        title = title,
        tone = tone,
        figures = listOf(
            Figure("Forma física", c.formaFisica.es()),
            Figure("Fatiga", c.fatiga.es()),
            Figure("Frescura", c.frescura.es()),
        ),
        acwr = c.acwr.es(2),
        monotony = c.monotonia.es(2),
        reasons = c.motivos,
        series = c.serie,
    )
}

fun Presenters.intensity(i: Intensidad): IntensityView? {
    val low = i.bajaPct ?: return null
    val parts = listOf(
        IntensityPart("Baja", "Z1-Z3", low),
        IntensityPart("Umbral", "Z4", i.umbralPct ?: 0),
        IntensityPart("Alta", "Z5", i.altaPct ?: 0),
    )
    val model = MODELS[i.modelo] ?: "—"
    val pi = i.indicePolarizacion?.let { " · índice de polarización ${it.es(2)}" }.orEmpty()
    return IntensityView(parts, model, "${i.minutos} min de carrera en ${i.dias} días$pi")
}

fun Presenters.vo2(v: Vo2max): MetricView {
    val parts = listOfNotNull(
        v.cambio28d?.let { "${signedEs(it)} en 4 semanas" },
        v.cambio90d?.let { "${signedEs(it)} en 90 días" },
    )
    val c = v.cambio28d
    return MetricView(
        value = v.actual.es(),
        detail = parts.joinToString(" · ").ifEmpty { if (v.actual == null) "Sin lecturas de Garmin" else "Primeras lecturas" },
        tone = when { c == null -> Tone.MUTED; c >= 0.5 -> Tone.GOOD; c <= -0.5 -> Tone.WARN; else -> Tone.MUTED },
    )
}

fun Presenters.efficiency(e: Eficiencia): EfficiencyView {
    val c = e.cambioPct
    val detail = listOfNotNull(
        "${e.rodajes} rodajes suaves",
        e.cadencia?.let { "cadencia ${it.es(0)} ppm" },
        e.ratioVertical?.let { "ratio vertical ${it.es(1)} %" },
    ).joinToString(" · ")
    return EfficiencyView(
        value = e.ef28d.es(2),
        change = c?.let { "${signedEs(it)} % vs 4 semanas previas" } ?: "Sin 4 semanas previas con que comparar",
        tone = when { c == null -> Tone.MUTED; c >= 2 -> Tone.GOOD; c <= -2 -> Tone.WARN; else -> Tone.MUTED },
        detail = detail,
    )
}
